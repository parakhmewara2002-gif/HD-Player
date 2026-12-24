package com.hdplayer.core.player

import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

interface RandomAccessSource : AutoCloseable {
    val size: Long
    fun readAt(offset: Long, buffer: ByteArray, length: Int): Int
    override fun close() = Unit
}

class FileChannelSource(private val raf: RandomAccessFile) : RandomAccessSource {
    private val channel: FileChannel = raf.channel
    override val size: Long get() = channel.size()

    override fun readAt(offset: Long, buffer: ByteArray, length: Int): Int {
        if (offset < 0L || offset >= size || length <= 0) return -1
        val bb = ByteBuffer.wrap(buffer, 0, minOf(length, buffer.size))
        return channel.read(bb, offset)
    }

    override fun close() {
        runCatching { raf.close() }
    }
}

class ByteArraySource(private val data: ByteArray) : RandomAccessSource {
    override val size: Long get() = data.size.toLong()

    override fun readAt(offset: Long, buffer: ByteArray, length: Int): Int {
        if (offset < 0L || offset >= data.size || length <= 0) return -1
        val avail = minOf(length, data.size - offset.toInt(), buffer.size)
        System.arraycopy(data, offset.toInt(), buffer, 0, avail)
        return avail
    }
}

data class SeekHeadEntry(val elementName: String, val elementId: Long, val fileOffset: Long)

data class ContainerReport(
    val containerLabel: String,
    val docType: String? = null,
    val clusterCount: Int? = null,
    val topLevelElements: List<String> = emptyList(),
    val startSeekHeadEntries: List<SeekHeadEntry> = emptyList(),
    val lateSeekHeadEntries: List<SeekHeadEntry> = emptyList(),
    val cuesPosition: Long? = null,
    val seekIndexVerdict: String,
    val needsMkvSeekFallback: Boolean = false,
)

/**
 * Pure-Kotlin binary container seek-index inspector for Matroska/WebM (EBML) and MP4/MOV (ISO BMFF).
 * Strictly read-only, bounded (caps iterations & wall-clock time), and handles multi-GB files via seeking.
 */
object ContainerSeekInspector {
    private const val MAX_ELEMENTS = 20_000
    private const val MAX_SCAN_MS = 1_500L

    private const val ID_EBML = 0x1A45DFA3L
    private const val ID_DOC_TYPE = 0x4282L
    private const val ID_SEGMENT = 0x18538067L
    private const val ID_SEEK_HEAD = 0x114D9B74L
    private const val ID_SEEK = 0x4DBBL
    private const val ID_SEEK_ID = 0x53ABL
    private const val ID_SEEK_POS = 0x53ACL
    private const val ID_INFO = 0x1549A966L
    private const val ID_TRACKS = 0x1654AE6BL
    private const val ID_ATTACHMENTS = 0x1941A469L
    private const val ID_CLUSTER = 0x1F43B675L
    private const val ID_CUES = 0x1C53BB6BL
    private const val ID_TAGS = 0x1254C367L
    private const val ID_CHAPTERS = 0x1043A770L

    fun inspect(source: RandomAccessSource): ContainerReport {
        if (source.size < 12L) {
            return ContainerReport("Unknown / too small", seekIndexVerdict = "File too small to inspect container index.")
        }
        val magic = ByteArray(12)
        val n = source.readAt(0L, magic, 12)
        if (n < 8) {
            return ContainerReport("Unknown", seekIndexVerdict = "Unable to read file header.")
        }
        // Check EBML Matroska/WebM magic: 1A 45 DF A3
        if ((magic[0].toInt() and 0xFF) == 0x1A &&
            (magic[1].toInt() and 0xFF) == 0x45 &&
            (magic[2].toInt() and 0xFF) == 0xDF &&
            (magic[3].toInt() and 0xFF) == 0xA3
        ) {
            return inspectMatroska(source)
        }
        // Check ISO BMFF (MP4/MOV/M4V): 'ftyp' at bytes 4..7
        if (magic[4] == 'f'.code.toByte() &&
            magic[5] == 't'.code.toByte() &&
            magic[6] == 'y'.code.toByte() &&
            magic[7] == 'p'.code.toByte()
        ) {
            return inspectMp4(source)
        }
        // RIFF/AVI: 'RIFF' .... 'AVI '
        if (magic[0] == 'R'.code.toByte() && magic[1] == 'I'.code.toByte() && magic[2] == 'F'.code.toByte() && magic[3] == 'F'.code.toByte() &&
            magic[8] == 'A'.code.toByte() && magic[9] == 'V'.code.toByte() && magic[10] == 'I'.code.toByte()
        ) {
            return inspectAvi(source)
        }
        return ContainerReport(
            containerLabel = "Other / non-EBML/ISOBMFF",
            seekIndexVerdict = "Header is not Matroska/WebM or MP4/MOV; seekability depends on Media3 extractor.",
        )
    }

    /** Reads the AVI header (strh/strf) so the report shows the exact audio/video codecs inside the file. */
    private fun inspectAvi(source: RandomAccessSource): ContainerReport {
        val limit = minOf(source.size, 256L * 1024L).toInt()
        val buf = ByteArray(limit)
        val n = source.readAt(0L, buf, limit).coerceAtLeast(0)
        fun le32(o: Int): Int = (buf[o].toInt() and 0xFF) or ((buf[o + 1].toInt() and 0xFF) shl 8) or
            ((buf[o + 2].toInt() and 0xFF) shl 16) or ((buf[o + 3].toInt() and 0xFF) shl 24)
        fun le16(o: Int): Int = (buf[o].toInt() and 0xFF) or ((buf[o + 1].toInt() and 0xFF) shl 8)
        fun fourcc(o: Int): String = String(buf, o, 4, Charsets.ISO_8859_1)
        fun tagName(tag: Int): String = when (tag) {
            0x0001 -> "PCM"; 0x0002 -> "MS ADPCM"; 0x0003 -> "IEEE float"; 0x0006 -> "A-law"; 0x0007 -> "mu-law"
            0x0011 -> "IMA ADPCM"; 0x0016 -> "G.723 ADPCM"; 0x0031 -> "MS GSM 6.10"; 0x0050 -> "MPEG layer 2"
            0x0055 -> "MP3"; 0x00FF -> "AAC"; 0x0160 -> "WMA v1"; 0x0161 -> "WMA v2"; 0x0162 -> "WMA Pro"
            0x2000 -> "AC3"; 0x2001 -> "DTS"; 0xFFFE -> "WAVE_FORMAT_EXTENSIBLE"; else -> "unknown"
        }
        val streams = mutableListOf<String>()
        var curType = ""
        var curHandler = ""
        var idx = -1
        fun walk(start: Int, end: Int) {
            var p = start
            while (p + 8 <= end && p + 8 <= n) {
                val id = fourcc(p)
                val size = le32(p + 4)
                val body = p + 8
                if (size < 0) return
                when (id) {
                    "LIST" -> {
                        if (body + 4 <= n) {
                            val listType = fourcc(body)
                            if (listType == "hdrl" || listType == "strl") {
                                if (listType == "strl") idx++
                                walk(body + 4, minOf(body + size, n))
                            }
                        }
                    }
                    "strh" -> if (body + 8 <= n) { curType = fourcc(body); curHandler = fourcc(body + 4) }
                    "strf" -> {
                        if (curType == "auds" && body + 16 <= n) {
                            val tag = le16(body)
                            streams += "AUDIO #$idx: formatTag=0x%04X (%s) %d ch %d Hz %d-bit blockAlign=%d".format(
                                tag, tagName(tag), le16(body + 2), le32(body + 4), le16(body + 14), le16(body + 12),
                            )
                        } else if (curType == "vids" && body + 20 <= n) {
                            streams += "VIDEO #$idx: codec=${fourcc(body + 16).trim()} handler=${curHandler.trim()} ${le32(body + 4)}x${le32(body + 8)}"
                        } else {
                            streams += "STREAM #$idx: type=${curType.trim()} handler=${curHandler.trim()}"
                        }
                    }
                }
                p = body + size + (size and 1)
            }
        }
        walk(12, n)
        val summary = if (streams.isEmpty()) "no stream headers found in first 256 KB" else streams.joinToString("; ")
        return ContainerReport(
            containerLabel = "AVI (RIFF)",
            seekIndexVerdict = "AVI streams: $summary. Seeking via Media3 AVI extractor.",
        )
    }

    private data class Vint(val value: Long, val rawLength: Int, val isUnknown: Boolean)

    private fun readVint(source: RandomAccessSource, offset: Long, maskMarker: Boolean): Vint? {
        val buf = ByteArray(8)
        val read = source.readAt(offset, buf, 8)
        if (read <= 0) return null
        val first = buf[0].toInt() and 0xFF
        if (first == 0) return null
        var len = 1
        var mask = 0x80
        while (len <= 8 && (first and mask) == 0) {
            mask = mask shr 1
            len++
        }
        if (len > 8 || len > read) return null
        var value = (if (maskMarker) (first and (mask - 1)) else first).toLong()
        var allOnes = if (maskMarker) (first and (mask - 1)) == (mask - 1) else false
        for (i in 1 until len) {
            val b = buf[i].toInt() and 0xFF
            value = (value shl 8) or b.toLong()
            if (b != 0xFF) allOnes = false
        }
        return Vint(value, len, maskMarker && allOnes)
    }

    private fun elementName(id: Long): String = when (id) {
        ID_SEEK_HEAD -> "SeekHead"
        ID_INFO -> "Info"
        ID_TRACKS -> "Tracks"
        ID_ATTACHMENTS -> "Attachments"
        ID_CLUSTER -> "Cluster"
        ID_CUES -> "Cues"
        ID_TAGS -> "Tags"
        ID_CHAPTERS -> "Chapters"
        else -> "0x${id.toString(16)}"
    }

    private fun readString(source: RandomAccessSource, offset: Long, length: Int): String {
        val safeLen = length.coerceIn(0, 64)
        val buf = ByteArray(safeLen)
        val n = source.readAt(offset, buf, safeLen).coerceAtLeast(0)
        return String(buf, 0, n, Charsets.US_ASCII).trimEnd('\u0000')
    }

    private fun readUnsignedLong(source: RandomAccessSource, offset: Long, length: Int): Long {
        if (length !in 1..8) return -1L
        val buf = ByteArray(length)
        if (source.readAt(offset, buf, length) < length) return -1L
        var v = 0L
        for (i in 0 until length) v = (v shl 8) or (buf[i].toInt() and 0xFF).toLong()
        return v
    }

    private fun parseSeekHead(source: RandomAccessSource, dataStart: Long, dataSize: Long, segmentDataStart: Long): List<SeekHeadEntry> {
        val out = mutableListOf<SeekHeadEntry>()
        val end = (dataStart + dataSize).coerceAtMost(source.size)
        var pos = dataStart
        var guard = 0
        while (pos < end && guard++ < 64) {
            val id = readVint(source, pos, maskMarker = false) ?: break
            val sz = readVint(source, pos + id.rawLength, maskMarker = true) ?: break
            val bodyStart = pos + id.rawLength + sz.rawLength
            if (sz.isUnknown || bodyStart + sz.value > end) break
            if (id.value == ID_SEEK) {
                var innerPos = bodyStart
                val innerEnd = bodyStart + sz.value
                var targetId = -1L
                var targetRelPos = -1L
                var innerGuard = 0
                while (innerPos < innerEnd && innerGuard++ < 16) {
                    val iid = readVint(source, innerPos, maskMarker = false) ?: break
                    val isz = readVint(source, innerPos + iid.rawLength, maskMarker = true) ?: break
                    val ibody = innerPos + iid.rawLength + isz.rawLength
                    if (isz.isUnknown || ibody + isz.value > innerEnd) break
                    when (iid.value) {
                        ID_SEEK_ID -> targetId = readUnsignedLong(source, ibody, isz.value.toInt())
                        ID_SEEK_POS -> targetRelPos = readUnsignedLong(source, ibody, isz.value.toInt())
                    }
                    innerPos = ibody + isz.value
                }
                if (targetId >= 0L && targetRelPos >= 0L) {
                    out += SeekHeadEntry(elementName(targetId), targetId, segmentDataStart + targetRelPos)
                }
            }
            pos = bodyStart + sz.value
        }
        return out
    }

    private fun inspectMatroska(source: RandomAccessSource): ContainerReport {
        val deadline = System.currentTimeMillis() + MAX_SCAN_MS
        val ebmlId = readVint(source, 0L, maskMarker = false) ?: return ContainerReport("Matroska/WebM", seekIndexVerdict = "Invalid EBML header.")
        val ebmlSize = readVint(source, ebmlId.rawLength.toLong(), maskMarker = true) ?: return ContainerReport("Matroska/WebM", seekIndexVerdict = "Invalid EBML size.")
        val ebmlBodyStart = ebmlId.rawLength.toLong() + ebmlSize.rawLength.toLong()
        val ebmlBodyEnd = (ebmlBodyStart + ebmlSize.value).coerceAtMost(source.size)

        var docType: String? = null
        var p = ebmlBodyStart
        var g = 0
        while (p < ebmlBodyEnd && g++ < 32) {
            val id = readVint(source, p, false) ?: break
            val sz = readVint(source, p + id.rawLength, true) ?: break
            val body = p + id.rawLength + sz.rawLength
            if (sz.isUnknown || body + sz.value > ebmlBodyEnd) break
            if (id.value == ID_DOC_TYPE) docType = readString(source, body, sz.value.toInt())
            p = body + sz.value
        }

        val segId = readVint(source, ebmlBodyEnd, false)
        if (segId == null || segId.value != ID_SEGMENT) {
            return ContainerReport("Matroska/WebM", docType = docType, seekIndexVerdict = "Segment header missing or unreadable.", needsMkvSeekFallback = true)
        }
        val segSize = readVint(source, ebmlBodyEnd + segId.rawLength, true)
            ?: return ContainerReport("Matroska/WebM", docType = docType, seekIndexVerdict = "Segment size missing.", needsMkvSeekFallback = true)
        val segDataStart = ebmlBodyEnd + segId.rawLength + segSize.rawLength
        val segEnd = if (segSize.isUnknown) source.size else (segDataStart + segSize.value).coerceAtMost(source.size)

        val topElems = mutableListOf<String>()
        var firstClusterRecorded = false
        var firstClusterOffset = Long.MAX_VALUE
        var clusterCount = 0
        var cuesPos: Long? = null
        val startSeekHead = mutableListOf<SeekHeadEntry>()
        val lateSeekHead = mutableListOf<SeekHeadEntry>()

        var pos = segDataStart
        var count = 0
        var truncated = false
        while (pos < segEnd && count++ < MAX_ELEMENTS) {
            if (System.currentTimeMillis() > deadline) {
                truncated = true
                break
            }
            val id = readVint(source, pos, false) ?: break
            val sz = readVint(source, pos + id.rawLength, true) ?: break
            val bodyStart = pos + id.rawLength + sz.rawLength
            if (sz.isUnknown || sz.value < 0L || bodyStart > segEnd) break
            val relOffset = pos - segDataStart
            when (id.value) {
                ID_SEEK_HEAD -> {
                    topElems += "SeekHead@$relOffset"
                    val parsed = parseSeekHead(source, bodyStart, sz.value, segDataStart)
                    if (relOffset < firstClusterOffset) startSeekHead += parsed else lateSeekHead += parsed
                }
                ID_INFO -> topElems += "Info@$relOffset"
                ID_TRACKS -> topElems += "Tracks@$relOffset"
                ID_ATTACHMENTS -> topElems += "Attachments@$relOffset"
                ID_CHAPTERS -> topElems += "Chapters@$relOffset"
                ID_TAGS -> topElems += "Tags@$relOffset"
                ID_CUES -> {
                    cuesPos = relOffset
                    topElems += "Cues@$relOffset"
                }
                ID_CLUSTER -> {
                    if (!firstClusterRecorded) {
                        firstClusterRecorded = true
                        firstClusterOffset = relOffset
                        topElems += "Cluster@$relOffset"
                    }
                    clusterCount++
                }
            }
            val next = bodyStart + sz.value
            if (next <= pos || next > segEnd) break
            pos = next
        }

        val startPointsToCues = startSeekHead.any { it.elementId == ID_CUES }
        val latePointsToCues = lateSeekHead.any { it.elementId == ID_CUES }
        val (verdict, needsFallback) = when {
            cuesPos != null && cuesPos < firstClusterOffset ->
                "Cues before Cluster data -> fast seeking should work" to false
            cuesPos != null && startPointsToCues ->
                "Cues at end of file and the SeekHead at the START of the file points to them -> seeking should work" to false
            cuesPos != null && latePointsToCues ->
                "Cues & SeekHead appear AFTER video data (no start SeekHead) -> Media3 may stall or disable seeking!" to true
            cuesPos != null ->
                "Cues exist at @$cuesPos but NO SeekHead at file start points to them -> seeking may fail!" to true
            startPointsToCues && truncated ->
                "Start SeekHead points to Cues (scan time-capped before EOF) -> seeking should work" to false
            else ->
                "No Cues index found -> seeking may fail or jump inaccurately without keyframe/CBR fallback" to true
        }

        return ContainerReport(
            containerLabel = "Matroska/WebM${if (docType != null) " (DocType=$docType)" else ""}",
            docType = docType,
            clusterCount = clusterCount,
            topLevelElements = topElems,
            startSeekHeadEntries = startSeekHead,
            lateSeekHeadEntries = lateSeekHead,
            cuesPosition = cuesPos,
            seekIndexVerdict = if (truncated) "$verdict (partial scan)" else verdict,
            needsMkvSeekFallback = needsFallback,
        )
    }

    private fun inspectMp4(source: RandomAccessSource): ContainerReport {
        val topElems = mutableListOf<String>()
        var moovOffset: Long? = null
        var mdatOffset: Long? = null
        var pos = 0L
        var count = 0
        val hdr = ByteArray(16)
        while (pos + 8L <= source.size && count++ < 2000) {
            if (source.readAt(pos, hdr, 16) < 8) break
            val size32 = ((hdr[0].toLong() and 0xFF) shl 24) or
                ((hdr[1].toLong() and 0xFF) shl 16) or
                ((hdr[2].toLong() and 0xFF) shl 8) or
                (hdr[3].toLong() and 0xFF)
            val type = String(hdr, 4, 4, Charsets.US_ASCII)
            val boxSize = when (size32) {
                0L -> source.size - pos
                1L -> {
                    if (pos + 16L > source.size) break
                    var s = 0L
                    for (i in 8..15) s = (s shl 8) or (hdr[i].toLong() and 0xFF)
                    s
                }
                else -> size32
            }
            if (boxSize < 8L) break
            if (topElems.size < 24) topElems += "$type@$pos"
            when (type) {
                "moov" -> if (moovOffset == null) moovOffset = pos
                "mdat" -> if (mdatOffset == null) mdatOffset = pos
            }
            val next = pos + boxSize
            if (next <= pos || next > source.size) break
            pos = next
        }
        val (verdict, needsFix) = when {
            moovOffset == null -> "moov atom not found -> incomplete/corrupt MP4, seeking may fail" to true
            mdatOffset != null && moovOffset < mdatOffset -> "moov before mdat (faststart) -> seeking should work" to false
            else -> "moov at end after mdat -> large files may seek slowly" to false
        }
        return ContainerReport(
            containerLabel = "MP4/MOV (ISO BMFF)",
            topLevelElements = topElems,
            cuesPosition = moovOffset,
            seekIndexVerdict = verdict,
            needsMkvSeekFallback = needsFix,
        )
    }
}
