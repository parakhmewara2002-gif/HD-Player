package com.hdplayer.core.security

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class VaultHeader(
    val version: Int,
    val chunkSize: Int,
    val plaintextSize: Long,
    val baseNonce: ByteArray,
    val wrappedDekIv: ByteArray,
    val wrappedDekCiphertext: ByteArray,
    val dataOffset: Long,
)

/** Abstraction enabling unit tests without Android Keystore. */
interface MasterKeyProvider {
    fun wrapKey(rawDek: ByteArray): Pair<ByteArray, ByteArray>
    fun unwrapKey(iv: ByteArray, wrappedDek: ByteArray): ByteArray
}

/**
 * Streaming chunked AES-256-GCM vault cipher.
 * - Unique random 256-bit DEK per file, wrapped by the master key.
 * - Unique 12-byte GCM nonce per chunk (baseNonce XOR big-endian chunkIndex).
 * - AAD binds fileId + chunkIndex so chunks cannot be reordered or swapped.
 * - Random-access decryption occurs strictly in memory (zero plaintext temp files).
 */
class VaultCipher(
    private val masterKeyProvider: MasterKeyProvider,
    private val chunkSizeBytes: Int = DEFAULT_CHUNK_SIZE,
) {
    private val random = SecureRandom()

    fun encryptStream(input: InputStream, outputFile: File, fileId: String): Long {
        val rawDek = ByteArray(32).also { random.nextBytes(it) }
        val dek: SecretKey = SecretKeySpec(rawDek, "AES")
        val baseNonce = ByteArray(NONCE_SIZE).also { random.nextBytes(it) }
        val (wrappedIv, wrappedDek) = masterKeyProvider.wrapKey(rawDek)
        rawDek.fill(0)

        val tempFile = File(outputFile.parentFile, "${outputFile.name}.tmp")
        var totalPlaintext = 0L
        try {
            RandomAccessFile(tempFile, "rw").use { raf ->
                raf.setLength(0L)
                val headerSize = writeHeaderPlaceholder(raf, baseNonce, wrappedIv, wrappedDek)
                val buffer = ByteArray(chunkSizeBytes)
                var chunkIndex = 0L
                while (true) {
                    val read = readFullyChunk(input, buffer)
                    if (read <= 0) break
                    val plain = if (read == buffer.size) buffer else buffer.copyOf(read)
                    val encrypted = encryptChunk(dek, baseNonce, fileId, chunkIndex, plain)
                    raf.write(encrypted)
                    totalPlaintext += read
                    chunkIndex++
                }
                // Patch exact plaintext length into header.
                raf.seek(HEADER_PLAINTEXT_SIZE_OFFSET)
                raf.writeLong(totalPlaintext)
                raf.fd.sync()
                check(headerSize > 0L)
            }
            if (outputFile.exists()) outputFile.delete()
            check(tempFile.renameTo(outputFile)) { "Atomic rename failed for vault file" }
            return totalPlaintext
        } catch (t: Throwable) {
            tempFile.delete()
            throw t
        }
    }

    fun readHeader(file: File): VaultHeader {
        DataInputStream(FileInputStream(file)).use { dis ->
            val magic = ByteArray(4)
            dis.readFully(magic)
            check(magic.contentEquals(MAGIC)) { "Invalid vault header magic" }
            val version = dis.readUnsignedByte()
            check(version == FORMAT_VERSION) { "Unsupported vault format version: $version" }
            val chunkSize = dis.readInt()
            check(chunkSize in 4096..4 * 1024 * 1024) { "Invalid vault chunk size" }
            val plaintextSize = dis.readLong()
            check(plaintextSize >= 0L) { "Negative plaintext size" }
            val baseNonce = ByteArray(NONCE_SIZE).also { dis.readFully(it) }
            val wrappedIvLen = dis.readUnsignedByte()
            check(wrappedIvLen in 12..16) { "Invalid wrapped DEK IV length" }
            val wrappedIv = ByteArray(wrappedIvLen).also { dis.readFully(it) }
            val wrappedDekLen = dis.readInt()
            check(wrappedDekLen in 16..512) { "Invalid wrapped DEK length" }
            val wrappedDek = ByteArray(wrappedDekLen).also { dis.readFully(it) }
            val dataOffset = 4L + 1L + 4L + 8L + NONCE_SIZE + 1L + wrappedIvLen + 4L + wrappedDekLen
            return VaultHeader(
                version = version,
                chunkSize = chunkSize,
                plaintextSize = plaintextSize,
                baseNonce = baseNonce,
                wrappedDekIv = wrappedIv,
                wrappedDekCiphertext = wrappedDek,
                dataOffset = dataOffset,
            )
        }
    }

    fun openDecryptSession(file: File, fileId: String): VaultDecryptSession {
        val header = readHeader(file)
        val rawDek = masterKeyProvider.unwrapKey(header.wrappedDekIv, header.wrappedDekCiphertext)
        val dek = SecretKeySpec(rawDek, "AES")
        rawDek.fill(0)
        return VaultDecryptSession(file, fileId, header, dek)
    }

    /** Verifies header and authenticates at least chunk 0 (if non-empty) before allowing original deletion. */
    fun verifyEncryptedFile(file: File, fileId: String, expectedSize: Long): Boolean = runCatching {
        val session = openDecryptSession(file, fileId)
        session.use {
            if (it.plaintextSize != expectedSize) return false
            if (it.plaintextSize > 0L) {
                val probe = ByteArray(minOf(it.plaintextSize, 1024L).toInt())
                val n = it.readAt(0L, probe, 0, probe.size)
                if (n <= 0) return false
            }
            true
        }
    }.getOrDefault(false)

    private fun writeHeaderPlaceholder(
        raf: RandomAccessFile,
        baseNonce: ByteArray,
        wrappedIv: ByteArray,
        wrappedDek: ByteArray,
    ): Long {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { dos ->
            dos.write(MAGIC)
            dos.writeByte(FORMAT_VERSION)
            dos.writeInt(chunkSizeBytes)
            dos.writeLong(0L) // patched after streaming
            dos.write(baseNonce)
            dos.writeByte(wrappedIv.size)
            dos.write(wrappedIv)
            dos.writeInt(wrappedDek.size)
            dos.write(wrappedDek)
        }
        val headerBytes = baos.toByteArray()
        raf.write(headerBytes)
        return headerBytes.size.toLong()
    }

    private fun readFullyChunk(input: InputStream, dest: ByteArray): Int {
        var offset = 0
        while (offset < dest.size) {
            val n = input.read(dest, offset, dest.size - offset)
            if (n < 0) break
            offset += n
        }
        return offset
    }

    companion object {
        val MAGIC = byteArrayOf('H'.code.toByte(), 'D'.code.toByte(), 'P'.code.toByte(), 'V'.code.toByte())
        const val FORMAT_VERSION = 1
        const val NONCE_SIZE = 12
        const val TAG_SIZE_BYTES = 16
        const val DEFAULT_CHUNK_SIZE = 64 * 1024
        private const val HEADER_PLAINTEXT_SIZE_OFFSET = 4L + 1L + 4L

        internal fun deriveNonce(baseNonce: ByteArray, chunkIndex: Long): ByteArray {
            val nonce = baseNonce.copyOf()
            val idxBytes = ByteBuffer.allocate(8).putLong(chunkIndex).array()
            for (i in 0 until 8) {
                nonce[nonce.size - 8 + i] = (nonce[nonce.size - 8 + i].toInt() xor idxBytes[i].toInt()).toByte()
            }
            return nonce
        }

        internal fun buildAad(fileId: String, chunkIndex: Long): ByteArray {
            val idBytes = fileId.toByteArray(Charsets.UTF_8)
            return ByteBuffer.allocate(idBytes.size + 8).put(idBytes).putLong(chunkIndex).array()
        }

        internal fun encryptChunk(
            key: SecretKey,
            baseNonce: ByteArray,
            fileId: String,
            chunkIndex: Long,
            plaintext: ByteArray,
        ): ByteArray {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_SIZE_BYTES * 8, deriveNonce(baseNonce, chunkIndex)))
            cipher.updateAAD(buildAad(fileId, chunkIndex))
            return cipher.doFinal(plaintext)
        }

        internal fun decryptChunk(
            key: SecretKey,
            baseNonce: ByteArray,
            fileId: String,
            chunkIndex: Long,
            ciphertext: ByteArray,
        ): ByteArray {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_SIZE_BYTES * 8, deriveNonce(baseNonce, chunkIndex)))
            cipher.updateAAD(buildAad(fileId, chunkIndex))
            return cipher.doFinal(ciphertext)
        }
    }
}

class VaultDecryptSession(
    file: File,
    private val fileId: String,
    private val header: VaultHeader,
    private val dek: SecretKey,
) : AutoCloseable {
    private val raf = RandomAccessFile(file, "r")
    private var cachedChunkIndex: Long = -1L
    private var cachedPlaintext: ByteArray? = null

    val plaintextSize: Long get() = header.plaintextSize

    fun readAt(position: Long, dest: ByteArray, destOffset: Int, length: Int): Int {
        if (length <= 0) return 0
        if (position >= header.plaintextSize) return -1
        val maxRead = minOf(length.toLong(), header.plaintextSize - position).toInt()
        var copied = 0
        var curPos = position
        while (copied < maxRead) {
            val chunkIndex = curPos / header.chunkSize
            val chunkOffset = (curPos % header.chunkSize).toInt()
            val plain = loadChunk(chunkIndex)
            val avail = plain.size - chunkOffset
            check(avail > 0) { "Unexpected EOF inside vault chunk $chunkIndex" }
            val toCopy = minOf(avail, maxRead - copied)
            System.arraycopy(plain, chunkOffset, dest, destOffset + copied, toCopy)
            copied += toCopy
            curPos += toCopy
        }
        return copied
    }

    private fun loadChunk(chunkIndex: Long): ByteArray {
        if (cachedChunkIndex == chunkIndex) {
            cachedPlaintext?.let { return it }
        }
        val plainStart = chunkIndex * header.chunkSize
        val expectedPlainLen = minOf(header.chunkSize.toLong(), header.plaintextSize - plainStart).toInt()
        val cipherLen = expectedPlainLen + VaultCipher.TAG_SIZE_BYTES
        val encOffset = header.dataOffset + chunkIndex * (header.chunkSize + VaultCipher.TAG_SIZE_BYTES)
        val ciphertext = ByteArray(cipherLen)
        raf.seek(encOffset)
        raf.readFully(ciphertext)
        val plaintext = VaultCipher.decryptChunk(dek, header.baseNonce, fileId, chunkIndex, ciphertext)
        cachedPlaintext?.fill(0)
        cachedPlaintext = plaintext
        cachedChunkIndex = chunkIndex
        return plaintext
    }

    override fun close() {
        cachedPlaintext?.fill(0)
        cachedPlaintext = null
        raf.close()
    }
}
