# FrameGen Mobile

Android Studio project scaffold for the Poco X6 Pro device profile.

## Current status
This first build is a device-profile dashboard and target-FPS calculator. It does **not** generate, interpolate, or inject frames. The 90 -> 120 FPS figures are requested targets, not measured output.

## Why the real engine is a separate milestone
A regular, non-root Android application cannot globally intercept arbitrary games' rendered frames and insert interpolated frames into the system display pipeline. A real implementation needs a supported integration with a game's renderer, an OEM/system-level API, or a compatible external rendering pipeline. Merely changing an FPS counter or display refresh rate would not create new frames.

## Build
Open the `FrameGenMobile` directory in Android Studio, use JDK 17, and build the `app` debug variant. The GitHub Actions workflow also builds the debug APK and uploads it as an artifact.

## Device target
- Poco X6 Pro
- MediaTek Dimensity 8300 Ultra
- Mali-G615 MC6
- Android 16
- Non-root target
