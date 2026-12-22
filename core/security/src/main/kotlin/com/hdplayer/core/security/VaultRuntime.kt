package com.hdplayer.core.security

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.StatFs
import androidx.biometric.BiometricManager
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import com.hdplayer.core.database.VaultDao
import com.hdplayer.core.database.VaultEntryEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-process fail-closed gate for Private Vault playback.
 * Both exported PlayerActivity and PlaybackService check this gate before opening any `vault://` URI
 * so external apps cannot bypass Vault authentication via crafted Intents.
 */
object VaultSessionGate {
    @Volatile
    private var unlocked: Boolean = false

    fun isUnlocked(): Boolean = unlocked

    fun setUnlocked(value: Boolean) {
        unlocked = value
    }

    fun lock() {
        unlocked = false
    }
}

/** Separate Keystore-wrapped PIN store (never stored in standard DataStore prefs) with persisted brute-force lockout. */
@Singleton
class VaultPinStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val keyProvider: AndroidKeystoreMasterKeyProvider,
) {
    private val secDir: File get() = File(context.filesDir, "security").apply { mkdirs() }
    private val file: File get() = File(secDir, "vault_prefs.enc")
    private val lockoutPrefs get() = context.getSharedPreferences("hdplayer_vault_lockout", Context.MODE_PRIVATE)

    fun hasPin(): Boolean = file.exists()

    fun remainingLockoutSeconds(): Long {
        val until = lockoutPrefs.getLong("lock_until_ms", 0L)
        val rem = until - System.currentTimeMillis()
        return if (rem > 0L) (rem + 999L) / 1000L else 0L
    }

    fun resetFailures() {
        lockoutPrefs.edit().putInt("fail_count", 0).putLong("lock_until_ms", 0L).apply()
    }

    private fun recordFailure() {
        val fails = lockoutPrefs.getInt("fail_count", 0) + 1
        val delayMs = when {
            fails >= 10 -> 300_000L
            fails >= 8 -> 120_000L
            fails >= 5 -> 30_000L
            else -> 0L
        }
        val until = if (delayMs > 0L) System.currentTimeMillis() + delayMs else 0L
        lockoutPrefs.edit().putInt("fail_count", fails).putLong("lock_until_ms", until).apply()
    }

    fun savePin(pin: String) {
        val rec = PinHasher.hashPin(pin)
        val payload = "${rec.iterations}:${rec.saltBase64}:${rec.hashBase64}".toByteArray(Charsets.UTF_8)
        val (iv, ct) = keyProvider.wrapKey(payload)
        payload.fill(0)
        val tmp = File(secDir, "vault_prefs.enc.tmp")
        try {
            FileOutputStream(tmp).use { out ->
                out.write(iv.size)
                out.write(iv)
                out.write(ct)
                out.fd.sync()
            }
            if (file.exists()) file.delete()
            check(tmp.renameTo(file)) { "Atomic rename failed for vault PIN store" }
            resetFailures()
        } catch (t: Throwable) {
            tmp.delete()
            throw t
        }
    }

    fun verifyPin(pin: String): Boolean {
        if (remainingLockoutSeconds() > 0L) return false
        val ok = runCatching {
            if (!file.exists()) return@runCatching false
            val bytes = file.readBytes()
            if (bytes.size < 18) return@runCatching false
            val ivLen = bytes[0].toInt() and 0xFF
            if (ivLen !in 12..16 || 1 + ivLen >= bytes.size) return@runCatching false
            val iv = bytes.copyOfRange(1, 1 + ivLen)
            val ct = bytes.copyOfRange(1 + ivLen, bytes.size)
            val plainBytes = keyProvider.unwrapKey(iv, ct)
            val plain = String(plainBytes, Charsets.UTF_8)
            plainBytes.fill(0)
            val parts = plain.split(":")
            if (parts.size != 3) return@runCatching false
            val iters = parts[0].toIntOrNull() ?: return@runCatching false
            PinHasher.verifyPin(pin, PinHasher.PinRecord(parts[1], parts[2], iters))
        }.getOrDefault(false)
        if (ok) resetFailures() else recordFailure()
        return ok
    }

    fun clearPin() {
        file.delete()
        resetFailures()
    }
}

/** API 24–36 safe biometric availability check and prompt launcher. */
object BiometricAuthHelper {
    enum class AuthMode { STRONG_OR_CREDENTIAL, WEAK_BIOMETRIC_ONLY, APP_PIN_FALLBACK }

    fun determineAuthMode(context: Context): AuthMode {
        val manager = BiometricManager.from(context)
        val combined = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        // On API < 30, combined BIOMETRIC_STRONG | DEVICE_CREDENTIAL can return BIOMETRIC_ERROR_UNSUPPORTED.
        val combinedStatus = manager.canAuthenticate(combined)
        if (combinedStatus == BiometricManager.BIOMETRIC_SUCCESS) {
            return AuthMode.STRONG_OR_CREDENTIAL
        }
        val weakStatus = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        return if (weakStatus == BiometricManager.BIOMETRIC_SUCCESS) {
            AuthMode.WEAK_BIOMETRIC_ONLY
        } else {
            AuthMode.APP_PIN_FALLBACK
        }
    }

    fun launchPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFallbackToPin: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val mode = determineAuthMode(activity)
        if (mode == AuthMode.APP_PIN_FALLBACK) {
            onFallbackToPin()
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_NO_BIOMETRICS ||
                        errorCode == BiometricPrompt.ERROR_HW_UNAVAILABLE ||
                        errorCode == BiometricPrompt.ERROR_HW_NOT_PRESENT
                    ) {
                        onFallbackToPin()
                    } else {
                        onError(errString.toString())
                    }
                }
            },
        )
        val infoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
        if (mode == AuthMode.STRONG_OR_CREDENTIAL && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            infoBuilder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            infoBuilder
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .setNegativeButtonText("Use Vault PIN")
        }
        prompt.authenticate(infoBuilder.build())
    }
}

@Singleton
class VaultStorageManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val keyProvider: AndroidKeystoreMasterKeyProvider,
    private val vaultDao: VaultDao,
) {
    private val vaultDir: File get() = File(context.filesDir, "vault").apply { mkdirs() }
    val cipher: VaultCipher = VaultCipher(keyProvider)

    fun vaultFileFor(entry: VaultEntryEntity): File {
        val rootCanonical = vaultDir.canonicalFile
        val target = File(rootCanonical, entry.encryptedFileName).canonicalFile
        require(target.parentFile == rootCanonical) { "Invalid vault file path" }
        return target
    }

    /**
     * Safe import order:
     * 1. Verify StatFs headroom (source size + 32 MiB margin).
     * 2. Encrypt into app-private `.enc` file.
     * 3. Verify header & authenticate chunk 0.
     * 4. Insert VaultEntry into Room.
     * Original file deletion is performed ONLY by the caller after this returns Success.
     */
    suspend fun importVideo(
        sourceUri: Uri,
        displayName: String,
        mimeType: String,
        bucketHint: String?,
        durationMs: Long,
        sizeBytes: Long,
        width: Int,
        height: Int,
    ): Result<VaultEntryEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val avail = StatFs(vaultDir.absolutePath).availableBytes
            val required = sizeBytes.coerceAtLeast(0L) + 32L * 1024L * 1024L
            check(avail >= required) { "Insufficient storage to encrypt video into Vault" }

            val id = UUID.randomUUID().toString()
            val encName = "$id.enc"
            val encFile = File(vaultDir, encName)
            val writtenPlainSize = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                cipher.encryptStream(input, encFile, id)
            } ?: error("Cannot open video URI for vault import")

            check(cipher.verifyEncryptedFile(encFile, id, writtenPlainSize)) {
                encFile.delete()
                "Vault integrity check failed; original file was NOT deleted"
            }

            val entity = VaultEntryEntity(
                id = id,
                encryptedFileName = encName,
                originalDisplayName = displayName,
                originalMimeType = mimeType,
                originalBucketHint = bucketHint,
                durationMs = durationMs,
                sizeBytes = writtenPlainSize,
                width = width,
                height = height,
                addedAtMs = System.currentTimeMillis(),
            )
            try {
                vaultDao.upsert(entity)
            } catch (t: Throwable) {
                encFile.delete()
                throw t
            }
            entity
        }
    }

    suspend fun deleteEntry(entry: VaultEntryEntity) = withContext(Dispatchers.IO) {
        vaultFileFor(entry).delete()
        vaultDao.deleteById(entry.id)
    }

    /** Decrypts a vault entry back to MediaStore Movies/HD Player and removes the encrypted copy only after verified write. */
    suspend fun restoreEntryToGallery(entry: VaultEntryEntity): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val encFile = vaultFileFor(entry)
            check(encFile.exists()) { "Encrypted vault file missing" }
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                android.provider.MediaStore.Video.Media.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, entry.originalDisplayName)
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, entry.originalMimeType.ifBlank { "video/mp4" })
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Movies/HD Player")
                    put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val outUri = context.contentResolver.insert(collection, values)
                ?: error("Unable to create gallery entry for restore")
            try {
                var total = 0L
                cipher.openDecryptSession(encFile, entry.id).use { session ->
                    context.contentResolver.openOutputStream(outUri)?.use { out ->
                        val buf = ByteArray(64 * 1024)
                        var pos = 0L
                        while (pos < session.plaintextSize) {
                            val n = session.readAt(pos, buf, 0, buf.size)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            pos += n
                            total += n
                        }
                    } ?: error("Unable to open output stream for restore")
                    check(total == session.plaintextSize) { "Restored byte count mismatch" }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.update(
                        outUri,
                        android.content.ContentValues().apply { put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0) },
                        null,
                        null,
                    )
                }
                encFile.delete()
                vaultDao.deleteById(entry.id)
                outUri
            } catch (t: Throwable) {
                context.contentResolver.delete(outUri, null, null)
                throw t
            }
        }
    }

    fun buildVaultUri(entryId: String): Uri = Uri.parse("vault://$entryId")
}

/** Custom Media3 DataSource decrypting AES-256-GCM vault chunks strictly in memory on seek. */
@UnstableApi
class VaultDataSource(
    private val vaultStorage: VaultStorageManager,
    private val entryLookup: (String) -> VaultEntryEntity?,
) : BaseDataSource(/* isNetwork = */ false) {
    private var session: VaultDecryptSession? = null
    private var uri: Uri? = null
    private var position: Long = 0L
    private var bytesRemaining: Long = C.LENGTH_UNSET.toLong()
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        if (!VaultSessionGate.isUnlocked()) {
            throw SecurityException("Private Vault is locked.")
        }
        uri = dataSpec.uri
        val entryId = dataSpec.uri.host ?: error("Missing vault entry id")
        val entry = entryLookup(entryId) ?: error("Vault entry not found: $entryId")
        val file = vaultStorage.vaultFileFor(entry)
        transferInitializing(dataSpec)
        val dec = vaultStorage.cipher.openDecryptSession(file, entry.id)
        session = dec
        position = dataSpec.position.coerceAtLeast(0L)
        val available = (dec.plaintextSize - position).coerceAtLeast(0L)
        bytesRemaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
            minOf(dataSpec.length, available)
        } else {
            available
        }
        opened = true
        transferStarted(dataSpec)
        return bytesRemaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        val dec = session ?: return C.RESULT_END_OF_INPUT
        val toRead = minOf(length.toLong(), bytesRemaining).toInt()
        val read = dec.readAt(position, buffer, offset, toRead)
        if (read <= 0) return C.RESULT_END_OF_INPUT
        position += read
        bytesRemaining -= read
        bytesTransferred(read)
        return read
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        uri = null
        runCatching { session?.close() }
        session = null
        if (opened) {
            opened = false
            transferEnded()
        }
    }

    class Factory(
        private val vaultStorage: VaultStorageManager,
        private val entryLookup: (String) -> VaultEntryEntity?,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource = VaultDataSource(vaultStorage, entryLookup)
    }
}
