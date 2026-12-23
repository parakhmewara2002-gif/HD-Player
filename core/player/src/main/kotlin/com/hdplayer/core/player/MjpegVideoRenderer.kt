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
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: continue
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
        } catch (_: Exception) {
            // Surface may be gone/in transition; next frame will retry.
        }
    }

    private companion object {
        const val LATE_DROP_US = 120_000L
        const val EARLY_US = 12_000L
    }
}
