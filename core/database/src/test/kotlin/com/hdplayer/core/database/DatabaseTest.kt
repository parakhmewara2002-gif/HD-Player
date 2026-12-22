package com.hdplayer.core.database

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class DatabaseTest {
    private lateinit var db: HdPlayerDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            HdPlayerDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun playlistCascadeDeletesEntriesAndEnforcesUniqueNocaseName() = runTest {
        val now = System.currentTimeMillis()
        val id = db.playlistDao().insertPlaylist(PlaylistEntity(name = "Watch Later", createdAtMs = now, updatedAtMs = now))
        db.playlistDao().upsertEntry(PlaylistEntryEntity(id, "content://v/1", "clip1.mp4", 0, now))
        assertEquals(1, db.playlistDao().observeEntries(id).first().size)

        val dupErr = runCatching {
            db.playlistDao().insertPlaylist(PlaylistEntity(name = "watch later", createdAtMs = now, updatedAtMs = now))
        }.exceptionOrNull()
        assertTrue(dupErr is SQLiteConstraintException)

        db.playlistDao().deletePlaylist(id)
        assertTrue(db.playlistDao().observeEntries(id).first().isEmpty())
    }

    @Test
    fun videoCacheHistoryVaultAndTrashCrudWork() = runTest {
        val video = VideoCacheEntity(
            contentUri = "content://v/10",
            mediaStoreId = 10L,
            bucketId = "b1",
            folderName = "Movies",
            displayName = "sample.mp4",
            durationMs = 60_000L,
            sizeBytes = 10_000L,
            width = 1920,
            height = 1080,
            mimeType = "video/mp4",
            dateModifiedSec = 100L,
        )
        db.videoCacheDao().upsertAll(listOf(video))
        db.videoCacheDao().setFavorite("content://v/10", true)
        assertEquals(1, db.videoCacheDao().observeFavorites().first().size)

        db.playbackHistoryDao().upsert(
            PlaybackHistoryEntity("content://v/10", "sample.mp4", 200L, 15_000L, 60_000L)
        )
        assertEquals(15_000L, db.playbackHistoryDao().getByUri("content://v/10")?.positionMs)

        db.vaultDao().upsert(VaultEntryEntity("u1", "u1.enc", "secret.mp4", "video/mp4", "Movies", 10_000L, 5_000L, 1280, 720, 300L))
        assertEquals(1, db.vaultDao().observeAll().first().size)

        db.trashFallbackDao().upsert(TrashFallbackEntryEntity("t1", "/tmp/t1.bin", "content://v/11", "old.mp4", 100L, 500L))
        assertEquals(1, db.trashFallbackDao().getExpired(600L).size)
    }
}
