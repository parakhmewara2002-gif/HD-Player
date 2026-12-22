package com.hdplayer.feature.updater

import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale

data class DownloadProgress(
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long,
)

class InsufficientStorageException(message: String) : IOException(message)

/**
 * Resumable APK downloader writing strictly to a fixed private path (`updates/hdplayer-update.apk.part`).
 * - Always re-requests the canonical GitHub URL (never persists short-lived CDN redirect URLs).
 * - Checks StatFs headroom (expectedSize * 2 + 50 MiB).
 * - Handles 206 Partial Content (verifying Content-Range total), 200 restart, 416 reset, and single 403/410 CDN retry.
 * - Verifies full-file SHA-256 constant-time before atomic rename to `hdplayer-update.apk`.
 */
class ApkDownloader(
    private val updatesDir: File,
    private val client: UpdateMetadataClient,
    private val freeSpaceProvider: (File) -> Long = { dir ->
        dir.mkdirs()
        StatFs(dir.absolutePath).availableBytes
    },
) {
    private val partFile: File get() = File(updatesDir, PART_NAME)
    private val metaFile: File get() = File(updatesDir, META_NAME)
    val finalFile: File get() = File(updatesDir, FINAL_NAME)

    suspend fun download(
        asset: UpdateAsset,
        onProgress: (DownloadProgress) -> Unit,
        isCancelled: () -> Boolean,
    ): File = withContext(Dispatchers.IO) {
        updatesDir.mkdirs()
        require(asset.apkSizeBytes in 1L..UpdateConfig.MAX_APK_BYTES) {
            "APK size out of allowed range"
        }
        val requiredHeadroom = asset.apkSizeBytes * 2L + STORAGE_MARGIN_BYTES
        val available = freeSpaceProvider(updatesDir)
        if (available < requiredHeadroom) {
            throw InsufficientStorageException(
                "Need at least ${requiredHeadroom / (1024 * 1024)} MB free to safely download and install update."
            )
        }

        // Discard partial file if it belongs to a different asset/hash or exceeds declared size.
        val sidecar = readSidecar()
        var existingLen = if (
            partFile.exists() &&
            partFile.length() <= asset.apkSizeBytes &&
            sidecar?.expectedSha256 == asset.apkSha256 &&
            sidecar.url == asset.apkDownloadUrl
        ) {
            partFile.length()
        } else {
            partFile.delete()
            metaFile.delete()
            0L
        }
        var etag = if (existingLen > 0L) sidecar?.etag else null
        var retriedCdnExpiry = false

        var completedFile: File? = null
        while (completedFile == null) {
            if (isCancelled()) throw IOException("Download cancelled")
            val headers = mutableMapOf("User-Agent" to "HDPlayer-Updater")
            if (existingLen > 0L && existingLen < asset.apkSizeBytes) {
                headers["Range"] = "bytes=$existingLen-"
                if (!etag.isNullOrBlank()) headers["If-Range"] = etag!!
            }

            val response = client.executeWithValidatedRedirects(asset.apkDownloadUrl, headers)

            response.use { resp ->
                if ((resp.code == 403 || resp.code == 410) && !retriedCdnExpiry) {
                    retriedCdnExpiry = true
                    return@use
                }
                if (resp.code == 416) {
                    partFile.delete()
                    existingLen = 0L
                    etag = null
                    return@use
                }
                if (resp.code == 200) {
                    // Server ignored Range or artifact changed; restart from byte 0.
                    partFile.delete()
                    existingLen = 0L
                    etag = resp.header("ETag")
                } else if (resp.code == 206) {
                    val rangeHeader = resp.header("Content-Range")
                    if (!isValidContentRange(rangeHeader, existingLen, asset.apkSizeBytes)) {
                        partFile.delete()
                        existingLen = 0L
                        etag = null
                        return@use
                    }
                    etag = resp.header("ETag") ?: etag
                } else {
                    throw IOException("Download failed with HTTP ${resp.code}")
                }

                writeSidecar(Sidecar(asset.apkDownloadUrl, asset.apkSha256, asset.apkSizeBytes, etag))
                val body = resp.body ?: throw IOException("Empty download response")
                val append = resp.code == 206 && existingLen > 0L
                val startTimeMs = System.currentTimeMillis()
                var bytesWrittenThisSession = 0L
                var currentTotal = if (append) existingLen else 0L

                val outStream = if (append) {
                    FileOutputStream(partFile, true)
                } else {
                    FileOutputStream(partFile, false)
                }
                outStream.use { out ->
                    body.byteStream().use { input ->
                        val buf = ByteArray(16 * 1024)
                        var lastUiReportMs = 0L
                        var lastSpaceCheckBytes = currentTotal
                        while (true) {
                            if (isCancelled()) throw IOException("Download cancelled")
                            val n = input.read(buf)
                            if (n < 0) break
                            if (currentTotal + n > asset.apkSizeBytes) {
                                partFile.delete()
                                metaFile.delete()
                                throw IOException("Downloaded file exceeded declared size")
                            }
                            if (currentTotal - lastSpaceCheckBytes >= 1024L * 1024L) {
                                lastSpaceCheckBytes = currentTotal
                                if (freeSpaceProvider(updatesDir) < MIN_MIDSTREAM_FREE_BYTES) {
                                    throw InsufficientStorageException("Storage ran low during update download")
                                }
                            }
                            out.write(buf, 0, n)
                            currentTotal += n
                            bytesWrittenThisSession += n
                            val nowMs = System.currentTimeMillis()
                            if (nowMs - lastUiReportMs >= 120L || currentTotal == asset.apkSizeBytes) {
                                lastUiReportMs = nowMs
                                val elapsedSec = ((nowMs - startTimeMs).coerceAtLeast(1L)) / 1000.0
                                val speed = (bytesWrittenThisSession / elapsedSec).toLong()
                                onProgress(DownloadProgress(currentTotal, asset.apkSizeBytes, speed))
                            }
                        }
                    }
                    out.fd.sync()
                }

                if (currentTotal != asset.apkSizeBytes) {
                    throw IOException("Incomplete download ($currentTotal / ${asset.apkSizeBytes} bytes)")
                }

                val actualSha256 = sha256Hex(partFile)
                val expectedBytes = hexToBytes(asset.apkSha256)
                val actualBytes = hexToBytes(actualSha256)
                if (expectedBytes.size != 32 || !MessageDigest.isEqual(actualBytes, expectedBytes)) {
                    partFile.delete()
                    metaFile.delete()
                    throw SecurityException("APK SHA-256 integrity mismatch; file deleted")
                }

                if (finalFile.exists()) finalFile.delete()
                check(partFile.renameTo(finalFile)) { "Failed to finalize downloaded APK" }
                metaFile.delete()
                completedFile = finalFile
            }
        }
        completedFile!!
    }

    fun clearAll() {
        partFile.delete()
        metaFile.delete()
        finalFile.delete()
    }

    fun cleanupStale(maxAgeMs: Long = 48L * 3600L * 1000L) {
        val cutoff = System.currentTimeMillis() - maxAgeMs
        updatesDir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) file.delete()
        }
    }

    private fun isValidContentRange(header: String?, expectedStart: Long, expectedTotal: Long): Boolean {
        if (header.isNullOrBlank()) return false
        val m = CONTENT_RANGE_REGEX.matchEntire(header.trim()) ?: return false
        val start = m.groupValues[1].toLongOrNull() ?: return false
        val total = m.groupValues[3].toLongOrNull() ?: return false
        return start == expectedStart && total == expectedTotal
    }

    private data class Sidecar(val url: String, val expectedSha256: String, val expectedSize: Long, val etag: String?)

    private fun readSidecar(): Sidecar? = runCatching {
        if (!metaFile.exists()) return null
        val lines = metaFile.readLines()
        if (lines.size < 3) return null
        Sidecar(lines[0], lines[1], lines[2].toLong(), lines.getOrNull(3)?.ifBlank { null })
    }.getOrNull()

    private fun writeSidecar(s: Sidecar) {
        metaFile.writeText("${s.url}\n${s.expectedSha256}\n${s.expectedSize}\n${s.etag.orEmpty()}")
    }

    companion object {
        const val PART_NAME = "hdplayer-update.apk.part"
        const val META_NAME = "hdplayer-update.meta"
        const val FINAL_NAME = "hdplayer-update.apk"
        const val STORAGE_MARGIN_BYTES = 50L * 1024L * 1024L
        private const val MIN_MIDSTREAM_FREE_BYTES = 16L * 1024L * 1024L
        private val CONTENT_RANGE_REGEX = Regex("""bytes\s+(\d+)-(\d+)/(\d+)""")

        fun sha256Hex(file: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    md.update(buf, 0, n)
                }
            }
            return md.digest().joinToString("") { "%02x".format(Locale.ROOT, it) }
        }

        fun hexToBytes(hex: String): ByteArray {
            val clean = hex.lowercase(Locale.ROOT)
            val out = ByteArray(clean.length / 2)
            for (i in out.indices) {
                out[i] = clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
            return out
        }
    }
}
