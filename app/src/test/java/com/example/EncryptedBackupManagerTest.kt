package com.example

import com.example.security.EncryptedBackupManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.AEADBadTagException

class EncryptedBackupManagerTest {

    @Test
    fun encryptAndDecryptRoundTrip_preservesPlaintextAndVerifiesChecksum() {
        val sampleJson = """{"profile":{"displayName":"Mimar"},"games":[{"title":"Neon Obby"}]}"""
        val passphrase = "StrongPassword123!"

        val encrypted = EncryptedBackupManager.encrypt(sampleJson, passphrase, itemCount = 2L)
        assertNotEquals(sampleJson, encrypted.ciphertextBase64)
        assertEquals(64, encrypted.checksumSha256.length)
        assertEquals(2L, encrypted.itemCount)

        val decrypted = EncryptedBackupManager.decrypt(
            saltBase64 = encrypted.saltBase64,
            ivBase64 = encrypted.ivBase64,
            ciphertextBase64 = encrypted.ciphertextBase64,
            expectedChecksumSha256 = encrypted.checksumSha256,
            passphrase = passphrase
        )
        assertEquals(sampleJson, decrypted)
    }

    @Test(expected = AEADBadTagException::class)
    fun decryptWithWrongPassphrase_throwsAeadBadTagException() {
        val encrypted = EncryptedBackupManager.encrypt("""{"ok":true}""", "CorrectPass99", 1L)
        EncryptedBackupManager.decrypt(
            saltBase64 = encrypted.saltBase64,
            ivBase64 = encrypted.ivBase64,
            ciphertextBase64 = encrypted.ciphertextBase64,
            expectedChecksumSha256 = encrypted.checksumSha256,
            passphrase = "WrongPassword99"
        )
    }

    @Test
    fun sha256Hex_producesDeterministic64CharDigest() {
        val h1 = EncryptedBackupManager.sha256Hex("NeonPlatform_Modular.glb|MESH_3D")
        val h2 = EncryptedBackupManager.sha256Hex("NeonPlatform_Modular.glb|MESH_3D")
        assertEquals(64, h1.length)
        assertEquals(h1, h2)
        assertTrue(h1.all { it in '0'..'9' || it in 'a'..'f' })
    }
}
