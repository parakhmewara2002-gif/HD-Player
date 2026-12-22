package com.hdplayer.core.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidKeystoreMasterKeyProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : MasterKeyProvider {
    private val keyAlias = "hdplayer_vault_master_key_v1"

    @Synchronized
    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(keyAlias, null) as? SecretKey)?.let { return it }

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val hasStrongBox = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE)

        fun buildSpec(useStrongBox: Boolean): KeyGenParameterSpec {
            val builder = KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && useStrongBox) {
                builder.setIsStrongBoxBacked(true)
            }
            return builder.build()
        }

        return if (hasStrongBox) {
            try {
                keyGen.init(buildSpec(useStrongBox = true))
                keyGen.generateKey()
            } catch (_: StrongBoxUnavailableException) {
                keyGen.init(buildSpec(useStrongBox = false))
                keyGen.generateKey()
            }
        } else {
            keyGen.init(buildSpec(useStrongBox = false))
            keyGen.generateKey()
        }
    }

    override fun wrapKey(rawDek: ByteArray): Pair<ByteArray, ByteArray> {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        return cipher.iv to cipher.doFinal(rawDek)
    }

    override fun unwrapKey(iv: ByteArray, wrappedDek: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(wrappedDek)
    }
}

/** Salted PBKDF2WithHmacSHA256 PIN/passphrase hasher with constant-time comparison. */
object PinHasher {
    const val DEFAULT_ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class PinRecord(val saltBase64: String, val hashBase64: String, val iterations: Int)

    fun hashPin(pin: String, iterations: Int = DEFAULT_ITERATIONS): PinRecord {
        require(pin.length >= 4) { "PIN must be at least 4 characters" }
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val derived = derive(pin.toCharArray(), salt, iterations)
        return PinRecord(
            saltBase64 = encodeB64(salt),
            hashBase64 = encodeB64(derived),
            iterations = iterations,
        )
    }

    fun verifyPin(pin: String, record: PinRecord): Boolean {
        if (record.iterations !in 10_000..1_000_000) return false
        val salt = decodeB64(record.saltBase64) ?: return false
        val expected = decodeB64(record.hashBase64) ?: return false
        if (salt.size < 8 || expected.size < 16) return false
        val actual = derive(pin.toCharArray(), salt, record.iterations)
        return try {
            MessageDigest.isEqual(actual, expected)
        } finally {
            actual.fill(0)
        }
    }

    private fun derive(chars: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private const val B64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    /** Pure-Kotlin RFC 4648 Base64 encoder (API 24–36 & plain JVM unit test safe). */
    private fun encodeB64(bytes: ByteArray): String {
        val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val has1 = i + 1 < bytes.size
            val has2 = i + 2 < bytes.size
            val b1 = if (has1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (has2) bytes[i + 2].toInt() and 0xFF else 0
            sb.append(B64[b0 shr 2])
            sb.append(B64[((b0 and 0x03) shl 4) or (b1 shr 4)])
            sb.append(if (has1) B64[((b1 and 0x0F) shl 2) or (b2 shr 6)] else '=')
            sb.append(if (has2) B64[b2 and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }

    private fun decodeB64(value: String): ByteArray? {
        if (value.isEmpty() || value.length % 4 != 0) return null
        val table = IntArray(128) { -1 }
        for (i in B64.indices) table[B64[i].code] = i
        val out = ByteArrayOutputStream((value.length / 4) * 3)
        var i = 0
        while (i < value.length) {
            val c0 = value[i].code; val c1 = value[i + 1].code
            val c2 = value[i + 2].code; val c3 = value[i + 3].code
            if (c0 >= 128 || c1 >= 128 || c2 >= 128 || c3 >= 128) return null
            val v0 = table[c0]; val v1 = table[c1]
            if (v0 < 0 || v1 < 0) return null
            val pad2 = c2 == '='.code; val pad3 = c3 == '='.code
            if (pad2 && !pad3) return null
            if ((pad2 || pad3) && i + 4 != value.length) return null
            val v2 = if (pad2) 0 else table[c2]
            val v3 = if (pad3) 0 else table[c3]
            if ((!pad2 && v2 < 0) || (!pad3 && v3 < 0)) return null
            val triple = (v0 shl 18) or (v1 shl 12) or (v2 shl 6) or v3
            out.write((triple shr 16) and 0xFF)
            if (!pad2) out.write((triple shr 8) and 0xFF)
            if (!pad3) out.write(triple and 0xFF)
            i += 4
        }
        return out.toByteArray()
    }
}
