package com.hdplayer.core.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer

/**
 * Pure-Kotlin PCM circular ring-buffer delay line (unit-testable without Android runtime).
 * Zero overhead when delayBytes == 0; outputs leading silence for delayBytes then delayed PCM samples.
 */
class PcmDelayRingBuffer(private var delayBytes: Int = 0) {
    private var ring: ByteArray = if (delayBytes > 0) ByteArray(delayBytes) else ByteArray(0)
    private var cursor: Int = 0

    fun setDelayBytes(bytes: Int) {
        val clamped = bytes.coerceAtLeast(0)
        if (clamped == delayBytes) return
        delayBytes = clamped
        ring = if (clamped > 0) ByteArray(clamped) else ByteArray(0)
        cursor = 0
    }

    fun reset() {
        if (ring.isNotEmpty()) ring.fill(0)
        cursor = 0
    }

    fun process(input: ByteArray, length: Int, output: ByteArray) {
        if (delayBytes <= 0 || ring.isEmpty()) {
            System.arraycopy(input, 0, output, 0, length)
            return
        }
        for (i in 0 until length) {
            output[i] = ring[cursor]
            ring[cursor] = input[i]
            cursor++
            if (cursor >= ring.size) cursor = 0
        }
    }
}

/**
 * Media3 AudioProcessor providing positive audio delay (0..+2000 ms) for PCM 16-bit audio
 * so audio can be delayed cleanly to match late video frames.
 * Zero buffering overhead when delayMs == 0.
 */
@UnstableApi
class AudioDelayProcessor : BaseAudioProcessor() {
    @Volatile
    private var requestedDelayMs: Int = 0
    private val ringBuffer = PcmDelayRingBuffer(0)
    private var configuredDelayMs: Int = 0

    var delayMs: Int
        get() = requestedDelayMs
        set(value) {
            requestedDelayMs = value.coerceIn(0, MAX_DELAY_MS)
        }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        reconfigureDelayBuffer(inputAudioFormat)
        return inputAudioFormat
    }

    private fun reconfigureDelayBuffer(format: AudioProcessor.AudioFormat) {
        val targetMs = requestedDelayMs
        val frames = ((format.sampleRate.toLong() * targetMs.toLong()) / 1000L).toInt()
        val bytes = frames * format.bytesPerFrame
        ringBuffer.setDelayBytes(bytes)
        configuredDelayMs = targetMs
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (configuredDelayMs != requestedDelayMs && inputAudioFormat.sampleRate > 0) {
            reconfigureDelayBuffer(inputAudioFormat)
        }
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        logPeak(inputBuffer)
        val out = replaceOutputBuffer(remaining)
        if (configuredDelayMs <= 0) {
            out.put(inputBuffer)
        } else {
            val inBytes = ByteArray(remaining)
            inputBuffer.get(inBytes)
            val outBytes = ByteArray(remaining)
            ringBuffer.process(inBytes, remaining, outBytes)
            out.put(outBytes)
        }
        out.flip()
    }

    // Diagnostics: report the PCM peak level of the first few buffers (proves whether decoded audio is silent).
    private var peakLogs = 0
    private var buffersSeen = 0

    private fun logPeak(buf: ByteBuffer) {
        buffersSeen++
        if (peakLogs >= 6 || buffersSeen % 25 != 1) return
        val dup = buf.duplicate().order(java.nio.ByteOrder.LITTLE_ENDIAN)
        var peak = 0
        while (dup.remaining() >= 2) {
            val v = kotlin.math.abs(dup.short.toInt())
            if (v > peak) peak = v
        }
        peakLogs++
        PlaybackDiagnostics.record(
            "audio pcm peak=$peak/32767 bytes=${buf.remaining()} fmt=${inputAudioFormat.sampleRate}Hz/${inputAudioFormat.channelCount}ch"
        )
    }

    override fun onFlush() {
        ringBuffer.reset()
        if (inputAudioFormat.sampleRate > 0) reconfigureDelayBuffer(inputAudioFormat)
    }

    override fun onReset() {
        ringBuffer.setDelayBytes(0)
        configuredDelayMs = 0
    }

    companion object {
        const val MAX_DELAY_MS = 2000
    }
}
