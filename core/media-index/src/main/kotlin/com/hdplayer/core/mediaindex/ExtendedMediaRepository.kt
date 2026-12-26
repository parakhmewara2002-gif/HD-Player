package com.hdplayer.core.mediaindex

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.hdplayer.core.database.AudioCacheDao
import com.hdplayer.core.database.AudioCacheEntity
import com.hdplayer.core.database.VideoCacheEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class AudioItem(
    val contentUri: String,
    val mediaStoreId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val dateModifiedSec: Long,
) {
    val albumArtUri: String
        get() = "content://media/external/audio/albumart/$albumId"
}

data class DuplicateGroup(
    val fingerprint: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val items: List<VideoItem>,
) {
    val reclaimableBytes: Long get() = if (items.size > 1) sizeBytes * (items.size - 1) else 0L
}

data class StatusMediaItem(
    val uriString: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isVideo: Boolean,
)

/**
 * Pure-logic duplicate detection + real MediaStore.Audio indexer + lawful SAF Status Saver helper.
 * Zero MANAGE_EXTERNAL_STORAGE, zero package scraping, zero silent clipboard access.
 */
@Singleton
class ExtendedMediaRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val audioCacheDao: AudioCacheDao,
) {
    private val resolver: ContentResolver get() = context.contentResolver
    private val _audioFolders = MutableStateFlow<Map<String, String>>(emptyMap())
    val audioFolders: StateFlow<Map<String, String>> = _audioFolders

    suspend fun refreshAudioLibrary(): List<AudioItem> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<AudioCacheEntity>()
        val folderLookup = mutableMapOf<String, String>()
        var audioQuerySucceeded = false
        runCatching {
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
            val folderColName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.RELATIVE_PATH
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Audio.Media.DATA
            }
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.MIME_TYPE,
                MediaStore.Audio.Media.DATE_MODIFIED,
                folderColName,
            ).let { if (MediaStore.Audio.Media.DATA in it) it else it + MediaStore.Audio.Media.DATA }
            val sel = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            resolver.query(collection, projection, sel, null, "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC")?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val modCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
                val folderCol = c.getColumnIndex(folderColName)
                val dataCol = c.getColumnIndex(MediaStore.Audio.Media.DATA)

                while (c.moveToNext()) {
                    val path = if (dataCol >= 0) c.getString(dataCol) else null
                    if (path != null && isFileGone(path)) continue
                    val id = c.getLong(idCol)
                    val uri = ContentUris.withAppendedId(collection, id).toString()
                    val rawFolder = if (folderCol >= 0) c.getString(folderCol).orEmpty() else ""
                    val folderLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        rawFolder.trim('/').substringAfterLast('/').ifBlank { "Music" }
                    } else {
                        rawFolder.substringBeforeLast('/').substringAfterLast('/').ifBlank { "Music" }
                    }
                    folderLookup[uri] = folderLabel
                    collected += AudioCacheEntity(
                        contentUri = uri,
                        mediaStoreId = id,
                        title = c.getString(titleCol) ?: "Track $id",
                        artist = c.getString(artistCol)?.takeUnless { it == "<unknown>" } ?: "Unknown artist",
                        album = c.getString(albumCol)?.takeUnless { it == "<unknown>" } ?: "Unknown album",
                        albumId = c.getLong(albumIdCol),
                        durationMs = c.getLong(durCol).coerceAtLeast(0L),
                        sizeBytes = c.getLong(sizeCol).coerceAtLeast(0L),
                        mimeType = c.getString(mimeCol) ?: "audio/*",
                        dateModifiedSec = c.getLong(modCol).coerceAtLeast(0L),
                    )
                }
                audioQuerySucceeded = true
            }
        }
        _audioFolders.value = folderLookup
        if (collected.isNotEmpty()) {
            audioCacheDao.upsertAll(collected)
        }
        if (audioQuerySucceeded) {
            val active = collected.mapTo(HashSet()) { it.contentUri }
            audioCacheDao.getAllUris().filterNot { it in active }
                .chunked(500).forEach { audioCacheDao.deleteByUris(it) }
        }
        collected.map { it.toDomain() }
    }

    /** Computes real duplicate video groups using size+duration bucketing + head/mid/tail 64 KB SHA-256 fingerprint. */
    suspend fun findDuplicateVideos(videos: List<VideoItem>): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        val candidates = videos
            .filter { it.sizeBytes > 0L }
            .groupBy { it.sizeBytes to (it.durationMs / 1000L) }
            .values
            .filter { it.size > 1 }

        val groups = mutableListOf<DuplicateGroup>()
        for (bucket in candidates) {
            val byHash = mutableMapOf<String, MutableList<VideoItem>>()
            for (video in bucket) {
                val fp = runCatching {
                    resolver.openInputStream(Uri.parse(video.contentUri))?.use { stream ->
                        partialContentFingerprint(stream, video.sizeBytes)
                    }
                }.getOrNull() ?: continue
                byHash.getOrPut(fp) { mutableListOf() }.add(video)
            }
            byHash.forEach { (fp, list) ->
                if (list.size > 1) {
                    groups += DuplicateGroup(fp, list.first().sizeBytes, list.first().durationMs, list)
                }
            }
        }
        groups.sortedByDescending { it.reclaimableBytes }
    }

    /** Reads user-authorized SAF directory (e.g., Status folder chosen explicitly via ACTION_OPEN_DOCUMENT_TREE). */
    suspend fun listStatusMedia(treeUri: Uri): List<StatusMediaItem> = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext emptyList()
        root.listFiles().mapNotNull { file ->
            if (!file.isFile) return@mapNotNull null
            val name = file.name ?: return@mapNotNull null
            if (name.equals(".nomedia", ignoreCase = true)) return@mapNotNull null
            val mime = file.type.orEmpty()
            val isVideo = mime.startsWith("video/") || name.endsWith(".mp4", true) || name.endsWith(".mkv", true)
            val isImage = mime.startsWith("image/") || name.endsWith(".jpg", true) || name.endsWith(".jpeg", true) || name.endsWith(".png", true)
            if (!isVideo && !isImage) return@mapNotNull null
            StatusMediaItem(
                uriString = file.uri.toString(),
                name = name,
                mimeType = if (mime.isNotBlank()) mime else if (isVideo) "video/mp4" else "image/jpeg",
                sizeBytes = file.length().coerceAtLeast(0L),
                isVideo = isVideo,
            )
        }.sortedByDescending { it.sizeBytes }
    }

    /** Copies a user-selected Status item cleanly into MediaStore Movies/HD Player or Pictures/HD Player. */
    suspend fun saveStatusToGallery(item: StatusMediaItem): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val collection = if (item.isVideo) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                else MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val safeName = item.name.replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), "_").trimStart('.').take(120)
                .ifBlank { if (item.isVideo) "status_video.mp4" else "status_image.jpg" }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, if (item.isVideo) "Movies/HD Player" else "Pictures/HD Player")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val outUri = resolver.insert(collection, values) ?: error("Unable to create MediaStore destination")
            try {
                resolver.openInputStream(Uri.parse(item.uriString))?.use { input ->
                    resolver.openOutputStream(outUri)?.use { output -> input.copyTo(output) }
                        ?: error("Unable to open output stream")
                } ?: error("Unable to read selected status file")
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

    companion object {
        const val SAMPLE_CHUNK_BYTES = 64 * 1024

        fun AudioCacheEntity.toDomain() = AudioItem(
            contentUri = contentUri,
            mediaStoreId = mediaStoreId,
            title = title,
            artist = artist,
            album = album,
            albumId = albumId,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            mimeType = mimeType,
            dateModifiedSec = dateModifiedSec,
        )

        /** Pure-JVM partial SHA-256 fingerprint over head (64KB) + mid (64KB) + tail (64KB) + size. */
        fun partialContentFingerprint(stream: InputStream, sizeBytes: Long): String {
            val md = MessageDigest.getInstance("SHA-256")
            md.update(sizeBytes.toString().toByteArray(Charsets.UTF_8))
            val buf = ByteArray(SAMPLE_CHUNK_BYTES)
            var offset = 0L
            val midStart = (sizeBytes / 2L).coerceAtLeast(0L)
            val tailStart = (sizeBytes - SAMPLE_CHUNK_BYTES).coerceAtLeast(0L)

            fun readWindow(): ByteArray? {
                var filled = 0
                while (filled < buf.size) {
                    val n = stream.read(buf, filled, buf.size - filled)
                    if (n < 0) break
                    filled += n
                }
                return if (filled > 0) buf.copyOf(filled) else null
            }

            fun skipFully(bytes: Long): Long {
                var skipped = 0L
                val drain = ByteArray(8192)
                while (skipped < bytes) {
                    val s = stream.skip(bytes - skipped)
                    if (s > 0L) {
                        skipped += s
                    } else {
                        val r = stream.read(drain, 0, minOf(drain.size.toLong(), bytes - skipped).toInt())
                        if (r < 0) break
                        skipped += r
                    }
                }
                return skipped
            }

            // Head sample
            val head = readWindow()
            if (head != null) {
                md.update(head)
                offset += head.size
            }
            if (sizeBytes <= SAMPLE_CHUNK_BYTES) {
                return md.digest().joinToString("") { "%02x".format(Locale.ROOT, it) }
            }
            // Advance accurately to mid sample (handles partial InputStream.skip!)
            if (midStart > offset) {
                offset += skipFully(midStart - offset)
            }
            val mid = readWindow()
            if (mid != null) {
                md.update(mid)
                offset += mid.size
            }
            // Advance accurately to tail sample
            if (tailStart > offset) {
                skipFully(tailStart - offset)
            }
            val tail = readWindow()
            if (tail != null) md.update(tail)

            return md.digest().joinToString("") { "%02x".format(Locale.ROOT, it) }
        }
    }
}
