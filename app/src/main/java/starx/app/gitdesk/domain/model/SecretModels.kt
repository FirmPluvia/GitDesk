package starx.app.gitdesk.domain.model

import kotlinx.serialization.Serializable

data class RepoSecret(
    val name: String,
    val updatedAt: String
)

data class RepoPublicKey(
    val keyId: String,
    val keyBase64: String
)

@Serializable
data class SigningSecretTemplate(
    val id: String,
    val title: String,
    val keystoreFileName: String,
    val keystoreBase64: String,
    val keystorePassword: String,
    val keyAlias: String,
    val keyPassword: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class SecretMappingPreview(
    val keystoreBase64Name: String = "KEYSTORE_BASE64",
    val keystorePasswordName: String = "KEYSTORE_PASSWORD",
    val keyAliasName: String = "KEY_ALIAS",
    val keyPasswordName: String = "KEY_PASSWORD",
    val detectedPrefixes: List<String> = emptyList()
)

data class RepoVariable(
    val name: String,
    val value: String,
    val updatedAt: String
)
