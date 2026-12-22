package com.hdplayer.core.player

import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.SeekPoint
import androidx.media3.extractor.TrackOutput
import androidx.media3.extractor.mkv.MatroskaExtractor
import java.nio.ByteBuffer

data class MatroskaHeaderInfo(
    val segmentDataStart: Long,
    val timecodeScaleNs: Long,
    val durationUs: Long,
    val cuesFileOffsets: List<Long>,
    val chainedSeekHeadOffsets: List<Long>,
)

data class MatroskaCuePoints(
    val timesUs: LongArray,
    val positions: LongArray,
)

/**
 * Pure-Kotlin Matroska header / chained SeekHead / Cues parser (100% JVM unit-testable).
 * Resolves the Media3 1.5.1 MatroskaExtractor limitation where `SeekHead -> SeekHead -> Cues`
 * (common in multi-audio mkvmerge files >1 GB) causes `SeekMap.Unseekable` and snaps seeks to 0:00.
 */
object MatroskaCueIndexParser {
    const val ID_EBML = 0x1A45DFA3L
    const val ID_SEGMENT = 0x18538067L
    const val ID_SEEK_HEAD = 0x114D9B74L
    const val ID_SEEK = 0x4DBBL
    const val ID_SEEK_ID = 0x53ABL
    const val ID_SEEK_POS = 0x53ACL
    const val ID_INFO = 0x1549A966L
    const val ID_TIMECODE_SCALE = 0x2AD7B1L
    const val ID_DURATION = 0x4489L
    const val ID_CLUSTER = 0x1F43B675L
    const val ID_CUES = 0x1C53BB6BL
    const val ID_CUE_POINT = 0xBBL
    const val ID_CUE_TIME = 0xB3L
    const val ID_CUE_TRACK_POSITIONS = 0xB7L
    const val ID_CUE_CLUSTER_POSITION = 0xF1L
    const val DEFAULT_TIMECODE_SCALE_NS = 1_000_000L

    data class Vint(val value: Long, val length: Int, val isUnknown: Boolean)

    fun readVint(data: ByteArray, offset: Int, end: Int, maskMarker: Boolean): Vint? {
        if (offset < 0 || offset >= end) return null
        val first = data[offset].toInt() and 0xFF
        if (first == 0) return null
        var len = 1
        var mask = 0x80
        while (len <= 8 && (first and mask) == 0) {
            mask = mask shr 1
            len++
        }
        if (len > 8 || offset + len > end) return null
        var value = (if (maskMarker) (first and (mask - 1)) else first).toLong()
        var allOnes = if (maskMarker) (first and (mask - 1)) == (mask - 1) else false
        for (i in 1 until len) {
            val b = data[offset + i].toInt() and 0xFF
            value = (value shl 8) or b.toLong()
            if (b != 0xFF) allOnes = false
        }
        return Vint(value, len, maskMarker && allOnes)
    }

    private fun readUInt(data: ByteArray, offset: Int, len: Int): Long {
        if (len !in 1..8 || offset + len > data.size) return -1L
        var v = 0L
        for (i in 0 until len) v = (v shl 8) or (data[offset + i].toInt() and 0xFF).toLong()
        return v
    }

    private fun readFloat(data: ByteArray, offset: Int, len: Int): Double? {
        if (offset + len > data.size) return null
        return when (len) {
            4 -> ByteBuffer.wrap(data, offset, 4).float.toDouble()
            8 -> ByteBuffer.wrap(data, offset, 8).double
            else -> null
        }
    }

    /** Parses the start of a Matroska file (EBML + Segment + early SeekHeads + Info). */
    fun parseStartHeader(data: ByteArray, length: Int = data.size): MatroskaHeaderInfo? {
        val end = length.coerceAtMost(data.size)
        val ebmlId = readVint(data, 0, end, maskMarker = false) ?: return null
        if (ebmlId.value != ID_EBML) return null
        val ebmlSize = readVint(data, ebmlId.length, end, maskMarker = true) ?: return null
        if (ebmlSize.isUnknown) return null
        val segPos = ebmlId.length + ebmlSize.length + ebmlSize.value.toInt()
        if (segPos >= end) return null

        val segId = readVint(data, segPos, end, maskMarker = false) ?: return null
        if (segId.value != ID_SEGMENT) return null
        val segSize = readVint(data, segPos + segId.length, end, maskMarker = true) ?: return null
        val segDataStart = (segPos + segId.length + segSize.length).toLong()

        var timecodeScale = DEFAULT_TIMECODE_SCALE_NS
        var durationUnits: Double? = null
        val cuesOffsets = mutableListOf<Long>()
        val seekHeadOffsets = mutableListOf<Long>()

        var pos = segDataStart.toInt()
        var guard = 0
        while (pos < end && guard++ < 64) {
            val id = readVint(data, pos, end, maskMarker = false) ?: break
            val sz = readVint(data, pos + id.length, end, maskMarker = true) ?: break
            val bodyStart = pos + id.length + sz.length
            if (id.value == ID_CLUSTER) break // Stop before video data!
            if (sz.isUnknown || sz.value < 0L || bodyStart + sz.value > end) break
            val bodyEnd = bodyStart + sz.value.toInt()
            when (id.value) {
                ID_SEEK_HEAD -> {
                    val (cues, chains) = parseSeekHeadBody(data, bodyStart, bodyEnd, segDataStart)
                    cuesOffsets += cues
                    seekHeadOffsets += chains
                }
                ID_INFO -> {
                    var ip = bodyStart
                    var ig = 0
                    while (ip < bodyEnd && ig++ < 64) {
                        val iid = readVint(data, ip, bodyEnd, false) ?: break
                        val isz = readVint(data, ip + iid.length, bodyEnd, true) ?: break
                        val ibody = ip + iid.length + isz.length
                        if (isz.isUnknown || ibody + isz.value > bodyEnd) break
                        when (iid.value) {
                            ID_TIMECODE_SCALE -> {
                                val v = readUInt(data, ibody, isz.value.toInt())
                                if (v > 0L) timecodeScale = v
                            }
                            ID_DURATION -> durationUnits = readFloat(data, ibody, isz.value.toInt())
                        }
                        ip = ibody + isz.value.toInt()
                    }
                }
                ID_CUES -> cuesOffsets += pos.toLong()
            }
            pos = bodyEnd
        }

        val durationUs = if (durationUnits != null && durationUnits > 0.0) {
            ((durationUnits * timecodeScale.toDouble()) / 1000.0).toLong()
        } else {
            C.TIME_UNSET
        }
        return MatroskaHeaderInfo(
            segmentDataStart = segDataStart,
            timecodeScaleNs = timecodeScale,
            durationUs = durationUs,
            cuesFileOffsets = cuesOffsets.distinct(),
            chainedSeekHeadOffsets = seekHeadOffsets.distinct(),
        )
    }

    /** Parses a standalone SeekHead element located anywhere in the file (e.g. EOF). */
    fun parseSeekHeadElement(data: ByteArray, length: Int, segmentDataStart: Long): Pair<List<Long>, List<Long>> {
        val end = length.coerceAtMost(data.size)
        val id = readVint(data, 0, end, maskMarker = false) ?: return emptyList<Long>() to emptyList()
        if (id.value != ID_SEEK_HEAD) return emptyList<Long>() to emptyList()
        val sz = readVint(data, id.length, end, maskMarker = true) ?: return emptyList<Long>() to emptyList()
        val bodyStart = id.length + sz.length
        if (sz.isUnknown || bodyStart >= end) return emptyList<Long>() to emptyList()
        val bodyEnd = (bodyStart.toLong() + sz.value).coerceAtMost(end.toLong()).toInt()
        return parseSeekHeadBody(data, bodyStart, bodyEnd, segmentDataStart)
    }

    private fun parseSeekHeadBody(
        data: ByteArray,
        start: Int,
        end: Int,
        segmentDataStart: Long,
    ): Pair<List<Long>, List<Long>> {
        val cues = mutableListOf<Long>()
        val seekHeads = mutableListOf<Long>()
        var pos = start
        var guard = 0
        while (pos < end && guard++ < 128) {
            val id = readVint(data, pos, end, false) ?: break
            val sz = readVint(data, pos + id.length, end, true) ?: break
            val bodyStart = pos + id.length + sz.length
            if (sz.isUnknown || bodyStart + sz.value > end) break
            val bodyEnd = bodyStart + sz.value.toInt()
            if (id.value == ID_SEEK) {
                var inner = bodyStart
                var ig = 0
                var targetId = -1L
                var relPos = -1L
                while (inner < bodyEnd && ig++ < 16) {
                    val iid = readVint(data, inner, bodyEnd, false) ?: break
                    val isz = readVint(data, inner + iid.length, bodyEnd, true) ?: break
                    val ibody = inner + iid.length + isz.length
                    if (isz.isUnknown || ibody + isz.value > bodyEnd) break
                    when (iid.value) {
                        ID_SEEK_ID -> targetId = readUInt(data, ibody, isz.value.toInt())
                        ID_SEEK_POS -> relPos = readUInt(data, ibody, isz.value.toInt())
                    }
                    inner = ibody + isz.value.toInt()
                }
                if (relPos >= 0L) {
                    val absOffset = segmentDataStart + relPos
                    when (targetId) {
                        ID_CUES -> cues += absOffset
                        ID_SEEK_HEAD -> seekHeads += absOffset
                    }
                }
            }
            pos = bodyEnd
        }
        return cues to seekHeads
    }

    /** Parses the body bytes of a Matroska Cues element into sorted, deduplicated seek points. */
    fun parseCuesBody(
        body: ByteArray,
        segmentDataStart: Long,
        timecodeScaleNs: Long,
        maxFileOffset: Long,
    ): MatroskaCuePoints? {
        val points = ArrayList<Pair<Long, Long>>(256)
        val end = body.size
        var pos = 0
        var guard = 0
        while (pos < end && guard++ < 50_000) {
            val id = readVint(body, pos, end, false) ?: break
            val sz = readVint(body, pos + id.length, end, true) ?: break
            val cpStart = pos + id.length + sz.length
            if (sz.isUnknown || cpStart + sz.value > end) break
            val cpEnd = cpStart + sz.value.toInt()
            if (id.value == ID_CUE_POINT) {
                var inner = cpStart
                var cueTime: Long? = null
                var clusterPos: Long? = null
                var ig = 0
                while (inner < cpEnd && ig++ < 32) {
                    val iid = readVint(body, inner, cpEnd, false) ?: break
                    val isz = readVint(body, inner + iid.length, cpEnd, true) ?: break
                    val ibody = inner + iid.length + isz.length
                    if (isz.isUnknown || ibody + isz.value > cpEnd) break
                    val iend = ibody + isz.value.toInt()
                    when (iid.value) {
                        ID_CUE_TIME -> {
                            val v = readUInt(body, ibody, isz.value.toInt())
                            if (v >= 0L) cueTime = v
                        }
                        ID_CUE_TRACK_POSITIONS -> {
                            if (clusterPos == null) {
                                var tp = ibody
                                var tg = 0
                                while (tp < iend && tg++ < 16) {
                                    val tid = readVint(body, tp, iend, false) ?: break
                                    val tsz = readVint(body, tp + tid.length, iend, true) ?: break
                                    val tbody = tp + tid.length + tsz.length
                                    if (tsz.isUnknown || tbody + tsz.value > iend) break
                                    if (tid.value == ID_CUE_CLUSTER_POSITION) {
                                        val v = readUInt(body, tbody, tsz.value.toInt())
                                        if (v >= 0L) clusterPos = v
                                    }
                                    tp = tbody + tsz.value.toInt()
                                }
                            }
                        }
                    }
                    inner = iend
                }
                if (cueTime != null && clusterPos != null) {
                    val absOffset = segmentDataStart + clusterPos
                    if (absOffset in 0L until maxFileOffset) {
                        val timeUs = (cueTime * timecodeScaleNs) / 1000L
                        points += timeUs to absOffset
                    }
                }
            }
            pos = cpEnd
        }
        if (points.isEmpty()) return null
        points.sortBy { it.first }
        val dedupTimes = ArrayList<Long>(points.size)
        val dedupPos = ArrayList<Long>(points.size)
        var lastTime = Long.MIN_VALUE
        for ((t, p) in points) {
            if (t > lastTime) {
                dedupTimes += t
                dedupPos += p
                lastTime = t
            }
        }
        return MatroskaCuePoints(dedupTimes.toLongArray(), dedupPos.toLongArray())
    }
}

/** SeekMap backed directly by parsed Matroska CuePoint `(timeUs, clusterFileOffset)` pairs. */
@UnstableApi
class MatroskaCueSeekMap(
    private val timesUs: LongArray,
    private val positions: LongArray,
    private val durationUs: Long,
) : SeekMap {
    override fun isSeekable(): Boolean = timesUs.isNotEmpty()
    override fun getDurationUs(): Long = durationUs

    override fun getSeekPoints(timeUs: Long): SeekMap.SeekPoints {
        if (timesUs.isEmpty()) return SeekMap.SeekPoints(SeekPoint.START)
        val clamped = timeUs.coerceAtLeast(0L)
        var lo = 0
        var hi = timesUs.lastIndex
        var idx = 0
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (timesUs[mid] <= clamped) {
                idx = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        val first = SeekPoint(timesUs[idx], positions[idx])
        return if (first.timeUs == clamped || idx == timesUs.lastIndex) {
            SeekMap.SeekPoints(first)
        } else {
            SeekMap.SeekPoints(first, SeekPoint(timesUs[idx + 1], positions[idx + 1]))
        }
    }
}

/**
 * Wraps Media3's MatroskaExtractor to transparently resolve chained `SeekHead -> SeekHead -> Cues`
 * MKV files (zero file copy, zero temp files, works on content://, file://, SAF, USB/OTG & Vault).
 */
@UnstableApi
class ChainedSeekMatroskaExtractor(
    private val delegate: MatroskaExtractor,
) : Extractor {
    private enum class Phase {
        IDLE,
        SAVE_RESUME,
        READ_START,
        READ_SEEK_HEAD,
        READ_CUES,
        DONE,
    }

    private var realOutput: ExtractorOutput? = null
    private var phase: Phase = Phase.IDLE
    private var originalUnseekableMap: SeekMap? = null
    private var resumePos: Long = 0L
    private var fileLength: Long = C.LENGTH_UNSET.toLong()
    private var headerInfo: MatroskaHeaderInfo? = null
    private val visitedSeekHeads = mutableSetOf<Long>()
    private val pendingSeekHeads = ArrayDeque<Long>()
    private var pendingCuesOffset: Long? = null
    private var seekHeadHops = 0

    override fun sniff(input: ExtractorInput): Boolean = delegate.sniff(input)

    override fun init(output: ExtractorOutput) {
        realOutput = output
        delegate.init(object : ExtractorOutput {
            override fun track(id: Int, type: Int): TrackOutput = output.track(id, type)
            override fun endTracks() = output.endTracks()
            override fun seekMap(seekMap: SeekMap) {
                if (seekMap.isSeekable || phase == Phase.DONE) {
                    PlaybackDiagnostics.seekWorkaroundStatus = if (seekMap.isSeekable) "not needed" else PlaybackDiagnostics.seekWorkaroundStatus
                    output.seekMap(seekMap)
                } else {
                    originalUnseekableMap = seekMap
                    phase = Phase.SAVE_RESUME
                }
            }
        })
    }

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
        when (phase) {
            Phase.IDLE, Phase.DONE -> {
                val res = delegate.read(input, seekPosition)
                if (phase == Phase.SAVE_RESUME && res == Extractor.RESULT_CONTINUE) {
                    val len = input.length
                    if (len <= 0L) {
                        phase = Phase.DONE
                        originalUnseekableMap?.let { realOutput?.seekMap(it) }
                        return res
                    }
                    fileLength = len
                    resumePos = input.position
                    phase = Phase.READ_START
                    seekPosition.position = 0L
                    return Extractor.RESULT_SEEK
                }
                return res
            }
            Phase.SAVE_RESUME -> {
                val len = input.length
                if (len <= 0L) {
                    phase = Phase.DONE
                    originalUnseekableMap?.let { realOutput?.seekMap(it) }
                    return delegate.read(input, seekPosition)
                }
                fileLength = len
                resumePos = input.position
                phase = Phase.READ_START
                seekPosition.position = 0L
                return Extractor.RESULT_SEEK
            }
            Phase.READ_START -> {
                val toRead = minOf(START_READ_CAP.toLong(), fileLength).toInt()
                val buf = readUpTo(input, toRead)
                val info = MatroskaCueIndexParser.parseStartHeader(buf, buf.size)
                if (info == null) {
                    return finishFallback("attempted (header unreadable)", seekPosition)
                }
                headerInfo = info
                pendingSeekHeads.clear()
                visitedSeekHeads.clear()
                pendingSeekHeads.addAll(info.chainedSeekHeadOffsets.filter { it in 0L until fileLength })
                info.cuesFileOffsets.firstOrNull { it in 0L until fileLength }?.let { cuesOff ->
                    pendingCuesOffset = cuesOff
                    phase = Phase.READ_CUES
                    seekPosition.position = cuesOff
                    return Extractor.RESULT_SEEK
                }
                return nextSeekHeadOrFallback(seekPosition)
            }
            Phase.READ_SEEK_HEAD -> {
                val info = headerInfo ?: return finishFallback("attempted (missing header)", seekPosition)
                val remaining = (fileLength - input.position).coerceAtLeast(0L)
                val toRead = minOf(SEEK_HEAD_READ_CAP.toLong(), remaining).toInt()
                val buf = readUpTo(input, toRead)
                val (cuesList, chains) = MatroskaCueIndexParser.parseSeekHeadElement(buf, buf.size, info.segmentDataStart)
                chains.filter { it in 0L until fileLength && it !in visitedSeekHeads }.forEach { pendingSeekHeads.addLast(it) }
                cuesList.firstOrNull { it in 0L until fileLength }?.let { cuesOff ->
                    pendingCuesOffset = cuesOff
                    phase = Phase.READ_CUES
                    seekPosition.position = cuesOff
                    return Extractor.RESULT_SEEK
                }
                return nextSeekHeadOrFallback(seekPosition)
            }
            Phase.READ_CUES -> {
                val info = headerInfo ?: return finishFallback("attempted (missing header)", seekPosition)
                val cuesOff = pendingCuesOffset ?: return finishFallback("attempted (no Cues offset)", seekPosition)
                val remaining = (fileLength - input.position).coerceAtLeast(0L)
                val hdrBuf = readUpTo(input, minOf(12L, remaining).toInt())
                val id = MatroskaCueIndexParser.readVint(hdrBuf, 0, hdrBuf.size, maskMarker = false)
                val sz = id?.let { MatroskaCueIndexParser.readVint(hdrBuf, it.length, hdrBuf.size, maskMarker = true) }
                if (id == null || id.value != MatroskaCueIndexParser.ID_CUES || sz == null || sz.isUnknown || sz.value <= 0L || sz.value > MAX_CUES_BYTES) {
                    return finishFallback("attempted (invalid/oversized Cues@$cuesOff)", seekPosition)
                }
                val alreadyRead = (hdrBuf.size - (id.length + sz.length)).coerceAtLeast(0)
                val bodySize = sz.value.toInt()
                val body = ByteArray(bodySize)
                val copyInitial = minOf(alreadyRead, bodySize)
                if (copyInitial > 0) {
                    System.arraycopy(hdrBuf, id.length + sz.length, body, 0, copyInitial)
                }
                if (copyInitial < bodySize) {
                    input.readFully(body, copyInitial, bodySize - copyInitial)
                }
                val cues = MatroskaCueIndexParser.parseCuesBody(body, info.segmentDataStart, info.timecodeScaleNs, fileLength)
                    ?: return finishFallback("attempted (0 CuePoints in Cues@$cuesOff)", seekPosition)
                val origDur = originalUnseekableMap?.durationUs ?: C.TIME_UNSET
                val finalDurationUs = when {
                    info.durationUs != C.TIME_UNSET -> info.durationUs
                    origDur != C.TIME_UNSET -> origDur
                    else -> cues.timesUs.last()
                }
                val seekMap = MatroskaCueSeekMap(cues.timesUs, cues.positions, finalDurationUs)
                PlaybackDiagnostics.seekWorkaroundStatus = "active (chained SeekHead -> Cues, ${cues.timesUs.size} points)"
                PlaybackDiagnostics.record("mkv workaround: resolved ${cues.timesUs.size} cue points from Cues@$cuesOff")
                phase = Phase.DONE
                realOutput?.seekMap(seekMap)
                seekPosition.position = resumePos
                return Extractor.RESULT_SEEK
            }
        }
    }

    private fun nextSeekHeadOrFallback(seekPosition: PositionHolder): Int {
        while (pendingSeekHeads.isNotEmpty() && seekHeadHops < MAX_SEEK_HEAD_HOPS) {
            val next = pendingSeekHeads.removeFirst()
            if (visitedSeekHeads.add(next)) {
                seekHeadHops++
                phase = Phase.READ_SEEK_HEAD
                seekPosition.position = next
                return Extractor.RESULT_SEEK
            }
        }
        return finishFallback("attempted (no Cues found in SeekHead chain)", seekPosition)
    }

    private fun finishFallback(status: String, seekPosition: PositionHolder): Int {
        PlaybackDiagnostics.seekWorkaroundStatus = status
        PlaybackDiagnostics.record("mkv workaround: $status")
        phase = Phase.DONE
        originalUnseekableMap?.let { realOutput?.seekMap(it) }
        seekPosition.position = resumePos
        return Extractor.RESULT_SEEK
    }

    private fun readUpTo(input: ExtractorInput, maxBytes: Int): ByteArray {
        val buf = ByteArray(maxBytes.coerceAtLeast(0))
        var offset = 0
        while (offset < buf.size) {
            val n = input.read(buf, offset, buf.size - offset)
            if (n == C.RESULT_END_OF_INPUT || n <= 0) break
            offset += n
        }
        return if (offset == buf.size) buf else buf.copyOf(offset)
    }

    override fun seek(position: Long, timeUs: Long) {
        if (phase != Phase.IDLE && phase != Phase.DONE) {
            phase = Phase.DONE
            originalUnseekableMap?.let { realOutput?.seekMap(it) }
        }
        delegate.seek(position, timeUs)
    }

    override fun release() {
        delegate.release()
    }

    override fun getUnderlyingImplementation(): Extractor = delegate

    companion object {
        private const val START_READ_CAP = 256 * 1024
        private const val SEEK_HEAD_READ_CAP = 64 * 1024
        private const val MAX_CUES_BYTES = 4 * 1024 * 1024L
        private const val MAX_SEEK_HEAD_HOPS = 4
    }
}
