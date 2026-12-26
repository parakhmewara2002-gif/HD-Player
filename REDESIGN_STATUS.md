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
| iOS touch dim, sliding tab pill, tab swipe depth, list entrance springs, player panels slide | Implemented | Needs build and device check |
| Player controls layout redesign | Pending | Floating glass deck and new play button done; button arrangement unchanged |
| Floating tab bar, large titles, iOS nav bars, grouped lists, settings tiles, glass player deck | Implemented | Needs build and device check |
| Music, vault, trash and tool rows as cards; elastic scroll; iOS alerts; rounded icons | Implemented | Needs build and device check |
| Live backdrop blur, shared element transitions, custom-drawn icon set | Pending | |
| Debug build and APK | Tested | First commit built via GitHub Actions run 18; later layout commit not built yet |
| Existing tests, device testing | Pending | |

## Build
Run the existing **Debug Build** GitHub Actions workflow (`.github/workflows/debug-build.yml`), or locally:
`gradle :core:ui:testDebugUnitTest :app:assembleDirectSmooth`

## Library fixes (2026-12-26)

Status for all three: **Implemented**, not yet built or device-tested.

- Folder menu: "Remove from list (keep files)" and "Delete permanently". Permanent delete needs Android 11+ for device folders; user-picked (SAF) folders need write access.
- Files deleted outside the app are dropped on MediaStore change and on app resume.
- Deleted files are hidden from history.

## Back animation (2026-12-26)

**Implemented**, not yet device-tested. Predictive back disabled so gesture and button back both play the full 340 ms pop slide.
