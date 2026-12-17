# RIFE Android port audit

Status: research milestone; no interpolation engine is integrated yet.

## Target
- Device: Poco X6 Pro, MediaTek MT6897, Mali-G615 MC6.
- App ABI: arm64-v8a.
- Runtime: Android 16, Vulkan 1.3.
- Constraint: no root, no Shizuku, no proprietary Lossless.dll.

## Upstream implementation
The canonical reference is `nihui/rife-ncnn-vulkan` (MIT). Its RIFE v4.6 path is not a single generic ncnn network call. The upstream implementation includes:
- the RIFE class and v4-specific processing path;
- custom Warp layer registration;
- preprocessing/postprocessing Vulkan compute shaders;
- model loading and timestep handling;
- ncnn plus Vulkan Android-compatible native dependencies.

The upstream command-line project documents the two-frame-in / one-interpolated-frame-out contract. It is desktop-oriented and does not provide a ready-made Android JNI library.

## Android sample audit
The public `Natnat999/rife-android` sample is not a safe drop-in dependency:
- Its CMake expects `app/src/main/cpp/ncnn/${ANDROID_ABI}`, but that directory is explicitly ignored by its `.gitignore` and is not included in the repository.
- Its JNI code expects `rife-v4.6.param` and `rife-v4.6.bin`, while its Kotlin downloader saves upstream files named `flownet.param` and `flownet.bin`.
- Its JNI calls a generic `input0` / `input1` / `timestep` network interface and does not port the canonical RIFE v4 processing path, custom Warp layer, or shader pipeline from upstream.

Therefore, do not copy this sample as-is or claim it is a working RIFE v4.6 Android engine.

## Correct port plan
1. Vendor/build ncnn for Android arm64-v8a with Vulkan enabled, pinning an exact upstream revision.
2. Port the MIT-licensed upstream RIFE v4 implementation, including `rife.cpp`, `rife.h`, `warp.cpp`, `rife_ops.h`, generated shader headers, and required shader build steps.
3. Add a JNI wrapper that accepts two Android bitmap/image buffers and returns the interpolated output plus timing and backend diagnostics.
4. Download model files from the pinned upstream model directory to app-private storage. Verify SHA-256 before loading and keep model files separate from the APK if size requires it.
5. Add an offline test screen with two selected images, explicit midpoint output, inference milliseconds, actual ncnn backend (Vulkan or CPU), and errors.
6. Build arm64 APK in CI and test on the Poco X6 Pro before enabling any live capture experiment.

## Acceptance criteria
- Both source images decode and have matching dimensions.
- The engine loads the correct RIFE v4.6 model and custom layers.
- A real generated midpoint PNG is saved and viewable.
- Logs prove whether Vulkan or CPU executed the inference.
- Timings are measured on-device at several resolutions (start at 320p/480p, then 720p).
- No FPS multiplier is shown unless generated frames are actually presented.

## Licensing
Preserve the MIT notices for ncnn and RIFE ncnn Vulkan and include third-party notices for every native dependency and model. Do not bundle proprietary Lossless.dll or extracted proprietary shaders.
