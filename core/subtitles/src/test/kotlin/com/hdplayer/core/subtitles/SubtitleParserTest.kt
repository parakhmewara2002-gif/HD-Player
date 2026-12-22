package com.hdplayer.core.subtitles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleParserTest {
    @Test
    fun parsesSrtWithHtmlAndDelayOffset() {
        val srt = """
            1
            00:00:01,000 --> 00:00:03,500
            <i>Hello</i> world

            2
            00:00:05,000 --> 00:00:07,000
            Second line
        """.trimIndent()
        val cues = SubtitleParser.parse(srt, SubtitleFormat.SRT)
        assertEquals(2, cues.size)
        assertEquals("Hello world", SubtitleParser.activeCueText(cues, 2000L))
        assertNull(SubtitleParser.activeCueText(cues, 4000L))
        assertEquals("Hello world", SubtitleParser.activeCueText(cues, 2500L, delayMs = 500L))
    }

    @Test
    fun parsesVttShortTimestamps() {
        val vtt = """
            WEBVTT

            00:02.100 --> 00:04.200
            Short VTT cue
        """.trimIndent()
        val fmt = SubtitleParser.detectFormat("clip.vtt", vtt)
        assertEquals(SubtitleFormat.VTT, fmt)
        val cues = SubtitleParser.parse(vtt, fmt)
        assertEquals(1, cues.size)
        assertEquals("Short VTT cue", SubtitleParser.activeCueText(cues, 3000L))
    }

    @Test
    fun parsesAssStrippingOverrideTags() {
        val ass = """
            [Script Info]
            Title: Test
            [Events]
            Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
            Dialogue: 0,0:00:01.00,0:00:04.50,Default,,0,0,0,,{\pos(100,200)\b1}Hi\NThere
        """.trimIndent()
        val cues = SubtitleParser.parse(ass, SubtitleFormat.ASS)
        assertEquals(1, cues.size)
        assertEquals("Hi\nThere", cues[0].text)
    }

    @Test
    fun parsesTtml() {
        val ttml = """<tt><body><p begin="00:00:01.000" end="00:00:03.000">Alpha &amp; Beta</p></body></tt>"""
        val cues = SubtitleParser.parse(ttml, SubtitleFormat.TTML)
        assertEquals(1, cues.size)
        assertEquals("Alpha & Beta", cues[0].text)
    }

    @Test
    fun decodesUtf8BomAndWindows1252Fallback() {
        val bomBytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "Caf\u00e9".toByteArray(Charsets.UTF_8)
        assertEquals("Café", SubtitleParser.decodeBytes(bomBytes))

        val cp1252 = byteArrayOf(0x43, 0x61, 0x66, 0xE9.toByte())
        assertTrue(SubtitleParser.decodeBytes(cp1252).startsWith("Caf"))
    }
}
