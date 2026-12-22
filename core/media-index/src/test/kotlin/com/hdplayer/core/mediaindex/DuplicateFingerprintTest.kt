package com.hdplayer.core.mediaindex

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.io.ByteArrayInputStream

class DuplicateFingerprintTest {
    @Test
    fun partialFingerprintMatchesIdenticalAndDetectsEdits() {
        val size = 200_000
        val a = ByteArray(size) { (it % 233).toByte() }
        val b = a.copyOf()
        val c = a.copyOf().also { it[size - 10] = (it[size - 10].toInt() xor 0x55).toByte() }

        val hA = ExtendedMediaRepository.partialContentFingerprint(ByteArrayInputStream(a), size.toLong())
        val hB = ExtendedMediaRepository.partialContentFingerprint(ByteArrayInputStream(b), size.toLong())
        val hC = ExtendedMediaRepository.partialContentFingerprint(ByteArrayInputStream(c), size.toLong())
        assertEquals(hA, hB)
        assertNotEquals(hA, hC)

        // Regression test: partial InputStream.skip() returning <= 17 bytes per call must produce identical hash.
        val partialSkipStream = object : ByteArrayInputStream(a) {
            override fun skip(n: Long): Long = super.skip(minOf(n, 17L))
        }
        val hPartial = ExtendedMediaRepository.partialContentFingerprint(partialSkipStream, size.toLong())
        assertEquals(hA, hPartial)
    }

    @Test
    fun sortsAndAggregatesFoldersCleanly() {
        val items = listOf(
            VideoItem("u1", 1, "b1", "Movies", "b.mp4", 10_000, 500, 1280, 720, "video/mp4", 10),
            VideoItem("u2", 2, "b1", "Movies", "a.mp4", 20_000, 1500, 1920, 1080, "video/mp4", 20),
        )
        val sortedName = MediaIndexRepository.sortVideos(items, SortField.NAME, ascending = true)
        assertEquals("a.mp4", sortedName.first().displayName)
        val sortedRes = MediaIndexRepository.sortVideos(items, SortField.RESOLUTION, ascending = false)
        assertEquals("a.mp4", sortedRes.first().displayName)
        val folders = MediaIndexRepository.aggregateFolders(items)
        assertEquals(1, folders.size)
        assertEquals(2000L, folders.first().totalSizeBytes)
    }
}
