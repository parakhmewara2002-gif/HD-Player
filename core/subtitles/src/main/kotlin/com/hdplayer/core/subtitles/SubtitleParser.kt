package com.hdplayer.core.subtitles

import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

enum class SubtitleFormat { SRT, VTT, ASS, SSA, TTML, UNKNOWN }

/** Pure-Kotlin subtitle decoder, parser (SRT/VTT/basic ASS/SSA/TTML), and delay-offset lookup engine. */
object SubtitleParser {
    private val SRT_TIME = Regex("""(\d{1,2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{3})""")
    private val VTT_SHORT_TIME = Regex("""(\d{2}):(\d{2})\.(\d{3})\s*-->\s*(\d{2}):(\d{2})\.(\d{3})""")
    private val ASS_TAGS = Regex("""\{[^}]*\}""")
    private val HTML_TAGS = Regex("""<[^>]+>""")
    private val TTML_P = Regex("""<p[^>]*begin="([^"]+)"[^>]*end="([^"]+)"[^>]*>(.*?)</p>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    fun decodeBytes(bytes: ByteArray, explicitCharset: String? = null): String {
        if (bytes.isEmpty()) return ""
        if (!explicitCharset.isNullOrBlank() && !explicitCharset.equals("AUTO", ignoreCase = true)) {
            return runCatching { String(bytes, Charset.forName(explicitCharset)) }
                .getOrElse { String(bytes, Charsets.UTF_8) }
        }
        // BOM detection
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        // Strict UTF-8 check before falling back to Windows-1252 / ISO-8859-1.
        return runCatching {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(java.nio.ByteBuffer.wrap(bytes)).toString()
        }.getOrElse {
            runCatching { String(bytes, Charset.forName("windows-1252")) }
                .getOrElse { String(bytes, Charsets.ISO_8859_1) }
        }
    }

    fun detectFormat(fileName: String?, content: String): SubtitleFormat {
        val ext = fileName?.substringAfterLast('.', "")?.lowercase().orEmpty()
        return when (ext) {
            "srt" -> SubtitleFormat.SRT
            "vtt" -> SubtitleFormat.VTT
            "ass" -> SubtitleFormat.ASS
            "ssa" -> SubtitleFormat.SSA
            "ttml", "xml", "dfxp" -> SubtitleFormat.TTML
            else -> when {
                content.trimStart().startsWith("WEBVTT") -> SubtitleFormat.VTT
                content.contains("[Script Info]", ignoreCase = true) -> SubtitleFormat.ASS
                content.contains("<tt", ignoreCase = true) -> SubtitleFormat.TTML
                content.contains("-->") -> SubtitleFormat.SRT
                else -> SubtitleFormat.UNKNOWN
            }
        }
    }

    fun parse(content: String, format: SubtitleFormat): List<SubtitleCue> {
        val normalized = content.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.isEmpty()) return emptyList()
        val cues = when (format) {
            SubtitleFormat.SRT, SubtitleFormat.VTT, SubtitleFormat.UNKNOWN -> parseSrtOrVtt(normalized)
            SubtitleFormat.ASS, SubtitleFormat.SSA -> parseAss(normalized)
            SubtitleFormat.TTML -> parseTtml(normalized)
        }
        return cues.sortedBy { it.startMs }
    }

    fun activeCueText(cues: List<SubtitleCue>, positionMs: Long, delayMs: Long = 0L): String? {
        val adjusted = positionMs - delayMs
        val matches = cues.filter { adjusted in it.startMs..it.endMs }
        return if (matches.isEmpty()) null else matches.joinToString("\n") { it.text }
    }

    private fun parseSrtOrVtt(text: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val blocks = text.split(Regex("""\n{2,}"""))
        for (block in blocks) {
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotEmpty() }
            if (lines.isEmpty() || lines[0].startsWith("WEBVTT") || lines[0].startsWith("NOTE")) continue
            val timeIdx = lines.indexOfFirst { it.contains("-->") }
            if (timeIdx < 0) continue
            val timeLine = lines[timeIdx]
            val fullMatch = SRT_TIME.find(timeLine)
            val (startMs, endMs) = if (fullMatch != null) {
                val g = fullMatch.groupValues
                toMs(g[1].toLong(), g[2].toLong(), g[3].toLong(), g[4].toLong()) to
                    toMs(g[5].toLong(), g[6].toLong(), g[7].toLong(), g[8].toLong())
            } else {
                val shortMatch = VTT_SHORT_TIME.find(timeLine) ?: continue
                val g = shortMatch.groupValues
                toMs(0L, g[1].toLong(), g[2].toLong(), g[3].toLong()) to
                    toMs(0L, g[4].toLong(), g[5].toLong(), g[6].toLong())
            }
            if (endMs <= startMs) continue
            val body = lines.drop(timeIdx + 1)
                .joinToString("\n")
                .replace(HTML_TAGS, "")
                .trim()
            if (body.isNotEmpty()) cues += SubtitleCue(startMs, endMs, body)
        }
        return cues
    }

    private fun parseAss(text: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        var formatFields: List<String>? = null
        var inEvents = false
        for (rawLine in text.lines()) {
            val line = rawLine.trim()
            if (line.startsWith("[")) {
                inEvents = line.equals("[Events]", ignoreCase = true)
                continue
            }
            if (!inEvents) continue
            if (line.startsWith("Format:", ignoreCase = true)) {
                formatFields = line.substringAfter(":").split(",").map { it.trim().lowercase() }
                continue
            }
            if (!line.startsWith("Dialogue:", ignoreCase = true)) continue
            val fields = formatFields ?: listOf("layer", "start", "end", "style", "name", "marginl", "marginr", "marginv", "effect", "text")
            val payload = line.substringAfter(":").trimStart()
            val parts = payload.split(",", limit = fields.size)
            if (parts.size < fields.size) continue
            val startIdx = fields.indexOf("start")
            val endIdx = fields.indexOf("end")
            val textIdx = fields.indexOf("text")
            if (startIdx < 0 || endIdx < 0 || textIdx < 0) continue
            val startMs = parseAssTime(parts[startIdx].trim()) ?: continue
            val endMs = parseAssTime(parts[endIdx].trim()) ?: continue
            if (endMs <= startMs) continue
            val cleaned = parts[textIdx]
                .replace(ASS_TAGS, "")
                .replace("\\N", "\n")
                .replace("\\n", "\n")
                .replace("\\h", " ")
                .trim()
            if (cleaned.isNotEmpty()) cues += SubtitleCue(startMs, endMs, cleaned)
        }
        return cues
    }

    private fun parseTtml(text: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        for (m in TTML_P.findAll(text)) {
            val start = parseClockTime(m.groupValues[1]) ?: continue
            val end = parseClockTime(m.groupValues[2]) ?: continue
            if (end <= start) continue
            val body = m.groupValues[3]
                .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
                .replace(HTML_TAGS, "")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&#39;", "'")
                .trim()
            if (body.isNotEmpty()) cues += SubtitleCue(start, end, body)
        }
        return cues
    }

    private fun parseAssTime(value: String): Long? {
        val m = Regex("""(\d+):(\d{2}):(\d{2})\.(\d{2,3})""").matchEntire(value) ?: return null
        val g = m.groupValues
        val frac = if (g[4].length == 2) g[4].toLong() * 10L else g[4].toLong()
        return toMs(g[1].toLong(), g[2].toLong(), g[3].toLong(), frac)
    }

    private fun parseClockTime(value: String): Long? {
        if (value.endsWith("s")) {
            return value.removeSuffix("s").toDoubleOrNull()?.let { (it * 1000.0).toLong() }
        }
        val m = Regex("""(\d{1,2}):(\d{2}):(\d{2})(?:\.(\d{1,3}))?""").matchEntire(value.trim()) ?: return null
        val g = m.groupValues
        val msStr = g[4].padEnd(3, '0').ifEmpty { "0" }
        return toMs(g[1].toLong(), g[2].toLong(), g[3].toLong(), msStr.toLong())
    }

    private fun toMs(h: Long, m: Long, s: Long, ms: Long): Long =
        ((h * 3600L) + (m * 60L) + s) * 1000L + ms
}
