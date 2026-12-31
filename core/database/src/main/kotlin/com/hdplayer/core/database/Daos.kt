package com.hdplayer.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoCacheDao {
    @Query("SELECT * FROM video_cache WHERE is_hidden = 0 ORDER BY date_modified_sec DESC")
    fun observeVisibleVideos(): Flow<List<VideoCacheEntity>>

    @Query("SELECT * FROM video_cache WHERE is_favorite = 1 ORDER BY display_name ASC")
    fun observeFavorites(): Flow<List<VideoCacheEntity>>

    @Query("SELECT content_uri FROM video_cache WHERE is_favorite = 1")
    suspend fun getFavoriteUris(): List<String>

    @Query("SELECT * FROM video_cache WHERE content_uri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): VideoCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(videos: List<VideoCacheEntity>)

    @Query("UPDATE video_cache SET is_favorite = :favorite WHERE content_uri = :uri")
    suspend fun setFavorite(uri: String, favorite: Boolean)

    @Query("SELECT content_uri FROM video_cache")
    suspend fun getAllUris(): List<String>

    /** Callers must pass chunks below SQLite's bind-parameter limit (999 on old devices). */
    @Query("DELETE FROM video_cache WHERE content_uri IN (:uris)")
    suspend fun deleteByUris(uris: List<String>)

    @Query("DELETE FROM video_cache")
    suspend fun clearAll()
}

@Dao
interface PlaybackHistoryDao {
    @Query("SELECT * FROM playback_history ORDER BY last_played_at_ms DESC")
    fun observeAll(): Flow<List<PlaybackHistoryEntity>>

    @Query("SELECT * FROM playback_history WHERE content_uri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): PlaybackHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PlaybackHistoryEntity)

    @Query("DELETE FROM playback_history WHERE content_uri = :uri")
    suspend fun deleteByUri(uri: String)

    @Query("DELETE FROM playback_history")
    suspend fun clearAll()
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY updated_at_ms DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    suspend fun getPlaylist(id: Long): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, updated_at_ms = :updatedAtMs WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String, updatedAtMs: Long)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("SELECT * FROM playlist_entries WHERE playlist_id = :playlistId ORDER BY sort_order ASC, added_at_ms ASC")
    fun observeEntries(playlistId: Long): Flow<List<PlaylistEntryEntity>>

    @Query("SELECT * FROM playlist_entries ORDER BY sort_order ASC, added_at_ms ASC")
    fun observeAllEntries(): Flow<List<PlaylistEntryEntity>>

    @Query("SELECT COALESCE(MAX(sort_order), -1) + 1 FROM playlist_entries WHERE playlist_id = :playlistId")
    suspend fun nextSortOrder(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: PlaylistEntryEntity)

    @Query("DELETE FROM playlist_entries WHERE playlist_id = :playlistId AND content_uri = :uri")
    suspend fun removeEntry(playlistId: Long, uri: String)

    @Query("UPDATE playlist_entries SET sort_order = :sortOrder WHERE playlist_id = :playlistId AND content_uri = :uri")
    suspend fun updateSortOrder(playlistId: Long, uri: String, sortOrder: Int)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM video_bookmarks WHERE content_uri = :uri ORDER BY position_ms ASC")
    fun observeForVideo(uri: String): Flow<List<VideoBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: VideoBookmarkEntity): Long

    @Query("DELETE FROM video_bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE video_bookmarks SET label = :label WHERE id = :id")
    suspend fun updateLabel(id: Long, label: String)

    @Query("DELETE FROM video_bookmarks WHERE content_uri = :uri")
    suspend fun deleteAllForVideo(uri: String)

    @Query("SELECT COUNT(*) FROM video_bookmarks WHERE content_uri = :uri")
    suspend fun countForVideo(uri: String): Int
}

@Dao
interface SubtitleAssociationDao {
    @Query("SELECT * FROM subtitle_associations WHERE content_uri = :uri LIMIT 1")
    suspend fun getForVideo(uri: String): SubtitleAssociationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SubtitleAssociationEntity)

    @Query("DELETE FROM subtitle_associations WHERE content_uri = :uri")
    suspend fun deleteForVideo(uri: String)
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_entries ORDER BY added_at_ms DESC")
    fun observeAll(): Flow<List<VaultEntryEntity>>

    @Query("SELECT * FROM vault_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VaultEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: VaultEntryEntity)

    @Query("DELETE FROM vault_entries WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface TrashFallbackDao {
    @Query("SELECT * FROM trash_fallback_entries ORDER BY trashed_at_ms DESC")
    fun observeAll(): Flow<List<TrashFallbackEntryEntity>>

    @Query("SELECT * FROM trash_fallback_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TrashFallbackEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: TrashFallbackEntryEntity)

    @Query("DELETE FROM trash_fallback_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM trash_fallback_entries WHERE expires_at_ms <= :nowMs")
    suspend fun getExpired(nowMs: Long): List<TrashFallbackEntryEntity>
}

@Dao
interface EqPresetDao {
    @Query("SELECT * FROM eq_presets ORDER BY is_built_in DESC, id ASC")
    fun observeAll(): Flow<List<EqPresetEntity>>

    @Query("SELECT COUNT(*) FROM eq_presets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<EqPresetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preset: EqPresetEntity): Long

    @Query("UPDATE eq_presets SET name = :name WHERE id = :id AND is_built_in = 0")
    suspend fun renameCustom(id: Long, name: String)

    @Query("DELETE FROM eq_presets WHERE id = :id AND is_built_in = 0")
    suspend fun deleteCustom(id: Long)
}

@Dao
interface AudioCacheDao {
    @Query("SELECT * FROM audio_cache ORDER BY title COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<AudioCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tracks: List<AudioCacheEntity>)

    @Query("SELECT content_uri FROM audio_cache")
    suspend fun getAllUris(): List<String>

    @Query("DELETE FROM audio_cache WHERE content_uri IN (:uris)")
    suspend fun deleteByUris(uris: List<String>)

    @Query("DELETE FROM audio_cache")
    suspend fun clearAll()
}
