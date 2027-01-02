package com.hdplayer.app.ai

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.hdplayer.core.ai.AiException
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private const val RATE = 16_000
private const val SILENCE_PEAK = 200

/** Decodes the first audio track into short 16 kHz mono WAV clips, one at a time, to keep memory low. */
object AudioClips {
    suspend fun forEach(
        context: Context,
        uri: Uri,
        clipMs: Long,
        onClip: suspend (startMs: Long, wav: ByteArray, lengthMs: Long, totalMs: Long) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: throw AiException("No audio track found.")
            val format = extractor.getTrackFormat(track)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val totalMs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) / 1000 else 0L
            extractor.selectTrack(track)
            val decoder = runCatching {
                MediaCodec.createDecoderByType(mime).apply { configure(format, null, null, 0); start() }
            }.getOrElse { throw AiException("This phone cannot decode this audio format ($mime).") }
            codec = decoder

            var inRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var isFloat = false
            val clipBytes = (clipMs * RATE / 1000 * 2).toInt()
            val pcm = ByteArrayOutputStream(clipBytes)
            var peak = 0
            var startMs = -1L
            var step = 0
            var sum = 0f
            var count = 0

            suspend fun flush() {
                if (pcm.size() == 0) return
                val lengthMs = pcm.size() / 2 * 1000L / RATE
                if (peak >= SILENCE_PEAK) onClip(startMs, wav(pcm.toByteArray()), lengthMs, totalMs)
                startMs += lengthMs
                pcm.reset()
                peak = 0
            }

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            while (true) {
                currentCoroutineContext().ensureActive()
                if (!inputDone) {
                    val i = decoder.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val size = extractor.readSampleData(decoder.getInputBuffer(i)!!, 0)
                        if (size < 0) {
                            decoder.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            decoder.queueInputBuffer(i, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val o = decoder.dequeueOutputBuffer(info, 10_000)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val out = decoder.outputFormat
                    inRate = out.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    channels = out.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    isFloat = out.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                        out.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
                } else if (o >= 0) {
                    if (startMs < 0 && info.size > 0) startMs = info.presentationTimeUs.coerceAtLeast(0) / 1000
                    val buf: ByteBuffer = decoder.getOutputBuffer(o)!!
                    buf.position(info.offset)
                    buf.limit(info.offset + info.size)
                    buf.order(ByteOrder.nativeOrder())
                    val frameBytes = channels * if (isFloat) 4 else 2
                    while (buf.remaining() >= frameBytes) {
                        var mono = 0f
                        repeat(channels) { mono += if (isFloat) buf.float * 32767f else buf.short.toFloat() }
                        sum += mono / channels
                        count++
                        step += RATE
                        while (step >= inRate) {
                            step -= inRate
                            val v = (if (count > 0) sum / count else mono / channels).toInt().coerceIn(-32768, 32767)
                            if (count > 0) { sum = 0f; count = 0 }
                            peak = maxOf(peak, abs(v))
                            pcm.write(v and 0xFF)
                            pcm.write(v shr 8 and 0xFF)
                            if (pcm.size() >= clipBytes) flush()
                        }
                    }
                    decoder.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
            flush()
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            extractor.release()
        }
    }

    private fun wav(pcm: ByteArray): ByteArray {
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            .put("RIFF".toByteArray()).putInt(36 + pcm.size).put("WAVE".toByteArray())
            .put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
            .putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
            .put("data".toByteArray()).putInt(pcm.size)
        return header.array() + pcm
    }
}
