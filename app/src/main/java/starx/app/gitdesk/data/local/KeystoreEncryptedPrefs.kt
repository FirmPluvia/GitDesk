package starx.app.gitdesk.data.local

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Native Android Keystore (AES-256-GCM) backed SharedPreferences wrapper.
 * Replaces deprecated Jetpack Security EncryptedSharedPreferences while
 * preserving seamless one-time migration from legacy storage.
 */
class KeystoreEncryptedPrefs private constructor(
    private val delegate: SharedPreferences,
    private val secretKey: SecretKey
) : SharedPreferences {

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + cipherText.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(cipherText, 0, combined, iv.size, cipherText.size)
        return ENC_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String? {
        if (!stored.startsWith(ENC_PREFIX)) return stored
        return runCatching {
            val raw = Base64.decode(stored.removePrefix(ENC_PREFIX), Base64.NO_WRAP)
            if (raw.size <= GCM_IV_LEN) return@runCatching null
            val iv = raw.copyOfRange(0, GCM_IV_LEN)
            val cipherText = raw.copyOfRange(GCM_IV_LEN, raw.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        }.getOrNull()
    }

    override fun getAll(): MutableMap<String, *> {
        val result = mutableMapOf<String, Any?>()
        delegate.all.forEach { (k, v) ->
            if (k == KEY_MIGRATED) return@forEach
            if (v is String) {
                result[k] = decrypt(v)
            } else {
                result[k] = v
            }
        }
        return result
    }

    override fun getString(key: String?, defValue: String?): String? {
        if (key == null) return defValue
        val raw = delegate.getString(key, null) ?: return defValue
        return decrypt(raw) ?: defValue
    }

    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? {
        if (key == null) return defValues
        val raw = delegate.getStringSet(key, null) ?: return defValues
        return raw.mapNotNull { decrypt(it) }.toMutableSet()
    }

    override fun getInt(key: String?, defValue: Int): Int {
        if (key == null) return defValue
        val raw = delegate.getString(key, null) ?: return delegate.getInt(key, defValue)
        return decrypt(raw)?.toIntOrNull() ?: defValue
    }

    override fun getLong(key: String?, defValue: Long): Long {
        if (key == null) return defValue
        val raw = delegate.getString(key, null) ?: return delegate.getLong(key, defValue)
        return decrypt(raw)?.toLongOrNull() ?: defValue
    }

    override fun getFloat(key: String?, defValue: Float): Float {
        if (key == null) return defValue
        val raw = delegate.getString(key, null) ?: return delegate.getFloat(key, defValue)
        return decrypt(raw)?.toFloatOrNull() ?: defValue
    }

    override fun getBoolean(key: String?, defValue: Boolean): Boolean {
        if (key == null) return defValue
        val raw = delegate.getString(key, null) ?: return delegate.getBoolean(key, defValue)
        return decrypt(raw)?.toBooleanStrictOrNull() ?: defValue
    }

    override fun contains(key: String?): Boolean = key != null && delegate.contains(key)

    override fun edit(): SharedPreferences.Editor = EncryptedEditor(delegate.edit())

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        delegate.registerOnSharedPreferenceChangeListener(listener)
    }

    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        delegate.unregisterOnSharedPreferenceChangeListener(listener)
    }

    private inner class EncryptedEditor(
        private val editor: SharedPreferences.Editor
    ) : SharedPreferences.Editor {

        override fun putString(key: String?, value: String?): SharedPreferences.Editor {
            if (key != null) {
                if (value == null) editor.remove(key) else editor.putString(key, encrypt(value))
            }
            return this
        }

        override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor {
            if (key != null) {
                if (values == null) editor.remove(key)
                else editor.putStringSet(key, values.map { encrypt(it) }.toSet())
            }
            return this
        }

        override fun putInt(key: String?, value: Int): SharedPreferences.Editor {
            if (key != null) editor.putString(key, encrypt(value.toString()))
            return this
        }

        override fun putLong(key: String?, value: Long): SharedPreferences.Editor {
            if (key != null) editor.putString(key, encrypt(value.toString()))
            return this
        }

        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor {
            if (key != null) editor.putString(key, encrypt(value.toString()))
            return this
        }

        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor {
            if (key != null) editor.putString(key, encrypt(value.toString()))
            return this
        }

        override fun remove(key: String?): SharedPreferences.Editor {
            if (key != null) editor.remove(key)
            return this
        }

        override fun clear(): SharedPreferences.Editor {
            editor.clear()
            editor.putBoolean(KEY_MIGRATED, true)
            return this
        }

        override fun commit(): Boolean = editor.commit()

        override fun apply() {
            editor.apply()
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "gitdesk_keystore_aes256_gcm"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LEN = 12
        private const val GCM_TAG_BITS = 128
        private const val ENC_PREFIX = "enc:v1:"
        private const val V2_PREFS_NAME = "gitdesk_secure_prefs_v2"
        private const val LEGACY_PREFS_NAME = "gitdesk_secure_prefs"
        private const val KEY_MIGRATED = "__gitdesk_migrated_from_v1__"

        fun create(context: Context): SharedPreferences {
            val secretKey = getOrCreateKey()
            val delegate = context.getSharedPreferences(V2_PREFS_NAME, Context.MODE_PRIVATE)
            val securePrefs = KeystoreEncryptedPrefs(delegate, secretKey)
            if (!delegate.getBoolean(KEY_MIGRATED, false)) {
                migrateFromLegacy(context, securePrefs)
                delegate.edit().putBoolean(KEY_MIGRATED, true).apply()
            }
            return securePrefs
        }

        private fun getOrCreateKey(): SecretKey {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            return keyGen.generateKey()
        }

        @Suppress("DEPRECATION")
        private fun migrateFromLegacy(context: Context, target: KeystoreEncryptedPrefs) {
            runCatching {
                val masterKey = androidx.security.crypto.MasterKey.Builder(context)
                    .setKeyScheme(androidx.security.crypto.MasterKey.KeyScheme.AES256_GCM)
                    .build()
                val legacy = androidx.security.crypto.EncryptedSharedPreferences.create(
                    context,
                    LEGACY_PREFS_NAME,
                    masterKey,
                    androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
                val allLegacy = legacy.all
                if (allLegacy.isEmpty()) return@runCatching
                val editor = target.edit()
                allLegacy.forEach { (k, v) ->
                    when (v) {
                        is String -> editor.putString(k, v)
                        is Boolean -> editor.putBoolean(k, v)
                        is Int -> editor.putInt(k, v)
                        is Long -> editor.putLong(k, v)
                        is Float -> editor.putFloat(k, v)
                        is Set<*> -> {
                            @Suppress("UNCHECKED_CAST")
                            editor.putStringSet(k, (v as? Set<String>)?.toMutableSet())
                        }
                    }
                }
                editor.apply()
            }
        }
    }
}
