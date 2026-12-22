package com.hdplayer.app.network

import android.content.Context
import android.net.Uri

data class DirectDownloadProgress(val downloadedBytes: Long, val totalBytes: Long)

/** Disabled in play/offline flavor (zero INTERNET permission). */
object DirectMediaDownloader {
    val isSupported: Boolean = false
    fun validateUrl(raw: String): Result<String> = Result.failure(UnsupportedOperationException("Offline flavor"))
    suspend fun downloadToDownloads(
        context: Context,
        url: String,
        fileName: String,
        onProgress: (DirectDownloadProgress) -> Unit,
        isCancelled: () -> Boolean,
    ): Result<Uri> = Result.failure(UnsupportedOperationException("Offline flavor"))
}
