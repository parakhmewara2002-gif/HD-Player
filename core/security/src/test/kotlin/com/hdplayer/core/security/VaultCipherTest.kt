package com.hdplayer.core.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class VaultCipherTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private class InMemoryMasterKeyProvider : MasterKeyProvider {
        private val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
        private val key = SecretKeySpec(raw, "AES")

        override fun wrapKey(rawDek: ByteArray): Pair<ByteArray, ByteArray> {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            return cipher.iv to cipher.doFinal(rawDek)
        }

        override fun unwrapKey(iv: ByteArray, wrappedDek: ByteArray): ByteArray {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            return cipher.doFinal(wrappedDek)
        }
    }

    @Test
    fun encryptsAndSupportsRandomSeekAcrossChunks() {
        val provider = InMemoryMasterKeyProvider()
        val vaultCipher = VaultCipher(provider, chunkSizeBytes = 4096)
        val plain = ByteArray(4096 * 3 + 777).also { SecureRandom().nextBytes(it) }
        val outFile = tempFolder.newFile("video.enc")

        val written = vaultCipher.encryptStream(ByteArrayInputStream(plain), outFile, "entry-1")
        assertEquals(plain.size.toLong(), written)
        assertTrue(vaultCipher.verifyEncryptedFile(outFile, "entry-1", plain.size.toLong()))

        vaultCipher.openDecryptSession(outFile, "entry-1").use { session ->
            val buf = ByteArray(1000)
            // Seek across chunk 0 -> chunk 1 boundary
            val n = session.readAt(3800L, buf, 0, 1000)
            assertEquals(1000, n)
            assertArrayEquals(plain.copyOfRange(3800, 4800), buf)

            // Read tail of final chunk
            val tail = ByteArray(500)
            val tailStart = (plain.size - 300).toLong()
            val tRead = session.readAt(tailStart, tail, 0, 500)
            assertEquals(300, tRead)
            assertArrayEquals(plain.copyOfRange(plain.size - 300, plain.size), tail.copyOf(300))
        }
    }

    @Test(expected = AEADBadTagException::class)
    fun detectsWrongFileIdAadBinding() {
        val vaultCipher = VaultCipher(InMemoryMasterKeyProvider(), chunkSizeBytes = 4096)
        val outFile = tempFolder.newFile("aad.enc")
        vaultCipher.encryptStream(ByteArrayInputStream(ByteArray(5000) { 0x42 }), outFile, "file-A")
        vaultCipher.openDecryptSession(outFile, "file-B").use { session ->
            session.readAt(0L, ByteArray(16), 0, 16)
        }
    }

    @Test
    fun detectsTamperedCiphertext() {
        val vaultCipher = VaultCipher(InMemoryMasterKeyProvider(), chunkSizeBytes = 4096)
        val outFile = tempFolder.newFile("tamper.enc")
        vaultCipher.encryptStream(ByteArrayInputStream(ByteArray(2048) { 7 }), outFile, "file-T")
        val bytes = outFile.readBytes()
        bytes[bytes.lastIndex] = (bytes[bytes.lastIndex].toInt() xor 0xFF).toByte()
        outFile.writeBytes(bytes)
        assertFalse(vaultCipher.verifyEncryptedFile(outFile, "file-T", 2048L))
    }

    @Test
    fun pinHasherVerifiesAndRejectsWrongPin() {
        val rec = PinHasher.hashPin("9876", iterations = 10_000)
        assertTrue(PinHasher.verifyPin("9876", rec))
        assertFalse(PinHasher.verifyPin("1234", rec))
    }
}
