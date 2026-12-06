package starx.app.gitdesk.data.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import starx.app.gitdesk.domain.model.SigningSecretTemplate
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class EncryptedBackupEnvelope(
    val format: String = "gitdesk-backup",
    val version: Int = 1,
    val saltBase64: String,
    val ivBase64: String,
    val ciphertextBase64: String
)

@Serializable
private data class BackupAiConfigDto(
    val enabled: Boolean = false,
    val baseUrl: String = "https://api.openai.com/v1",
    val apiKey: String = "",
    val model: String = "gpt-4o-mini"
)

@Serializable
private data class GitDeskBackupPayload(
    val exportedAtMs: Long = System.currentTimeMillis(),
    val uiConfig: UiCustomizationConfig? = null,
    val pushPresets: List<PushPreset> = emptyList(),
    val secretTemplates: List<SigningSecretTemplate> = emptyList(),
    val pinnedRepoIds: List<Long> = emptyList(),
    val aiConfig: BackupAiConfigDto? = null
)

data class BackupRestoreSummary(
    val restoredPresets: Int,
    val restoredTemplates: Int,
    val restoredPinnedRepos: Int,
    val restoredAiConfig: Boolean
)

object ConfigBackupCrypto {
    private const val PBKDF2_ALGO = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    private val cryptoJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encrypt(plainJson: String, passphrase: String): String {
        require(passphrase.length >= 4) { "备份口令至少需要 4 位字符" }
        val rng = SecureRandom()
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val key = deriveKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))

        val envelope = EncryptedBackupEnvelope(
            saltBase64 = Base64.getEncoder().encodeToString(salt),
            ivBase64 = Base64.getEncoder().encodeToString(iv),
            ciphertextBase64 = Base64.getEncoder().encodeToString(ciphertext)
        )
        return cryptoJson.encodeToString(envelope)
    }

    fun decrypt(encryptedJson: String, passphrase: String): String {
        require(passphrase.isNotEmpty()) { "请输入解密口令" }
        val envelope = runCatching {
            cryptoJson.decodeFromString<EncryptedBackupEnvelope>(encryptedJson)
        }.getOrElse {
            throw IllegalArgumentException("备份文件格式无效")
        }
        require(envelope.format == "gitdesk-backup") { "不是有效的 GitDesk 备份文件" }

        val salt = Base64.getDecoder().decode(envelope.saltBase64)
        val iv = Base64.getDecoder().decode(envelope.ivBase64)
        val ciphertext = Base64.getDecoder().decode(envelope.ciphertextBase64)
        val key = deriveKey(passphrase, salt)

        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            throw IllegalArgumentException("口令错误或备份文件已损坏")
        }
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGO)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }
}

@Singleton
class ConfigBackupManager @Inject constructor(
    private val uiPreferencesStorage: UiPreferencesStorage,
    private val pushPresetStorage: PushPresetStorage,
    private val secretTemplateStorage: SecretTemplateStorage,
    private val offlineCacheStorage: OfflineCacheStorage,
    private val aiAssistantStorage: AiAssistantStorage,
    private val json: Json
) {
    fun exportEncryptedBackup(passphrase: String): Result<String> = runCatching {
        val ai = aiAssistantStorage.config.value
        val payload = GitDeskBackupPayload(
            uiConfig = uiPreferencesStorage.getConfigSync(),
            pushPresets = pushPresetStorage.presets.value,
            secretTemplates = secretTemplateStorage.templates.value,
            pinnedRepoIds = offlineCacheStorage.loadPinnedRepoIds().toList(),
            aiConfig = BackupAiConfigDto(
                enabled = ai.enabled,
                baseUrl = ai.baseUrl,
                apiKey = ai.apiKey,
                model = ai.model
            )
        )
        val plainJson = json.encodeToString(payload)
        ConfigBackupCrypto.encrypt(plainJson, passphrase)
    }

    fun importEncryptedBackup(encryptedText: String, passphrase: String): Result<BackupRestoreSummary> = runCatching {
        val plainJson = ConfigBackupCrypto.decrypt(encryptedText, passphrase)
        val payload = json.decodeFromString<GitDeskBackupPayload>(plainJson)

        payload.uiConfig?.let { cfg ->
            uiPreferencesStorage.update { cfg }
        }
        payload.pushPresets.forEach { preset ->
            pushPresetStorage.upsert(preset)
        }
        payload.secretTemplates.forEach { tpl ->
            secretTemplateStorage.upsertTemplate(tpl)
        }
        if (payload.pinnedRepoIds.isNotEmpty()) {
            val merged = offlineCacheStorage.loadPinnedRepoIds() + payload.pinnedRepoIds.toSet()
            offlineCacheStorage.savePinnedRepoIds(merged)
        }
        payload.aiConfig?.let { ai ->
            aiAssistantStorage.saveConfig(
                AiAssistantConfig(
                    enabled = ai.enabled,
                    baseUrl = ai.baseUrl,
                    apiKey = ai.apiKey,
                    model = ai.model
                )
            )
        }

        BackupRestoreSummary(
            restoredPresets = payload.pushPresets.size,
            restoredTemplates = payload.secretTemplates.size,
            restoredPinnedRepos = payload.pinnedRepoIds.size,
            restoredAiConfig = payload.aiConfig != null
        )
    }
}
