# HD Player - licensing notice

HD Player is free software released under the **GNU General Public License v3.0** (see `LICENSE`).

It includes or builds upon:

- **nextlib** media3 FFmpeg extension (GPL-3.0) - forked in `nextlib-media3ext/` - https://github.com/anilbeesetti/nextlib
- **FFmpeg** (LGPL-2.1+/3.0 configuration, `--enable-version3`, compiled from source by `ffmpeg/setup.sh`) - https://ffmpeg.org
- **libvpx** (BSD-3-Clause) and **Mbed TLS** (Apache-2.0), compiled by the same script
- **AndroidX Media3 / ExoPlayer** (Apache-2.0), Jetpack Compose, Coil, Hilt, Room and other AndroidX libraries (Apache-2.0)

The complete corresponding source code is available in this repository.
- **AndroidX Media3 AVI extractor** (Apache-2.0) - forked in `core/player/src/main/java/com/hdplayer/core/player/avi/` with extra audio/video format tags
- **Liquid Glass** visual concept (blurred backdrop, edge refraction, specular rim) inspired by zakisheriff/Liquid-Glass (MIT) - https://github.com/zakisheriff/Liquid-Glass ; implemented independently for Android in `core/ui/src/main/kotlin/com/hdplayer/core/ui/components/LiquidGlass.kt`
