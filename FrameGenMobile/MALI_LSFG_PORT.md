# Mali LSFG integration notes

## Goal
Integrate a Mali-capable LSFG pipeline into FrameGen Mobile for the Poco X6 Pro (Dimensity 8300 Ultra / Mali-G615 MC6), Android 16, without root.

## Verified reference
- Mali reference project: https://github.com/stube123890-hue/lsfg-mali
- Android application lineage: https://github.com/FrankBarretta/LSFG-Android
- Vulkan engine lineage: https://github.com/PancakeTAS/lsfg-vk
- PanVK Android bridge: https://github.com (see the lsfg-mali PORTING_NOTES for the exact panvk-kbase-android project and pinned Mesa revision).

## Important source availability
The public `lsfg-mali` repository currently publishes README.md, HOW_WE_MADE_IT.md and PORTING_NOTES.md only. It does not publish its app-shell source, native engine fork, PanVK binary bundle, or build scripts. The release APK is a useful compatibility reference, but it is not a source-code dependency and must not be decompiled/copied without permission.

## Planned implementation
1. Keep FrameGen's existing dashboard and device telemetry.
2. Add a dedicated capture/overlay foreground service using Android MediaProjection and a user-visible consent flow.
3. Port the Android session/UI layer from LSFG-Android only under its applicable license; preserve its notices and non-commercial/sideload restrictions.
4. Integrate the MIT-licensed lsfg-vk Android engine and its Android patches, preserving the MIT notices.
5. Build or obtain a compatible PanVK + panvk-kbase Android driver package for the device's Mali Valhall generation. Do not replace the phone's system driver or require root.
6. Let the user select their own legitimately obtained Lossless.dll at runtime. Never bundle, download, commit, or redistribute Lossless.dll or extracted proprietary shaders.
7. Probe the actual Vulkan ICD, required extensions/features, shader translation, and swapchain on the target phone before enabling frame generation.
8. Measure capture FPS, generated FPS, displayed/presented FPS, latency and thermal behaviour separately. Never label mirrored frames as generated frames.

## Device compatibility status
The lsfg-mali documentation reports a working OnePlus 10R / Dimensity 8100-MAX / Mali-G610 MC6 test. It does not establish compatibility with the Poco X6 Pro / Dimensity 8300 Ultra / Mali-G615 MC6. That requires an on-device PanVK and engine probe plus sustained gameplay testing.

## Current FrameGen status
The existing FrameGen Mobile APK is still a dashboard/monitoring scaffold. This document is an integration plan, not a claim that LSFG, PanVK, MediaProjection interpolation, or a 90-to-120 FPS path has been implemented.
