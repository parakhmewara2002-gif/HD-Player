package com.hdplayer.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.hdplayer.core.common.update.UpdateChecker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class HdPlayerApp : Application(), ImageLoaderFactory {
    @Inject lateinit var updateChecker: UpdateChecker

    override fun onCreate() {
        super.onCreate()
        // Launch-time cleanup of stale update downloads (avoids extra MY_PACKAGE_REPLACED receiver).
        updateChecker.cleanupStaleDownloads()
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.18)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("thumb_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(true)
            .allowHardware(true)
            .respectCacheHeaders(false)
            .crossfade(false)
            .build()
}
