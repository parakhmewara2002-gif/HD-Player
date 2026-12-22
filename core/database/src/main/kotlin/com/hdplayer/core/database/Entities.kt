package com.hdplayer.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "video_cache",
    indices = [
        Index("bucket_id"),
        Index("date_modified_sec"),
        Index("display_name"),
    ],
)
data class VideoCacheEntity(
    @PrimaryKey @ColumnInfo("content_uri") val contentUri: String,
    @ColumnInfo("media_store_id") val mediaStoreId: Long?,
    @ColumnInfo("bucket_id") val bucketId: String,
    @ColumnInfo("folder_name") val folderName: String,
    @ColumnInfo("display_name") val displayName: String,
    @ColumnInfo("duration_ms") val durationMs: Long,
    @ColumnInfo("size_bytes") val sizeBytes: Long,
    @ColumnInfo("width") val width: Int,
    @ColumnInfo("height") val height: Int,
    @ColumnInfo("mime_type") val mimeType: String,
    @ColumnInfo("date_modified_sec") val dateModifiedSec: Long,
    @ColumnInfo("is_hidden") val isHidden: Boolean = false,
    @ColumnInfo("is_favorite") val isFavorite: Boolean = false,
)

@Entity(
    tableName = "playback_history",
    indices = [Index("last_played_at_ms")],
)
data class PlaybackHistoryEntity(
    @PrimaryKey @ColumnInfo("content_uri") val contentUri: String,
    @ColumnInfo("display_name") val displayName: String,
    @ColumnInfo("last_played_at_ms") val lastPlayedAtMs: Long,
    @ColumnInfo("position_ms") val positionMs: Long,
    @ColumnInfo("duration_ms") val durationMs: Long,
    @ColumnInfo("completed") val completed: Boolean = false,
    @ColumnInfo("playback_speed") val playbackSpeed: Float = 1.0f,
    @ColumnInfo("aspect_ratio_mode") val aspectRatioMode: String = "FIT",
    @ColumnInfo("brightness_override") val brightnessOverride: Float? = null,
)

@Entity(
    tableName = "playlists",
    indices = [Index(value = ["name"], unique = true)],
)
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "name", collate = ColumnInfo.NOCASE) val name: String,
    @ColumnInfo("cover_uri") val coverUri: String? = null,
    @ColumnInfo("created_at_ms") val createdAtMs: Long,
    @ColumnInfo("updated_at_ms") val updatedAtMs: Long,
    @ColumnInfo(name = "media_type", defaultValue = "VIDEO") val mediaType: String = "VIDEO",
)

@Entity(
    tableName = "audio_cache",
    indices = [Index("artist"), Index("album"), Index("title")],
)
data class AudioCacheEntity(
    @PrimaryKey @ColumnInfo("content_uri") val contentUri: String,
    @ColumnInfo("media_store_id") val mediaStoreId: Long,
    @ColumnInfo("title") val title: String,
    @ColumnInfo("artist") val artist: String,
    @ColumnInfo("album") val album: String,
    @ColumnInfo("album_id") val albumId: Long,
    @ColumnInfo("duration_ms") val durationMs: Long,
    @ColumnInfo("size_bytes") val sizeBytes: Long,
    @ColumnInfo("mime_type") val mimeType: String,
    @ColumnInfo("date_modified_sec") val dateModifiedSec: Long,
)

@Entity(
    tableName = "playlist_entries",
    primaryKeys = ["playlist_id", "content_uri"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlist_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("playlist_id")],
)
data class PlaylistEntryEntity(
    @ColumnInfo("playlist_id") val playlistId: Long,
    @ColumnInfo("content_uri") val contentUri: String,
    @ColumnInfo("display_name") val displayName: String,
    @ColumnInfo("sort_order") val sortOrder: Int,
    @ColumnInfo("added_at_ms") val addedAtMs: Long,
)

@Entity(
    tableName = "video_bookmarks",
    indices = [Index("content_uri")],
)
data class VideoBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo("content_uri") val contentUri: String,
    @ColumnInfo("position_ms") val positionMs: Long,
    @ColumnInfo("label") val label: String,
    @ColumnInfo("created_at_ms") val createdAtMs: Long,
)

@Entity(tableName = "subtitle_associations")
data class SubtitleAssociationEntity(
    @PrimaryKey @ColumnInfo("content_uri") val contentUri: String,
    @ColumnInfo("subtitle_uri") val subtitleUri: String?,
    @ColumnInfo("enabled") val enabled: Boolean = true,
    @ColumnInfo("track_id") val trackId: String? = null,
    @ColumnInfo("delay_ms") val delayMs: Long = 0L,
    @ColumnInfo("encoding") val encoding: String? = null,
)

@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
    @PrimaryKey @ColumnInfo("id") val id: String,
    @ColumnInfo("encrypted_file_name") val encryptedFileName: String,
    @ColumnInfo("original_display_name") val originalDisplayName: String,
    @ColumnInfo("original_mime_type") val originalMimeType: String,
    @ColumnInfo("original_bucket_hint") val originalBucketHint: String?,
    @ColumnInfo("duration_ms") val durationMs: Long,
    @ColumnInfo("size_bytes") val sizeBytes: Long,
    @ColumnInfo("width") val width: Int,
    @ColumnInfo("height") val height: Int,
    @ColumnInfo("added_at_ms") val addedAtMs: Long,
)

@Entity(tableName = "trash_fallback_entries")
data class TrashFallbackEntryEntity(
    @PrimaryKey @ColumnInfo("id") val id: String,
    @ColumnInfo("staged_path") val stagedPath: String,
    @ColumnInfo("original_uri") val originalUri: String,
    @ColumnInfo("display_name") val displayName: String,
    @ColumnInfo("trashed_at_ms") val trashedAtMs: Long,
    @ColumnInfo("expires_at_ms") val expiresAtMs: Long,
)

@Entity(tableName = "eq_presets")
data class EqPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo("name") val name: String,
    @ColumnInfo("band_levels_json") val bandLevelsJson: String,
    @ColumnInfo("bass_boost") val bassBoost: Int = 0,
    @ColumnInfo("virtualizer") val virtualizer: Int = 0,
    @ColumnInfo("is_built_in") val isBuiltIn: Boolean = false,
)
