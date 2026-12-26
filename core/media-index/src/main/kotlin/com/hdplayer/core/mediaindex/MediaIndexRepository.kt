package com.hdplayer.core.mediaindex

import android.app.PendingIntent
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import androidx.documentfile.provider.DocumentFile
import com.hdplayer.core.database.TrashFallbackDao
import com.hdplayer.core.database.TrashFallbackEntryEntity
import com.hdplayer.core.database.VideoCacheDao
import com.hdplayer.core.database.VideoCacheEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class VideoItem(
    val contentUri: String,
    val mediaStoreId: Long?,
    val bucketId: String,
    val folderName: String,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val dateModifiedSec: Long,
    val isFavorite: Boolean = false,
)

data class FolderSummary(
    val bucketId: String,
    val folderName: String,
    val videoCount: Int,
    val totalSizeBytes: Long,
    val previewUri: String?,
    val latestModifiedSec: Long,
)

enum class SortField { NAME, DATE, SIZE, DURATION, RESOLUTION }

/** True only when the file definitely does not exist; permission errors count as "still there". */
internal fun isFileGone(path: String): Boolean = try {
    Os.stat(path)
    false
} catch (e: ErrnoException) {
    e.errno == OsConstants.ENOENT
}

@Singleton
class MediaIndexRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val videoCacheDao: VideoCacheDao,
    private val trashFallbackDao: TrashFallbackDao,
) {
    private val resolver: ContentResolver get() = context.contentResolver

    fun observeMediaStoreChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, observer)
        trySend(Unit)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }

    suspend fun refreshIndex(
        safFolders: Set<String> = emptySet(),
        excludedFolders: Set<String> = emptySet(),
        minDurationMs: Long = 0L,
        showHiddenNomedia: Boolean = false,
    ): List<VideoItem> = withContext(Dispatchers.IO) {
        val collected = LinkedHashMap<String, VideoCacheEntity>()
        val existingFavorites = runCatching { videoCacheDao.getFavoriteUris().toHashSet() }.getOrDefault(emptySet())
        var mediaStoreQuerySucceeded = false
        val stalePaths = mutableListOf<String>()

        runCatching {
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.BUCKET_ID,
                MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.WIDTH,
                MediaStore.Video.Media.HEIGHT,
                MediaStore.Video.Media.MIME_TYPE,
                MediaStore.Video.Media.DATE_MODIFIED,
                MediaStore.Video.Media.DATA,
            )
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val sortOrder = "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
            resolver.query(collection, projection, null, null, sortOrder)?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val bucketCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
                val folderCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val wCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val hCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val mimeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val modCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                val dataCol = c.getColumnIndex(MediaStore.Video.Media.DATA)

                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    // A file manager can delete a file while MediaStore still holds its row.
                    val path = if (dataCol >= 0) c.getString(dataCol) else null
                    if (path != null && isFileGone(path)) {
                        stalePaths += path
                        continue
                    }
                    val bucketId = c.getString(bucketCol) ?: "unknown"
                    if (bucketId in excludedFolders) continue
                    val duration = c.getLong(durCol).coerceAtLeast(0L)
                    if (duration < minDurationMs) continue
                    val uri = ContentUris.withAppendedId(collection, id).toString()
                    collected[uri] = VideoCacheEntity(
                        contentUri = uri,
                        mediaStoreId = id,
                        bucketId = bucketId,
                        folderName = c.getString(folderCol) ?: "Internal Storage",
                        displayName = c.getString(nameCol) ?: "video_$id",
                        durationMs = duration,
                        sizeBytes = c.getLong(sizeCol).coerceAtLeast(0L),
                        width = c.getInt(wCol).coerceAtLeast(0),
                        height = c.getInt(hCol).coerceAtLeast(0),
                        mimeType = c.getString(mimeCol) ?: "video/*",
                        dateModifiedSec = c.getLong(modCol).coerceAtLeast(0L),
                        isHidden = false,
                        isFavorite = uri in existingFavorites,
                    )
                }
                mediaStoreQuerySucceeded = true
            }
        }

        // Index user-picked SAF folders (persisted via takePersistableUriPermission).
        for (treeStr in safFolders) {
            runCatching {
                val treeUri = Uri.parse(treeStr)
                val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return@runCatching
                val folderName = rootDoc.name ?: "SAF Folder"
                val bucketId = "saf:${treeStr.hashCode()}"
                if (bucketId in excludedFolders) return@runCatching
                scanSafDirectory(rootDoc, bucketId, folderName, collected, existingFavorites, showHiddenNomedia = showHiddenNomedia)
            }
        }

        if (collected.isNotEmpty()) {
            videoCacheDao.upsertAll(collected.values.toList())
        }
        if (mediaStoreQuerySucceeded) {
            val stale = videoCacheDao.getAllUris().filterNot { it in collected }
            stale.chunked(500).forEach { videoCacheDao.deleteByUris(it) }
        }
        rescanStalePaths(stalePaths)
        collected.values.map { it.toDomain() }
    }

    private val rescannedPaths = HashSet<String>()

    /** Asks the system to drop stale MediaStore rows. Each path once, to avoid an observer loop. */
    private fun rescanStalePaths(paths: List<String>) {
        val fresh = synchronized(rescannedPaths) { paths.filter { rescannedPaths.add(it) } }
        if (fresh.isNotEmpty()) {
            MediaScannerConnection.scanFile(context, fresh.toTypedArray(), null, null)
        }
    }

    /** MediaStore URIs from [uris] whose video is no longer available (deleted or trashed). */
    suspend fun findMissing(uris: List<String>): Set<String> = withContext(Dispatchers.IO) {
        uris.filter { it.startsWith("content://media/") }.filterTo(HashSet()) { uri ->
            runCatching {
                resolver.query(Uri.parse(uri), arrayOf(MediaStore.MediaColumns.DATA), null, null, null)?.use { c ->
                    !c.moveToFirst() || c.getString(0)?.let { isFileGone(it) } == true
                } ?: false
            }.getOrDefault(false)
        }
    }

    /** Every video MediaStore knows in a folder, including ones the library filters out. */
    suspend fun folderVideoUris(bucketId: String): List<Uri> = withContext(Dispatchers.IO) {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        val out = mutableListOf<Uri>()
        runCatching {
            resolver.query(
                collection,
                arrayOf(MediaStore.Video.Media._ID),
                "${MediaStore.Video.Media.BUCKET_ID} = ?",
                arrayOf(bucketId),
                null,
            )?.use { c ->
                while (c.moveToNext()) out += ContentUris.withAppendedId(collection, c.getLong(0))
            }
        }
        out
    }

    /** Permanently deletes SAF documents. Returns how many were removed. */
    suspend fun deleteSafDocuments(uris: List<String>): Int = withContext(Dispatchers.IO) {
        uris.count { uri ->
            runCatching { DocumentsContract.deleteDocument(resolver, Uri.parse(uri)) }.getOrDefault(false)
        }
    }

    private suspend fun scanSafDirectory(
        dir: DocumentFile,
        bucketId: String,
        folderName: String,
        out: MutableMap<String, VideoCacheEntity>,
        existingFavorites: Set<String>,
        depth: Int = 0,
        showHiddenNomedia: Boolean = false,
    ) {
        if (depth > 4) return
        val children = dir.listFiles()
        if (!showHiddenNomedia && children.any { it.name.equals(".nomedia", ignoreCase = true) }) return
        children.forEach { child ->
            if (child.isDirectory) {
                scanSafDirectory(child, bucketId, child.name ?: folderName, out, existingFavorites, depth + 1, showHiddenNomedia)
            } else {
                val mime = child.type ?: ""
                val name = child.name ?: "video"
                val isVideo = mime.startsWith("video/") || VIDEO_EXTS.any { name.endsWith(it, ignoreCase = true) }
                if (!isVideo) return@forEach
                val uriStr = child.uri.toString()
                if (uriStr in out) return@forEach
                out[uriStr] = VideoCacheEntity(
                    contentUri = uriStr,
                    mediaStoreId = null,
                    bucketId = bucketId,
                    folderName = folderName,
                    displayName = name,
                    durationMs = 0L,
                    sizeBytes = child.length().coerceAtLeast(0L),
                    width = 0,
                    height = 0,
                    mimeType = if (mime.startsWith("video/")) mime else "video/*",
                    dateModifiedSec = (child.lastModified() / 1000L).coerceAtLeast(0L),
                    isHidden = false,
                    isFavorite = uriStr in existingFavorites,
                )
            }
        }
    }

    fun resolveDisplayName(uri: Uri): String {
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = c.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Video"
    }

    fun buildTrashRequest(uris: List<Uri>, trashed: Boolean = true): PendingIntent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || uris.isEmpty()) return null
        return MediaStore.createTrashRequest(resolver, uris, trashed)
    }

    fun buildDeleteRequest(uris: List<Uri>): PendingIntent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || uris.isEmpty()) return null
        return MediaStore.createDeleteRequest(resolver, uris)
    }

    fun buildWriteRequest(uris: List<Uri>): PendingIntent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || uris.isEmpty()) return null
        return MediaStore.createWriteRequest(resolver, uris)
    }

    /** API 24–29 trash staging fallback: copies into app-private filesDir/trash before caller removes original. */
    suspend fun stageToFallbackTrash(uri: Uri, displayName: String, retentionDays: Int = 30): Result<TrashFallbackEntryEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trashDir = File(context.filesDir, "trash").apply { mkdirs() }
                val sourceSize = runCatching {
                    resolver.openAssetFileDescriptor(uri, "r")?.use { it.length.coerceAtLeast(0L) } ?: 0L
                }.getOrDefault(0L)
                val avail = android.os.StatFs(trashDir.absolutePath).availableBytes
                check(avail >= sourceSize + 32L * 1024L * 1024L) { "Insufficient storage to move file to Trash" }
                val id = UUID.randomUUID().toString()
                val stagedFile = File(trashDir, "$id.bin")
                try {
                    resolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(stagedFile).use { output -> input.copyTo(output) }
                    } ?: error("Unable to open video URI for staging")
                    val now = System.currentTimeMillis()
                    val entry = TrashFallbackEntryEntity(
                        id = id,
                        stagedPath = stagedFile.absolutePath,
                        originalUri = uri.toString(),
                        displayName = displayName,
                        trashedAtMs = now,
                        expiresAtMs = now + retentionDays * 86_400_000L,
                    )
                    trashFallbackDao.upsert(entry)
                    entry
                } catch (t: Throwable) {
                    stagedFile.delete()
                    throw t
                }
            }
        }

    suspend fun renameVideo(uri: Uri, newDisplayName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = newDisplayName.trim()
            require(clean.isNotEmpty() && clean.length <= 200) { "File name must be 1–200 characters." }
            require(!clean.contains('/') && !clean.contains('\\') && !clean.contains("..") && clean.none { it.code < 32 }) {
                "File name contains invalid path characters."
            }
            val values = android.content.ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, clean)
            }
            val updated = resolver.update(uri, values, null, null)
            check(updated > 0) { "System denied rename (grant write permission or rename via file manager)." }
        }
    }

    suspend fun restoreFallbackTrashEntry(id: String): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val entry = trashFallbackDao.getById(id) ?: error("Trash entry not found.")
            val file = File(entry.stagedPath)
            check(file.exists()) { "Staged trash file is missing." }
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val values = android.content.ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, entry.displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/HD Player")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val outUri = resolver.insert(collection, values) ?: error("Unable to restore into MediaStore.")
            try {
                file.inputStream().use { input ->
                    resolver.openOutputStream(outUri)?.use { output -> input.copyTo(output) }
                        ?: error("Unable to open output stream for restore.")
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    resolver.update(outUri, android.content.ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
                }
                file.delete()
                trashFallbackDao.deleteById(id)
                outUri
            } catch (t: Throwable) {
                resolver.delete(outUri, null, null)
                throw t
            }
        }
    }

    suspend fun emptyFallbackTrash() = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "trash")
        dir.listFiles()?.forEach { it.delete() }
        trashFallbackDao.getExpired(Long.MAX_VALUE).forEach { trashFallbackDao.deleteById(it.id) }
    }

    suspend fun deleteFallbackTrashEntry(id: String) = withContext(Dispatchers.IO) {
        val entry = trashFallbackDao.getById(id) ?: return@withContext
        File(entry.stagedPath).delete()
        trashFallbackDao.deleteById(id)
    }

    suspend fun purgeExpiredFallbackTrash() = withContext(Dispatchers.IO) {
        val expired = trashFallbackDao.getExpired(System.currentTimeMillis())
        expired.forEach {
            File(it.stagedPath).delete()
            trashFallbackDao.deleteById(it.id)
        }
    }

    suspend fun queryTrashedVideosApi30(): List<VideoItem> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return@withContext emptyList()
        val items = mutableListOf<VideoItem>()
        runCatching {
            val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.WIDTH,
                MediaStore.Video.Media.HEIGHT,
                MediaStore.Video.Media.MIME_TYPE,
                MediaStore.Video.Media.DATE_MODIFIED,
            )
            val selection = "${MediaStore.MediaColumns.IS_TRASHED} = 1"
            val args = android.os.Bundle().apply {
                putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_ONLY)
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
            }
            resolver.query(collection, projection, args, null)?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val wCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val hCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val mimeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val modCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    items += VideoItem(
                        contentUri = ContentUris.withAppendedId(collection, id).toString(),
                        mediaStoreId = id,
                        bucketId = "trash",
                        folderName = "Trash",
                        displayName = c.getString(nameCol) ?: "video_$id",
                        durationMs = c.getLong(durCol).coerceAtLeast(0L),
                        sizeBytes = c.getLong(sizeCol).coerceAtLeast(0L),
                        width = c.getInt(wCol).coerceAtLeast(0),
                        height = c.getInt(hCol).coerceAtLeast(0),
                        mimeType = c.getString(mimeCol) ?: "video/*",
                        dateModifiedSec = c.getLong(modCol).coerceAtLeast(0L),
                    )
                }
            }
        }
        items
    }

    companion object {
        private val VIDEO_EXTS = listOf(".mp4", ".mkv", ".webm", ".avi", ".mov", ".3gp", ".ts", ".flv", ".m4v")

        fun VideoCacheEntity.toDomain() = VideoItem(
            contentUri = contentUri,
            mediaStoreId = mediaStoreId,
            bucketId = bucketId,
            folderName = folderName,
            displayName = displayName,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            width = width,
            height = height,
            mimeType = mimeType,
            dateModifiedSec = dateModifiedSec,
            isFavorite = isFavorite,
        )

        fun aggregateFolders(videos: List<VideoItem>): List<FolderSummary> =
            videos.groupBy { it.bucketId }
                .map { (bucketId, list) ->
                    val latest = list.maxByOrNull { it.dateModifiedSec }
                    FolderSummary(
                        bucketId = bucketId,
                        folderName = list.first().folderName,
                        videoCount = list.size,
                        totalSizeBytes = list.sumOf { it.sizeBytes },
                        previewUri = latest?.contentUri,
                        latestModifiedSec = latest?.dateModifiedSec ?: 0L,
                    )
                }
                .sortedByDescending { it.latestModifiedSec }

        fun sortVideos(videos: List<VideoItem>, field: SortField, ascending: Boolean): List<VideoItem> {
            val base = when (field) {
                SortField.NAME -> videos.sortedBy { it.displayName.lowercase() }
                SortField.DATE -> videos.sortedBy { it.dateModifiedSec }
                SortField.SIZE -> videos.sortedBy { it.sizeBytes }
                SortField.DURATION -> videos.sortedBy { it.durationMs }
                SortField.RESOLUTION -> videos.sortedBy { it.width.toLong() * it.height.toLong() }
            }
            return if (ascending) base else base.reversed()
        }
    }
}
