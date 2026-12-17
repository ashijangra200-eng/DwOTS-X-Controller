# Security X / FrameGen Mobile

An independent HyperOS Security-inspired gaming companion for Poco X6 Pro.

## Current implementation
- Security-style gaming dashboard.
- BGMI and PUBG Global launch shortcuts.
- Battery percentage and battery temperature monitoring.
- Android thermal status, CPU core count, and display refresh-rate readout.
- Shortcuts to Android display, power, and app-permission settings.
- Usage Access prompt for optional game detection.

## Important limitations
This app does not replace Xiaomi's signed `com.miui.securitycenter` package. Android requires a compatible signing certificate for an app update to replace an existing package. Keep the original Xiaomi Security app installed.

The app does not currently change GPU clocks, override BGMI's FPS cap, read reliable in-game FPS, or generate/inject interpolated frames. A 120 Hz display is not proof that a game is rendering at 120 FPS.

Xiaomi documents Game Turbo GPU profiles and Smart frame rate on supported devices. Whether those controls are exposed on a particular Poco X6 Pro firmware build must be verified on-device. This companion does not claim to enable hidden Xiaomi-only features.

## Build
Open this directory in Android Studio with JDK 17 and build the app debug variant. GitHub Actions is configured to build and upload the debug APK on changes under `FrameGenMobile/`.

## Device target
- Poco X6 Pro
- MediaTek Dimensity 8300 Ultra
- Mali-G615 MC6
- HyperOS 3 / Android 16
- Non-root
