package com.hdplayer.core.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class ContainerSeekInspectorTest {
    private fun ebmlElem(id: ByteArray, body: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(id)
        out.write(encodeVintSize(body.size.toLong()))
        out.write(body)
        return out.toByteArray()
    }

    private fun encodeVintSize(size: Long): ByteArray {
        // 4-byte EBML VINT size with marker bit 0x10
        return byteArrayOf(
            (0x10 or ((size shr 24) and 0x0F).toInt()).toByte(),
            ((size shr 16) and 0xFF).toByte(),
            ((size shr 8) and 0xFF).toByte(),
            (size and 0xFF).toByte(),
        )
    }

    private fun uintBytes(value: Long): ByteArray = byteArrayOf(
        ((value shr 24) and 0xFF).toByte(),
        ((value shr 16) and 0xFF).toByte(),
        ((value shr 8) and 0xFF).toByte(),
        (value and 0xFF).toByte(),
    )

    private fun buildMkv(includeStartSeekHeadForCues: Boolean, includeCues: Boolean, includeLateSeekHead: Boolean = false): ByteArray {
        val ebmlHeader = ebmlElem(
            byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte()),
            ebmlElem(byteArrayOf(0x42, 0x82.toByte()), "matroska".toByteArray(Charsets.US_ASCII)),
        )
        val info = ebmlElem(byteArrayOf(0x15, 0x49, 0xA9.toByte(), 0x66), ByteArray(16))
        val tracks = ebmlElem(byteArrayOf(0x16, 0x54, 0xAE.toByte(), 0x6B), ByteArray(16))
        val cluster1 = ebmlElem(byteArrayOf(0x1F, 0x43, 0xB6.toByte(), 0x75), ByteArray(32))
        val cluster2 = ebmlElem(byteArrayOf(0x1F, 0x43, 0xB6.toByte(), 0x75), ByteArray(32))
        val cues = if (includeCues) ebmlElem(byteArrayOf(0x1C, 0x53, 0xBB.toByte(), 0x6B), ByteArray(12)) else ByteArray(0)

        fun seekHeadForOffset(cuesOffset: Long): ByteArray {
            val seekEntry = ebmlElem(
                byteArrayOf(0x4D, 0xBB.toByte()),
                ebmlElem(byteArrayOf(0x53, 0xAB.toByte()), byteArrayOf(0x1C, 0x53, 0xBB.toByte(), 0x6B)) +
                    ebmlElem(byteArrayOf(0x53, 0xAC.toByte()), uintBytes(cuesOffset)),
            )
            return ebmlElem(byteArrayOf(0x11, 0x4D, 0x9B.toByte(), 0x74), seekEntry)
        }

        val segBody = ByteArrayOutputStream()
        if (includeStartSeekHeadForCues && includeCues) {
            val placeholder = seekHeadForOffset(0L)
            val cuesRel = (placeholder.size + info.size + tracks.size + cluster1.size + cluster2.size).toLong()
            segBody.write(seekHeadForOffset(cuesRel))
        }
        segBody.write(info)
        segBody.write(tracks)
        segBody.write(cluster1)
        segBody.write(cluster2)
        if (includeLateSeekHead && includeCues) {
            val cuesRel = (info.size + tracks.size + cluster1.size + cluster2.size).toLong() + seekHeadForOffset(0L).size
            segBody.write(seekHeadForOffset(cuesRel))
        }
        segBody.write(cues)

        val seg = ebmlElem(byteArrayOf(0x18, 0x53, 0x80.toByte(), 0x67), segBody.toByteArray())
        return ebmlHeader + seg
    }

    private fun mp4Box(type: String, payloadSize: Int): ByteArray {
        val total = 8 + payloadSize
        val out = ByteArray(total)
        out[0] = ((total shr 24) and 0xFF).toByte()
        out[1] = ((total shr 16) and 0xFF).toByte()
        out[2] = ((total shr 8) and 0xFF).toByte()
        out[3] = (total and 0xFF).toByte()
        type.toByteArray(Charsets.US_ASCII).copyInto(out, 4)
        return out
    }

    @Test
    fun detectsHealthyMkvWithStartSeekHeadPointingToCues() {
        val bytes = buildMkv(includeStartSeekHeadForCues = true, includeCues = true)
        val report = ContainerSeekInspector.inspect(ByteArraySource(bytes))
        assertEquals("matroska", report.docType)
        assertEquals(2, report.clusterCount)
        assertNotNull(report.cuesPosition)
        assertFalse(report.needsMkvSeekFallback)
        assertTrue(report.startSeekHeadEntries.any { it.elementName == "Cues" })
        assertTrue(report.seekIndexVerdict.contains("START", ignoreCase = true))
    }

    @Test
    fun flagsMkvWithLateSeekHeadOrMissingCues() {
        val late = ContainerSeekInspector.inspect(
            ByteArraySource(buildMkv(includeStartSeekHeadForCues = false, includeCues = true, includeLateSeekHead = true))
        )
        assertTrue(late.needsMkvSeekFallback)
        assertTrue(late.lateSeekHeadEntries.any { it.elementName == "Cues" })

        val noCues = ContainerSeekInspector.inspect(
            ByteArraySource(buildMkv(includeStartSeekHeadForCues = false, includeCues = false))
        )
        assertTrue(noCues.needsMkvSeekFallback)
        assertTrue(noCues.seekIndexVerdict.contains("No Cues", ignoreCase = true))
    }

    @Test
    fun inspectsMp4FaststartAndLateMoovAndMissingMoov() {
        val fast = mp4Box("ftyp", 16) + mp4Box("moov", 24) + mp4Box("mdat", 64)
        val rFast = ContainerSeekInspector.inspect(ByteArraySource(fast))
        assertFalse(rFast.needsMkvSeekFallback)
        assertTrue(rFast.seekIndexVerdict.contains("faststart", ignoreCase = true))

        val late = mp4Box("ftyp", 16) + mp4Box("mdat", 64) + mp4Box("moov", 24)
        val rLate = ContainerSeekInspector.inspect(ByteArraySource(late))
        assertFalse(rLate.needsMkvSeekFallback)
        assertTrue(rLate.seekIndexVerdict.contains("after mdat", ignoreCase = true))

        val broken = mp4Box("ftyp", 16) + mp4Box("mdat", 64)
        val rBroken = ContainerSeekInspector.inspect(ByteArraySource(broken))
        assertTrue(rBroken.needsMkvSeekFallback)
    }

    @Test
    fun formatsMillisAccurately() {
        assertEquals("0:01:50.578", PlaybackDiagnostics.fmtMs(110_578L))
        assertEquals("0:27:57.696", PlaybackDiagnostics.fmtMs(1_677_696L))
    }
}
