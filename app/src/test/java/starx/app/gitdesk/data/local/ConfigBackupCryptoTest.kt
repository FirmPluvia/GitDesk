package starx.app.gitdesk.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigBackupCryptoTest {

    @Test
    fun `encrypt and decrypt roundtrip preserves plaintext and hides secrets`() {
        val plain = """{"aiConfig":{"apiKey":"sk-secret-123456","model":"gpt-4o-mini"}}"""
        val encrypted = ConfigBackupCrypto.encrypt(plain, "my-strong-pass")
        assertFalse(encrypted.contains("sk-secret-123456"))
        assertTrue(encrypted.contains("gitdesk-backup"))

        val decrypted = ConfigBackupCrypto.decrypt(encrypted, "my-strong-pass")
        assertEquals(plain, decrypted)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `decrypt fails with wrong passphrase`() {
        val encrypted = ConfigBackupCrypto.encrypt("""{"hello":"world"}""", "correct-pass")
        ConfigBackupCrypto.decrypt(encrypted, "wrong-pass")
    }
}
