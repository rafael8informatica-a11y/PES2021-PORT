# PES 2021 PORT — PanPlay 1.2.7 integration status

## Imported into the PES app source

- PanPlay 1.2.7 Kotlin/Java launcher, component manager, Wine/Proton container manager, FEX/Box64 selection, DXVK/VKD3D configuration, driver management, audio, gamepad input, session logging, and in-process Winlator X server.
- Winlator-derived Java X server and native Unix-socket/SysV shared-memory support.
- PanPlay native Vulkan probe, framebuffer layer, and controller shim source.
- PanPlay resources/assets and component catalog metadata.
- PanPlay MIT notice and Winlator LGPL-2.1 notice/license files.
- PES launcher remains the exported Android entry activity; PanPlay's manager is an internal activity opened from the PES UI.

## Android integration decisions

- App ID: `com.pes2021.port`.
- PanPlay source namespace retained as `dev.zenithblue.panvklauncher` so its JNI/R references remain stable.
- `targetSdk 28` and `minSdk 28` retained from PanPlay 1.2.7. This is intentional for its executable Wine runtime model; targetSdk 34 was incompatible with the upstream W^X assumption.
- PanPlay absolute app-private paths and document-provider authority were changed to the PES app ID.
- CMake now builds both the original PES native library and PanPlay/Winlator native libraries.

## Not yet complete / not verified

- No APK build has been run in this environment: Android SDK/NDK and Gradle distribution are not installed locally.
- PanVK driver binary and runtime archives are not present in the uploaded source ZIP. The build expects the pinned driver download and optional component build/fetch scripts.
- `bundleComponents` defaults off for source-only builds. FEX, DXVK, VKD3D, Proton and imagefs must be installed/bundled before a game can start.
- The PES UI currently opens the imported PanPlay component/game manager for setup. The final PES-specific launch flow and SAF game-folder import are not yet connected end-to-end.
- No Wine boot, X11 frame, Vulkan PanVK, Direct3D, audio, input, or PES 2021 test has been performed on the target phone.

## Version provenance

The imported source is the user-provided `panplay-main_1.zip`, commit `d32a7f49f41ecc1c9818f0bb81d28362e3ef2cd4`, identified by its README/build metadata as PanPlay 1.2.7. Its bundled driver pin is PanVK Kbase RC3 / Mesa 26.3.0-devel, not the later PanPlay 1.4.1 / Mesa 27.0.0 stack.

## Work completed in this adaptation pass

- Imported 168 PanPlay/Winlator Java and Kotlin source files into the PES app tree.
- Imported the PanPlay CMake/native probe, framebuffer layer, controller shim and Winlator X-server native support; merged them with the existing PES native Vulkan library.
- Imported PanPlay resources, presets, dependency DLLs, component metadata, runtime build scripts and the audio/DXVK/VKD3D cross-build support files.
- Changed the Android app identity to `com.pes2021.port`, retained the PanPlay source namespace for its JNI and resource references, and updated its document-provider authority and app-private path.
- Added `PanPlayRuntimeBridge` so the PES screen can open the internal PanPlay manager and report actual installed component/driver/container state.
- Replaced the old non-graphical Box64/Wine smoke-test button path with the integrated PanPlay manager entry point.
- Added a CI workflow that fetches/builds the pinned PanPlay 1.2.7 runtime archives, verifies their SHA-256 values, runs unit tests and assembles the APK.
- Preserved PanPlay MIT and Winlator LGPL-2.1 notices and source/license files.

## Validation performed here

- Android manifest XML parsed successfully.
- Component catalog and PanVK driver metadata JSON parsed successfully.
- All native source paths referenced by the merged CMakeLists were confirmed to exist.
- Imported shell build scripts passed `sh -n` syntax validation.
- Gradle/APK build was attempted but could not start: Gradle 9.5.0 distribution download failed with DNS `UnknownHostException` for `services.gradle.org`; Android SDK/NDK are not installed in this workspace.
- Kotlin/Android compilation, APK packaging and device execution remain unverified.
