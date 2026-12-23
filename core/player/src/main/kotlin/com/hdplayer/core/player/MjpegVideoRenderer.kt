package com.hdplayer.core.player

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.view.Surface
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.decoder.DecoderInputBuffer
import androidx.media3.exoplayer.BaseRenderer
import androidx.media3.exoplayer.FormatHolder
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.RendererCapabilities

/**
 * Software renderer for Motion-JPEG video (old camera / camcorder AVI files).
 * Neither the phone's MediaCodec nor the bundled FFmpeg build decodes MJPEG, but every MJPEG frame
 * is a plain JPEG, so Android's BitmapFactory can decode it and we draw it straight to the surface.
 */
@OptIn(UnstableApi::class)
class MjpegVideoRenderer : BaseRenderer(C.TRACK_TYPE_VIDEO) {
    private val buffer = DecoderInputBuffer(DecoderInputBuffer.BUFFER_REPLACEMENT_MODE_NORMAL)
    private val formatHolder = FormatHolder()
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var surface: Surface? = null
    private var pending: Bitmap? = null
    private var pendingTimeUs: Long = C.TIME_UNSET
    private var current: Bitmap? = null
    private var inputEnded = false
    private var firstFrameDrawn = false
    private var decodeFailures = 0
    private var loggedFirstDraw = false

    override fun getName(): String = "MjpegVideoRenderer"

    override fun supportsFormat(format: Format): Int =
        if (format.sampleMimeType == MimeTypes.VIDEO_MJPEG) {
            RendererCapabilities.create(C.FORMAT_HANDLED)
        } else {
            RendererCapabilities.create(C.FORMAT_UNSUPPORTED_TYPE)
        }

    override fun handleMessage(messageType: Int, message: Any?) {
        if (messageType == Renderer.MSG_SET_VIDEO_OUTPUT) {
            surface = message as? Surface
            current?.let { draw(it) }
        } else {
            super.handleMessage(messageType, message)
        }
    }

    override fun onEnabled(joining: Boolean, mayRenderStartOfStream: Boolean) {
        firstFrameDrawn = false
    }

    override fun onPositionReset(positionUs: Long, joining: Boolean) {
        pending = null
        pendingTimeUs = C.TIME_UNSET
        inputEnded = false
        firstFrameDrawn = false
    }

    override fun onDisabled() {
        pending = null
        current = null
    }

    override fun render(positionUs: Long, elapsedRealtimeUs: Long) {
        if (isEnded()) return
        var guard = 0
        while (pending == null && !inputEnded && guard++ < 64) {
            buffer.clear()
            val result = readSource(formatHolder, buffer, 0)
            if (result == C.RESULT_BUFFER_READ) {
                if (buffer.isEndOfStream) {
                    inputEnded = true
                    break
                }
                val data = buffer.data ?: continue
                buffer.flip()
                val timeUs = buffer.timeUs
                // Drop frames that are already late (after a seek / slow device) once something is on screen.
                if (firstFrameDrawn && timeUs < positionUs - LATE_DROP_US) continue
                val bytes = ByteArray(data.remaining())
                data.get(bytes)
                val fixed = withHuffmanTables(bytes)
                val bmp = BitmapFactory.decodeByteArray(fixed, 0, fixed.size)
                if (bmp == null) {
                    decodeFailures++
                    if (decodeFailures <= 3) {
                        val head = bytes.take(12).joinToString("") { "%02x".format(it) }
                        PlaybackDiagnostics.record("MJPEG decode failed #$decodeFailures size=${bytes.size} head=$head")
                    }
                    continue
                }
                pending = bmp
                pendingTimeUs = timeUs
            } else if (result == C.RESULT_FORMAT_READ) {
                continue
            } else {
                break
            }
        }
        val frame = pending
        if (frame != null && (!firstFrameDrawn || pendingTimeUs <= positionUs + EARLY_US)) {
            draw(frame)
            if (!loggedFirstDraw) {
                loggedFirstDraw = true
                PlaybackDiagnostics.record("MJPEG first frame ${frame.width}x${frame.height} surface=${surface != null}")
            }
            val old = current
            current = frame
            pending = null
            firstFrameDrawn = true
            if (old != null && old !== frame && !old.isRecycled) old.recycle()
        }
    }

    override fun isReady(): Boolean = firstFrameDrawn || inputEnded || surface == null

    override fun isEnded(): Boolean = inputEnded && pending == null

    private fun draw(bmp: Bitmap) {
        val s = surface ?: return
        if (!s.isValid || bmp.isRecycled) return
        try {
            val canvas = s.lockCanvas(null)
            try {
                canvas.drawColor(Color.BLACK)
                val cw = canvas.width.toFloat()
                val ch = canvas.height.toFloat()
                val scale = minOf(cw / bmp.width, ch / bmp.height)
                val dw = (bmp.width * scale).toInt()
                val dh = (bmp.height * scale).toInt()
                val left = ((cw - dw) / 2f).toInt()
                val top = ((ch - dh) / 2f).toInt()
                canvas.drawBitmap(bmp, null, Rect(left, top, left + dw, top + dh), paint)
            } finally {
                s.unlockCanvasAndPost(canvas)
            }
        } catch (e: Exception) {
            if (drawFailures++ < 3) PlaybackDiagnostics.record("MJPEG draw failed: ${e.javaClass.simpleName} ${e.message}")
        }
    }

    private var drawFailures = 0

    /**
     * Many camera/camcorder AVI files omit the Huffman tables from every JPEG frame (allowed for MJPEG).
     * Standard decoders then fail. Insert the standard (Annex K) tables before the scan if none exist.
     */
    private fun withHuffmanTables(src: ByteArray): ByteArray {
        if (src.size < 4 || src[0] != 0xFF.toByte() || src[1] != 0xD8.toByte()) return src
        var i = 2
        var sosPos = -1
        while (i + 3 < src.size) {
            if (src[i] != 0xFF.toByte()) break
            val marker = src[i + 1].toInt() and 0xFF
            if (marker == 0xFF) { i++; continue }
            if (marker == 0x01 || marker in 0xD0..0xD9) { i += 2; continue }
            if (marker == 0xC4) return src // already has Huffman tables
            if (marker == 0xDA) { sosPos = i; break }
            val len = ((src[i + 2].toInt() and 0xFF) shl 8) or (src[i + 3].toInt() and 0xFF)
            i += 2 + len
        }
        if (sosPos < 0) return src
        val dht = STD_DHT
        val out = ByteArray(src.size + dht.size)
        System.arraycopy(src, 0, out, 0, sosPos)
        System.arraycopy(dht, 0, out, sosPos, dht.size)
        System.arraycopy(src, sosPos, out, sosPos + dht.size, src.size - sosPos)
        return out
    }

    private companion object {
        const val LATE_DROP_US = 120_000L
        const val EARLY_US = 12_000L

        // Standard JPEG (Annex K) DC/AC luminance + chrominance Huffman tables as DHT segments.
        private const val STD_DHT_HEX =
            "ffc4001f0000010501010101010100000000000000000102030405060708090a0bffc400b5100002010303020403050504040000017d01020300041105122131410613516107227114328191a1082342b1c11552d1f02433627282090a161718191a25262728292a3435363738393a434445464748494a535455565758595a636465666768696a737475767778797a838485868788898a92939495969798999aa2a3a4a5a6a7a8a9aab2b3b4b5b6b7b8b9bac2c3c4c5c6c7c8c9cad2d3d4d5d6d7d8d9dae1e2e3e4e5e6e7e8e9eaf1f2f3f4f5f6f7f8f9faffc4001f0100030101010101010101010000000000000102030405060708090a0bffc400b51100020102040403040705040400010277000102031104052131061241510761711322328108144291a1b1c109233352f0156272d10a162434e125f11718191a262728292a35363738393a434445464748494a535455565758595a636465666768696a737475767778797a82838485868788898a92939495969798999aa2a3a4a5a6a7a8a9aab2b3b4b5b6b7b8b9bac2c3c4c5c6c7c8c9cad2d3d4d5d6d7d8d9dae2e3e4e5e6e7e8e9eaf2f3f4f5f6f7f8f9fa"

        val STD_DHT: ByteArray by lazy {
            ByteArray(STD_DHT_HEX.length / 2) { STD_DHT_HEX.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        }
    }
}
