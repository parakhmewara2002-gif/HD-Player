package com.hdplayer.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Singleton

@Database(
    entities = [
        VideoCacheEntity::class,
        PlaybackHistoryEntity::class,
        PlaylistEntity::class,
        PlaylistEntryEntity::class,
        VideoBookmarkEntity::class,
        SubtitleAssociationEntity::class,
        VaultEntryEntity::class,
        TrashFallbackEntryEntity::class,
        EqPresetEntity::class,
        AudioCacheEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class HdPlayerDatabase : RoomDatabase() {
    abstract fun videoCacheDao(): VideoCacheDao
    abstract fun playbackHistoryDao(): PlaybackHistoryDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun subtitleAssociationDao(): SubtitleAssociationDao
    abstract fun vaultDao(): VaultDao
    abstract fun trashFallbackDao(): TrashFallbackDao
    abstract fun eqPresetDao(): EqPresetDao
    abstract fun audioCacheDao(): AudioCacheDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `playlists` ADD COLUMN `media_type` TEXT NOT NULL DEFAULT 'VIDEO'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audio_cache` (
                        `content_uri` TEXT NOT NULL,
                        `media_store_id` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `album` TEXT NOT NULL,
                        `album_id` INTEGER NOT NULL,
                        `duration_ms` INTEGER NOT NULL,
                        `size_bytes` INTEGER NOT NULL,
                        `mime_type` TEXT NOT NULL,
                        `date_modified_sec` INTEGER NOT NULL,
                        PRIMARY KEY(`content_uri`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_audio_cache_artist` ON `audio_cache` (`artist`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_audio_cache_album` ON `audio_cache` (`album`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_audio_cache_title` ON `audio_cache` (`title`)")
            }
        }

        val BUILT_IN_PRESETS = listOf(
            EqPresetEntity(id = 1, name = "Normal", bandLevelsJson = "[0,0,0,0,0]", bassBoost = 0, isBuiltIn = true),
            EqPresetEntity(id = 2, name = "Bass Boost", bandLevelsJson = "[600,400,100,0,0]", bassBoost = 550, isBuiltIn = true),
            EqPresetEntity(id = 3, name = "Vocal", bandLevelsJson = "[-200,100,450,350,0]", bassBoost = 0, isBuiltIn = true),
            EqPresetEntity(id = 4, name = "Flat", bandLevelsJson = "[0,0,0,0,0]", bassBoost = 0, isBuiltIn = true),
            EqPresetEntity(id = 5, name = "Rock", bandLevelsJson = "[450,250,-100,300,500]", bassBoost = 300, isBuiltIn = true),
            EqPresetEntity(id = 6, name = "Pop", bandLevelsJson = "[-100,250,400,200,-100]", bassBoost = 150, isBuiltIn = true),
            EqPresetEntity(id = 7, name = "Classical", bandLevelsJson = "[300,200,0,250,350]", bassBoost = 100, isBuiltIn = true),
            EqPresetEntity(id = 8, name = "Techno", bandLevelsJson = "[500,300,0,200,450]", bassBoost = 450, isBuiltIn = true),
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): HdPlayerDatabase {
        lateinit var db: HdPlayerDatabase
        db = Room.databaseBuilder(context, HdPlayerDatabase::class.java, "hdplayer.db")
            .addMigrations(HdPlayerDatabase.MIGRATION_1_2)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(database: SupportSQLiteDatabase) {
                    super.onCreate(database)
                    CoroutineScope(Dispatchers.IO).launch {
                        if (db.eqPresetDao().count() == 0) {
                            db.eqPresetDao().insertAll(HdPlayerDatabase.BUILT_IN_PRESETS)
                        }
                    }
                }
            })
            .build()
        return db
    }

    @Provides fun provideVideoCacheDao(db: HdPlayerDatabase): VideoCacheDao = db.videoCacheDao()
    @Provides fun provideHistoryDao(db: HdPlayerDatabase): PlaybackHistoryDao = db.playbackHistoryDao()
    @Provides fun providePlaylistDao(db: HdPlayerDatabase): PlaylistDao = db.playlistDao()
    @Provides fun provideBookmarkDao(db: HdPlayerDatabase): BookmarkDao = db.bookmarkDao()
    @Provides fun provideSubtitleDao(db: HdPlayerDatabase): SubtitleAssociationDao = db.subtitleAssociationDao()
    @Provides fun provideVaultDao(db: HdPlayerDatabase): VaultDao = db.vaultDao()
    @Provides fun provideTrashDao(db: HdPlayerDatabase): TrashFallbackDao = db.trashFallbackDao()
    @Provides fun provideEqDao(db: HdPlayerDatabase): EqPresetDao = db.eqPresetDao()
    @Provides fun provideAudioCacheDao(db: HdPlayerDatabase): AudioCacheDao = db.audioCacheDao()
}
