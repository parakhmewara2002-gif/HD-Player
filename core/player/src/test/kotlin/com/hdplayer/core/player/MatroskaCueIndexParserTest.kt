package com.hdplayer.core.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class MatroskaCueIndexParserTest {
    private fun vint4(size: Long): ByteArray = byteArrayOf(
        (0x10 or ((size shr 24) and 0x0F).toInt()).toByte(),
        ((size shr 16) and 0xFF).toByte(),
        ((size shr 8) and 0xFF).toByte(),
        (size and 0xFF).toByte(),
    )

    private fun elem(id: ByteArray, body: ByteArray): ByteArray =
        ByteArrayOutputStream().apply { write(id); write(vint4(body.size.toLong())); write(body) }.toByteArray()

    private fun uint4(v: Long): ByteArray = byteArrayOf(
        ((v shr 24) and 0xFF).toByte(),
        ((v shr 16) and 0xFF).toByte(),
        ((v shr 8) and 0xFF).toByte(),
        (v and 0xFF).toByte(),
    )

    private fun seekEntry(targetId: ByteArray, relPos: Long): ByteArray = elem(
        byteArrayOf(0x4D, 0xBB.toByte()),
        elem(byteArrayOf(0x53, 0xAB.toByte()), targetId) +
            elem(byteArrayOf(0x53, 0xAC.toByte()), uint4(relPos)),
    )

    @Test
    fun resolvesChainedSeekHeadAtEofAndBuildsAccurateSeekMap() {
        // Mirrors real user diagnostic: SeekHead@0 -> SeekHead@EOF -> Cues@afterClusters!
        val ebml = elem(
            byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte()),
            elem(byteArrayOf(0x42, 0x82.toByte()), "matroska".toByteArray(Charsets.US_ASCII)),
        )
        val info = elem(
            byteArrayOf(0x15, 0x49, 0xA9.toByte(), 0x66),
            elem(byteArrayOf(0x2A, 0xD7.toByte(), 0xB1.toByte()), uint4(1_000_000L)), // 1 ms ticks
        )
        val cluster0 = elem(byteArrayOf(0x1F, 0x43, 0xB6.toByte(), 0x75), ByteArray(64))
        val cluster1 = elem(byteArrayOf(0x1F, 0x43, 0xB6.toByte(), 0x75), ByteArray(64))

        val placeholderSeekHead = elem(
            byteArrayOf(0x11, 0x4D, 0x9B.toByte(), 0x74),
            seekEntry(byteArrayOf(0x11, 0x4D, 0x9B.toByte(), 0x74), 0L),
        )
        val cuePoint0 = elem(
            byteArrayOf(0xBB.toByte()),
            elem(byteArrayOf(0xB3.toByte()), uint4(0L)) +
                elem(byteArrayOf(0xB7.toByte()), elem(byteArrayOf(0xF1.toByte()), uint4((placeholderSeekHead.size + info.size).toLong()))),
        )
        val cuePoint1 = elem(
            byteArrayOf(0xBB.toByte()),
            elem(byteArrayOf(0xB3.toByte()), uint4(10_000L)) + // 10 seconds
                elem(byteArrayOf(0xB7.toByte()), elem(byteArrayOf(0xF1.toByte()), uint4((placeholderSeekHead.size + info.size + cluster0.size).toLong()))),
        )
        val cuesBody = cuePoint0 + cuePoint1
        val cuesElem = elem(byteArrayOf(0x1C, 0x53, 0xBB.toByte(), 0x6B), cuesBody)

        val cuesRelPos = (placeholderSeekHead.size + info.size + cluster0.size + cluster1.size).toLong()
        val eofSeekHead = elem(
            byteArrayOf(0x11, 0x4D, 0x9B.toByte(), 0x74),
            seekEntry(byteArrayOf(0x1C, 0x53, 0xBB.toByte(), 0x6B), cuesRelPos),
        )
        val eofSeekHeadRelPos = cuesRelPos + cuesElem.size
        val startSeekHead = elem(
            byteArrayOf(0x11, 0x4D, 0x9B.toByte(), 0x74),
            seekEntry(byteArrayOf(0x11, 0x4D, 0x9B.toByte(), 0x74), eofSeekHeadRelPos),
        )

        val segBody = startSeekHead + info + cluster0 + cluster1 + cuesElem + eofSeekHead
        val seg = elem(byteArrayOf(0x18, 0x53, 0x80.toByte(), 0x67), segBody)
        val fullFile = ebml + seg

        // Step 1: Parse start header -> discovers chained SeekHead offset, NOT Cues directly.
        val hdr = MatroskaCueIndexParser.parseStartHeader(fullFile)
        assertNotNull(hdr)
        assertTrue(hdr!!.cuesFileOffsets.isEmpty())
        assertEquals(1, hdr.chainedSeekHeadOffsets.size)
        val eofAbsOffset = hdr.chainedSeekHeadOffsets.first().toInt()
        assertEquals(hdr.segmentDataStart + eofSeekHeadRelPos, eofAbsOffset.toLong())

        // Step 2: Follow chained SeekHead at EOF -> discovers Cues offset.
        val eofSlice = fullFile.copyOfRange(eofAbsOffset, fullFile.size)
        val (cuesOffsets, _) = MatroskaCueIndexParser.parseSeekHeadElement(eofSlice, eofSlice.size, hdr.segmentDataStart)
        assertEquals(1, cuesOffsets.size)
        assertEquals(hdr.segmentDataStart + cuesRelPos, cuesOffsets.first())

        // Step 3: Parse Cues body -> builds exact SeekMap!
        val cuePoints = MatroskaCueIndexParser.parseCuesBody(cuesBody, hdr.segmentDataStart, hdr.timecodeScaleNs, fullFile.size.toLong())
        assertNotNull(cuePoints)
        assertEquals(2, cuePoints!!.timesUs.size)
        assertEquals(0L, cuePoints.timesUs[0])
        assertEquals(10_000_000L, cuePoints.timesUs[1])

        val map = MatroskaCueSeekMap(cuePoints.timesUs, cuePoints.positions, 20_000_000L)
        assertTrue(map.isSeekable)
        val spAt12s = map.getSeekPoints(12_000_000L)
        assertEquals(10_000_000L, spAt12s.first.timeUs)
        assertEquals(hdr.segmentDataStart + placeholderSeekHead.size + info.size + cluster0.size, spAt12s.first.position)
    }
}
