package com.hdplayer.app.network

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

data class DirectDownloadProgress(val downloadedBytes: Long, val totalBytes: Long)

/**
 * Lawful user-initiated direct HTTPS media downloader (direct flavor only).
 * - Only accepts direct HTTPS media URLs supplied explicitly by the user (zero silent clipboard reading).
 * - Zero DRM bypass, zero third-party site scraping, zero embedded tokens.
 * - Saves cleanly to MediaStore Downloads/HD Player (zero MANAGE_EXTERNAL_STORAGE).
 */
object DirectMediaDownloader {
    val isSupported: Boolean = true
    private const val MAX_BYTES = 2L * 1024L * 1024L * 1024L // 2 GiB safety cap

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.MINUTES)
        .followRedirects(true)
        .followSslRedirects(false)
        .build()

    private val ALLOWED_MEDIA_EXTS = setOf("mp4", "mkv", "webm", "avi", "mov", "3gp", "ts", "m4v", "mp3", "m4a", "flac", "ogg", "wav")

    fun validateUrl(raw: String): Result<String> = runCatching {
        val trimmed = raw.trim()
        val parsed = trimmed.toHttpUrlOrNull() ?: error("Invalid URL.")
        require(parsed.scheme.equals("https", ignoreCase = true)) { "Only HTTPS direct media links are allowed." }
        require(parsed.encodedUsername.isEmpty() && parsed.encodedPassword.isEmpty()) { "Embedded URL credentials are not allowed." }
        trimmed
    }

    suspend fun downloadToDownloads(
        context: Context,
        url: String,
        fileName: String,
        onProgress: (DirectDownloadProgress) -> Unit,
        isCancelled: () -> Boolean,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val safeUrl = validateUrl(url).getOrThrow()
            val rawName = fileName.trim().ifBlank {
                safeUrl.substringAfterLast('/').substringBefore('?').ifBlank { "hdplayer_media.mp4" }
            }.replace(Regex("""[^A-Za-z0-9._-]"""), "_").trimStart('.').take(120).ifBlank { "hdplayer_media.mp4" }
            val ext = rawName.substringAfterLast('.', "").lowercase()
            val cleanName = if (ext in ALLOWED_MEDIA_EXTS) rawName else "${rawName.substringBeforeLast('.')}.mp4"

            val mime = when {
                cleanName.endsWith(".mp3", true) -> "audio/mpeg"
                cleanName.endsWith(".m4a", true) -> "audio/mp4"
                cleanName.endsWith(".flac", true) -> "audio/flac"
                cleanName.endsWith(".ogg", true) -> "audio/ogg"
                cleanName.endsWith(".wav", true) -> "audio/wav"
                cleanName.endsWith(".webm", true) -> "video/webm"
                cleanName.endsWith(".mkv", true) -> "video/x-matroska"
                else -> "video/mp4"
            }

            val req = Request.Builder().url(safeUrl).header("User-Agent", "HDPlayer-DirectDownloader").build()
            val call = client.newCall(req)
            call.execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("Server returned HTTP ${resp.code}")
                val finalUrl = resp.request.url
                if (!finalUrl.scheme.equals("https", true)) throw IOException("Blocked non-HTTPS redirect")
                val ct = resp.header("Content-Type")?.lowercase().orEmpty()
                if (ct.startsWith("text/") || ct.contains("html") || ct.contains("javascript") || ct.contains("android.package-archive")) {
                    throw IOException("Blocked non-media response type: $ct")
                }
                val body = resp.body ?: throw IOException("Empty response body")
                val total = body.contentLength().coerceAtLeast(-1L)
                if (total > MAX_BYTES) throw IOException("File exceeds 2 GB safety limit")

                val resolver = context.contentResolver
                val isAudio = mime.startsWith("audio/")
                val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else if (isAudio) {
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                } else {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, cleanName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/HD Player")
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                }
                val outUri = resolver.insert(collection, values) ?: error("Unable to create Downloads entry")
                try {
                    var written = 0L
                    var lastProgressMs = 0L
                    resolver.openOutputStream(outUri)?.use { out ->
                        body.byteStream().use { input ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                if (isCancelled()) {
                                    call.cancel()
                                    throw IOException("Download cancelled")
                                }
                                val n = input.read(buf)
                                if (n < 0) break
                                written += n
                                if (written > MAX_BYTES) throw IOException("Download exceeded 2 GB limit")
                                out.write(buf, 0, n)
                                val now = System.currentTimeMillis()
                                if (now - lastProgressMs >= 120L || (total > 0 && written == total)) {
                                    lastProgressMs = now
                                    onProgress(DirectDownloadProgress(written, total))
                                }
                            }
                        }
                    } ?: error("Unable to open destination stream")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        resolver.update(outUri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
                    }
                    outUri
                } catch (t: Throwable) {
                    resolver.delete(outUri, null, null)
                    throw t
                }
            }
        }
    }
}
