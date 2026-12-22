package com.hdplayer.core.common.future

/**
 * Planned future-module extension points preserved from the XPlayer 2.8.2 audit.
 * Excluded from runtime behavior in v1; implemented separately in Phase 6 after privacy review.
 */
interface MediaSourceProvider {
    val scheme: String
    fun supports(uriString: String): Boolean
}

interface CastBridge {
    val isAvailable: Boolean
    fun startDiscovery()
    fun stopDiscovery()
}

interface UsbVolumeProvider {
    val isSupported: Boolean
    fun listMountedVolumes(): List<String>
}
