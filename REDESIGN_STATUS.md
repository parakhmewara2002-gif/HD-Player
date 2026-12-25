# iOS-style redesign: status

Status words: Implemented = code written; Tested = a test ran and passed. Nothing is Verified yet, because no APK has been built.

| Item | Status | Notes |
|---|---|---|
| Old themes, theme packs, accents, dynamic colour removed | Implemented | Old stored `theme_mode` values map to Light/Dark/System |
| Unified iOS palette, Light/Dark/System | Implemented | |
| Segmented control, iOS switch | Implemented | |
| Adaptive quality logic (hysteresis, ceilings) | Tested | 6 JVM tests in `AdaptiveQualityTest` |
| Frame, thermal and memory monitoring | Implemented | Needs a device |
| Auto/High/Balanced/Low setting | Implemented | |
| Glass bottom bar and sheets | Implemented | Translucency only, no live backdrop blur |
| No looping decorative animation in Low | Implemented | Shimmer, equalizer bars, vinyl |
| Screen transitions and gestures | Pending | Existing ones kept unchanged |
| Player controls layout redesign | Pending | Gets the new accent and switches only |
| Home, library, folder, search, history, state screens | Pending | Restyled through the theme; layouts unchanged |
| Shared element transitions, custom icon set | Pending | |
| Gradle build, existing tests, APK, device testing | Blocked | No Android SDK or Google Maven in the authoring environment |

## Build
Run the existing **Debug Build** GitHub Actions workflow (`.github/workflows/debug-build.yml`), or locally:
`gradle :core:ui:testDebugUnitTest :app:assembleDirectSmooth`
