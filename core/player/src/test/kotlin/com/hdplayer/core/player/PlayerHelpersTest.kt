package com.hdplayer.core.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerHelpersTest {
    @Test
    fun abRepeatBoundsLoopsOnlyWhenActiveAndAtOrPastEnd() {
        val inactive = AbRepeatBounds(startMs = 5_000L, endMs = null)
        assertFalse(inactive.isActive)
        assertFalse(inactive.shouldLoop(10_000L))

        val invalid = AbRepeatBounds(startMs = 10_000L, endMs = 5_000L)
        assertFalse(invalid.isActive)

        val active = AbRepeatBounds(startMs = 5_000L, endMs = 15_000L)
        assertTrue(active.isActive)
        assertFalse(active.shouldLoop(14_999L))
        assertTrue(active.shouldLoop(15_000L))
        assertTrue(active.shouldLoop(16_000L))
    }

    @Test
    fun playbackQueueNavigatesAndValidatesStreamUrls() {
        PlaybackQueue.setQueue(
            listOf(QueueEntry("content://1", "A"), QueueEntry("content://2", "B")),
            startIndex = 0,
        )
        assertTrue(PlaybackQueue.hasNext())
        assertFalse(PlaybackQueue.hasPrevious())
        assertEquals("B", PlaybackQueue.moveTo(1)?.title)
        assertEquals("B", PlaybackQueue.moveTo(99)?.title)
        assertFalse(PlaybackQueue.hasNext())

        assertTrue(PlaybackQueue.validateStreamUrl("https://example.com/live.m3u8").isSuccess)
        assertTrue(PlaybackQueue.validateStreamUrl("rtsp://cam.example.com/stream").isSuccess)
        assertTrue(PlaybackQueue.validateStreamUrl("http://example.com/video.mp4").isFailure)
        assertTrue(PlaybackQueue.validateStreamUrl("rtmp://example.com/live").isFailure)
        assertTrue(PlaybackQueue.validateStreamUrl("smb://server/share/a.mp4").isFailure)
        assertTrue(PlaybackQueue.validateStreamUrl("ftp://host/a.mp4").isFailure)
        assertTrue(PlaybackQueue.validateStreamUrl("javascript:alert(1)").isFailure)
        assertTrue(PlaybackQueue.validateStreamUrl("https:///missing-host.mp4").isFailure)
        assertTrue(PlaybackQueue.validateStreamUrl("https://user:pass@example.com/a.mp4").isFailure)
        assertTrue(PlaybackQueue.validateStreamUrl("https://example.com/a.mp4\r\nX-Injected: 1").isFailure)
        assertTrue(PlaybackQueue.validateStreamUrl("").isFailure)
    }

    @Test
    fun visualFilterModeEnforcesMutualExclusionAndValidMatrices() {
        assertTrue(VisualFilterMode.CLARITY.conflictsWith(VisualFilterMode.RG))
        assertTrue(VisualFilterMode.HDR.conflictsWith(VisualFilterMode.BY))
        assertTrue(VisualFilterMode.GR.conflictsWith(VisualFilterMode.CLARITY))
        assertFalse(VisualFilterMode.CLARITY.conflictsWith(VisualFilterMode.HDR))
        assertFalse(VisualFilterMode.RG.conflictsWith(VisualFilterMode.GR))
        assertFalse(VisualFilterMode.OFF.conflictsWith(VisualFilterMode.RG))
        assertEquals(null, VisualFilterMode.OFF.colorMatrixArray())
        VisualFilterMode.entries.filter { it != VisualFilterMode.OFF }.forEach { mode ->
            val matrix = mode.colorMatrixArray()
            assertEquals("Expected 4x5 matrix for $mode", 20, matrix?.size)
        }
    }

    @Test
    fun playerQuickButtonsParseDeduplicateAndFallbackSafely() {
        assertEquals(PlayerQuickButton.DEFAULT_SLOTS, PlayerQuickButton.fromCsv("BAD,UNKNOWN"))
        assertEquals(PlayerQuickButton.DEFAULT_SLOTS, PlayerQuickButton.fromCsv("SPEED,SPEED,SUBS"))
        val custom = PlayerQuickButton.fromCsv("FILTER,BOOKMARK,BG_PLAY,SLEEP,RATIO")
        assertEquals(listOf(PlayerQuickButton.FILTER, PlayerQuickButton.BOOKMARK, PlayerQuickButton.BG_PLAY, PlayerQuickButton.SLEEP), custom)
        assertEquals("FILTER,BOOKMARK,BG_PLAY,SLEEP", PlayerQuickButton.toCsv(custom))
    }

    @Test
    fun aspectRatioModesExposeCinemaAndScreenValues() {
        assertEquals(16f / 9f, AspectRatioMode.RATIO_16_9.ratioValue!!, 0.001f)
        assertEquals(4f / 3f, AspectRatioMode.RATIO_4_3.ratioValue!!, 0.001f)
        assertEquals(18f / 9f, AspectRatioMode.RATIO_18_9.ratioValue!!, 0.001f)
        assertEquals(21f / 9f, AspectRatioMode.RATIO_21_9.ratioValue!!, 0.001f)
        assertEquals(null, AspectRatioMode.FIT.ratioValue)
        assertEquals(null, AspectRatioMode.ORIGINAL.ratioValue)
    }

    @Test
    fun playbackQueueEnqueueNextAndEndPreserveOrder() {
        PlaybackQueue.setQueue(listOf(QueueEntry("1", "A"), QueueEntry("2", "B")), 0)
        PlaybackQueue.enqueueNext(QueueEntry("3", "C"))
        PlaybackQueue.enqueueEnd(QueueEntry("4", "D"))
        assertEquals(listOf("A", "C", "B", "D"), PlaybackQueue.items.map { it.title })
    }
}
