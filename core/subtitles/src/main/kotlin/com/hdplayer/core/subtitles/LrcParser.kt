package com.hdplayer.core.subtitles

data class LyricLine(val timeMs: Long, val text: String)

/** Pure-Kotlin LRC synced lyrics parser supporting multiple timestamps per line and [offset:] tag. */
object LrcParser {
    private val TIME_TAG = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val OFFSET_TAG = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)

    fun parse(content: String): List<LyricLine> {
        if (content.isBlank()) return emptyList()
        val normalized = content.replace("\r\n", "\n").replace('\r', '\n')
        val offsetMs = OFFSET_TAG.find(normalized)?.groupValues?.get(1)?.toLongOrNull() ?: 0L

        val out = mutableListOf<LyricLine>()
        for (rawLine in normalized.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            val tags = TIME_TAG.findAll(line).toList()
            if (tags.isEmpty()) continue
            val lyricText = line.replace(TIME_TAG, "").trim()
            if (lyricText.isEmpty()) continue
            for (tag in tags) {
                val min = tag.groupValues[1].toLongOrNull() ?: continue
                val sec = tag.groupValues[2].toLongOrNull() ?: continue
                val fracRaw = tag.groupValues[3]
                val fracMs = when (fracRaw.length) {
                    0 -> 0L
                    1 -> fracRaw.toLong() * 100L
                    2 -> fracRaw.toLong() * 10L
                    else -> fracRaw.take(3).toLong()
                }
                val ts = (min * 60_000L + sec * 1_000L + fracMs - offsetMs).coerceAtLeast(0L)
                out += LyricLine(ts, lyricText)
            }
        }
        return out.sortedBy { it.timeMs }
    }

    fun activeLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var lo = 0
        var hi = lines.lastIndex
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lines[mid].timeMs <= positionMs) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }
}
