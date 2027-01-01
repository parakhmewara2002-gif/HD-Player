package com.hdplayer.core.player

import java.util.Locale

data class QueueEntry(
    val uri: String,
    val title: String,
    val artist: String = "",
    val isVault: Boolean = false,
    val isAudio: Boolean = false,
)

/** In-memory active queue & pure-logic URL stream validator shared between Player, Music, and Widgets. */
object PlaybackQueue {
    @Volatile
    var items: List<QueueEntry> = emptyList()
        private set

    @Volatile
    var currentIndex: Int = 0
        private set

    fun setQueue(entries: List<QueueEntry>, startIndex: Int = 0) {
        items = entries
        currentIndex = if (entries.isEmpty()) 0 else startIndex.coerceIn(0, entries.lastIndex)
    }

    fun current(): QueueEntry? = items.getOrNull(currentIndex)
    fun hasNext(): Boolean = currentIndex + 1 < items.size
    fun hasPrevious(): Boolean = currentIndex > 0

    fun moveTo(index: Int): QueueEntry? {
        if (items.isEmpty()) return null
        currentIndex = index.coerceIn(0, items.lastIndex)
        return items[currentIndex]
    }

    fun enqueueNext(entry: QueueEntry) {
        if (items.isEmpty()) {
            items = listOf(entry)
            currentIndex = 0
            return
        }
        val mutable = items.toMutableList()
        val insertAt = (currentIndex + 1).coerceIn(0, mutable.size)
        mutable.add(insertAt, entry)
        items = mutable
    }

    fun enqueueEnd(entry: QueueEntry) {
        items = items + entry
    }

    /** Reorders the queue, keeping the playing entry current. */
    fun move(from: Int, to: Int) {
        if (from !in items.indices || to !in items.indices || from == to) return
        val mutable = items.toMutableList()
        mutable.add(to, mutable.removeAt(from))
        currentIndex = when {
            currentIndex == from -> to
            from < currentIndex && to >= currentIndex -> currentIndex - 1
            from > currentIndex && to <= currentIndex -> currentIndex + 1
            else -> currentIndex
        }
        items = mutable
    }

    /** Allowed user-entered stream URL validation (blocks file:// / javascript:// / empty / bad host). */
    fun validateStreamUrl(raw: String, allowCleartextHttp: Boolean = false): Result<String> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "Enter a stream URL." }
        require(trimmed.none { it.code < 32 || it == ' ' }) { "Malformed stream URL." }
        val scheme = trimmed.substringBefore("://", "").lowercase(Locale.ROOT)
        val allowed = if (allowCleartextHttp) {
            setOf("https", "http", "rtsp")
        } else {
            setOf("https", "rtsp")
        }
        require(scheme in allowed) {
            if (scheme == "http") {
                "Plain HTTP is blocked by network_security_config (cleartextTrafficPermitted=false). Use HTTPS or RTSP."
            } else if (scheme in setOf("rtmp", "rtmpe", "rtmps", "ftp", "smb", "mms")) {
                "Protocol '$scheme://' requires a dedicated native/protocol library not bundled in this build. Supported: HTTPS (MP4/MKV/HLS/DASH) and RTSP."
            } else {
                "Unsupported URL scheme '$scheme'. Use HTTPS (incl. HLS .m3u8 / DASH .mpd) or RTSP."
            }
        }
        val parsed = runCatching { java.net.URI(trimmed) }.getOrNull()
            ?: error("Malformed stream URL.")
        require(!parsed.host.isNullOrBlank()) { "Stream URL is missing a valid host." }
        require(parsed.rawUserInfo.isNullOrEmpty()) { "Embedded URL credentials are not allowed." }
        trimmed
    }
}
