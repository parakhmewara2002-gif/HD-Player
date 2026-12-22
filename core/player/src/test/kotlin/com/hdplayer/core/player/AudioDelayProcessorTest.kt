package com.hdplayer.core.player

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class AudioDelayProcessorTest {
    @Test
    fun passthroughWhenDelayIsZero() {
        val ring = PcmDelayRingBuffer(0)
        val input = byteArrayOf(1, 2, 3, 4, 5)
        val output = ByteArray(5)
        ring.process(input, 5, output)
        assertArrayEquals(input, output)
    }

    @Test
    fun delaysSamplesByExactByteOffsetAndResetsCleanly() {
        val ring = PcmDelayRingBuffer(4)
        val input = byteArrayOf(10, 20, 30, 40, 50, 60)
        val output = ByteArray(6)
        ring.process(input, 6, output)
        assertArrayEquals(byteArrayOf(0, 0, 0, 0, 10, 20), output)

        ring.reset()
        val out2 = ByteArray(4)
        ring.process(byteArrayOf(7, 8, 9, 10), 4, out2)
        assertArrayEquals(byteArrayOf(0, 0, 0, 0), out2)
    }
}
