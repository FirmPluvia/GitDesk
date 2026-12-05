package starx.app.gitdesk.data.local

import android.util.Base64
import com.goterl.lazysodium.LazySodiumAndroid
import com.goterl.lazysodium.SodiumAndroid
import com.goterl.lazysodium.interfaces.Box
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecretEncryptionHelper @Inject constructor() {

    private val lazySodium by lazy {
        LazySodiumAndroid(SodiumAndroid())
    }

    fun encryptSecretForGitHub(plainText: String, publicKeyBase64: String): String {
        val messageBytes = plainText.toByteArray(Charsets.UTF_8)
        val publicKeyBytes = Base64.decode(publicKeyBase64, Base64.DEFAULT)
        val cipherBytes = ByteArray(Box.SEALBYTES + messageBytes.size)
        val success = lazySodium.cryptoBoxSeal(
            cipherBytes,
            messageBytes,
            messageBytes.size.toLong(),
            publicKeyBytes
        )
        if (!success) {
            throw IllegalStateException("Libsodium SealedBox 加密失败")
        }
        return Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
    }
}
