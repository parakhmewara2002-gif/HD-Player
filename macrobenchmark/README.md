# HD Player Macrobenchmark & Baseline Profile Template

This directory holds the starter `BaselineProfileRule` generator for **startup**, **tab navigation (`HorizontalPager`)**, and **video library scrolling**.

## Runtime Status
- `androidx.profileinstaller:profileinstaller:1.4.1` is wired into `:app` so generated profiles install automatically on user devices.
- Capturing a fresh device Baseline Profile requires an attached Android device/emulator (`adb`) and Android Studio / Ubuntu CI. It is intentionally **not** wired into `settings.gradle.kts` on this headless Alpine ARM64 container (no `adb` / `platform-tools`), so offline builds remain green.

## How to Run on Android Studio / CI
1. Add `include(":macrobenchmark")` to `settings.gradle.kts` and configure a `com.android.test` module targeting `:app`.
2. Connect an Android 9+ device (or API 33/34/35 emulator).
3. Run:
   ```bash
   gradle :app:generateBaselineProfile
   ```
   (or run `StartupAndScrollBaselineProfileGenerator` via `connectedBenchmarkAndroidTest`).
4. Copy the generated `baseline-prof.txt` into `app/src/main/baseline-prof.txt`.
5. Build release (`isMinifyEnabled = true`, `isShrinkResources = true` are already enabled in `app/build.gradle.kts`).
