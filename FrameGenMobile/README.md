# FrameGen Mobile

Android Studio project scaffold for the Poco X6 Pro device profile.

## Current status
The current APK is a device-profile dashboard and telemetry scaffold. It does **not** yet generate, interpolate, or inject frames. The 90 -> 120 FPS figures are requested targets, not measured output.

## Mali LSFG integration
The intended frame-generation route is an LSFG-Mali-style port using Android screen capture/overlay, the Android LSFG session layer, the Vulkan engine, and a compatible PanVK driver. See [MALI_LSFG_PORT.md](MALI_LSFG_PORT.md) for the verified source links, licensing constraints, implementation plan, and device-validation requirements.

The public lsfg-mali repository currently publishes technical documentation but not its app-shell/native source or build scripts. Its APK can be used as a compatibility reference, not copied into this app as source. FrameGen must not bundle Lossless.dll or extracted proprietary shaders; users must provide their own legitimate DLL if the integration requires it.

## Why the real engine is a separate milestone
A regular, non-root Android application cannot inject generated frames into BGMI's private renderer or replace its swapchain. An LSFG-style capture/overlay pipeline is a separate rendering path and adds latency. Compatibility with the Poco X6 Pro's Mali-G615 MC6 is not established by the published Mali-G610 test.

## Build
Open the `FrameGenMobile` directory in Android Studio, use JDK 17, and build the `app` debug variant. The GitHub Actions workflow also builds the debug APK and uploads it as an artifact.

## Device target
- Poco X6 Pro
- MediaTek Dimensity 8300 Ultra
- Mali-G615 MC6
- Android 16
- Non-root target
