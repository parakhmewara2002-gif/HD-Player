package com.hdplayer.core.subtitles

import org.junit.Assert.assertEquals
import org.junit.Test

class LrcParserTest {
    @Test
    fun parsesMultiTagAndOffsetAndFindsActiveLine() {
        val sample = """
            [ti:Sample Track]
            [ar:HD Artist]
            [offset:500]
            [00:02.00][00:10.500]Chorus line
            [00:05.50]Verse line
        """.trimIndent()
        val lines = LrcParser.parse(sample)
        assertEquals(3, lines.size)
        assertEquals(1500L, lines[0].timeMs)
        assertEquals("Chorus line", lines[0].text)
        assertEquals(5000L, lines[1].timeMs)
        assertEquals("Verse line", lines[1].text)
        assertEquals(10000L, lines[2].timeMs)

        assertEquals(-1, LrcParser.activeLineIndex(lines, 1000L))
        assertEquals(0, LrcParser.activeLineIndex(lines, 2000L))
        assertEquals(1, LrcParser.activeLineIndex(lines, 7500L))
        assertEquals(2, LrcParser.activeLineIndex(lines, 15000L))
    }

    @Test
    fun ignoresEmptyAndInvalidLines() {
        assertEquals(0, LrcParser.parse("[ar:Only Tag]\n\nplain text").size)
    }
}
