package com.hdplayer.core.common

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test
    fun formatDurationHandlesHoursAndNegative() {
        assertEquals("00:00", Formatters.formatDuration(-500))
        assertEquals("01:05", Formatters.formatDuration(65_000))
        assertEquals("1:02:03", Formatters.formatDuration((3600 + 120 + 3) * 1000L))
    }

    @Test
    fun formatSizeScalesUnits() {
        assertEquals("0 B", Formatters.formatSize(-1))
        assertEquals("512 B", Formatters.formatSize(512))
        assertEquals("1.0 KB", Formatters.formatSize(1024))
        assertEquals("1.5 MB", Formatters.formatSize((1.5 * 1024 * 1024).toLong()))
    }
}
