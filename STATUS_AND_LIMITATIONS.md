> **Historical note:** This document describes the pre-PanPlay runtime plan and is superseded by `PANPLAY_1.2.7_INTEGRATION_STATUS.md` and the imported PanPlay 1.2.7 engine source. Do not use its standalone PRoot/Box64/Wine paths as the active launch implementation.

# PES 2021 PORT — V0.12.0 status and limitations

## What changed in V0.12.0
- Added an Android `GLSurfaceView` OpenGL ES 3 surface probe with lifecycle pause/resume handling and frame/error diagnostics.
- The probe demonstrates Android-side surface creation and frame submission only. It is explicitly NOT connected to Wine, Box64, Direct3D or the game and does not mark graphics as ready.
- Preserved the strict runtime preflight and the block on game execution without a real guest graphics path.

## What changed in V0.11.0
- Runtime preflight now validates ELF magic, ELF64 class, little-endian encoding, machine architecture and executable permission for PRoot, Box64, Wine, wineserver, `env`, the AArch64 loader, x86-64 glibc and the x86-64 dynamic loader.
- Text placeholders are rejected; a directory existing is no longer treated as proof that a binary is usable.
- The report explicitly separates structural preflight from execution and marks Android graphics/audio/input as unavailable.
- The app no longer presents an EXE launch as a meaningful game test while the Android graphics bridge is absent.
- Runner no longer injects the unsupported `DISPLAY=:0` value.
- Version and diagnostics updated to 0.11.0.

## Verification status for V0.12.0
- Source and workflow updates are included in this ZIP.
- The Android `GLSurfaceView` probe has not been compiled or run on a device in this environment because Android SDK/NDK/Gradle and a connected Android device are unavailable.
- Therefore no claim is made that the APK builds or that the probe works on the target phone.

## Verified in this development environment
- Kotlin core sources (`RuntimeInspector.kt`, `PeInspector.kt`, `WineBox64Runner.kt`) compile with the available `kotlinc` compiler.
- All three GitHub Actions workflow YAML files parse successfully.
- No Android APK was built here: Android SDK, NDK and Gradle are not installed in this environment.
- JUnit suite was not executed here. Unit tests are included for GitHub Actions.

## Still missing — blocks real PES 2021 execution
- Actual Android ARM64 PRoot binary and its support libraries.
- Actual ARM64 Box64 binary with a compatible dynarec build.
- A complete ARM64 Linux rootfs.
- A complete x86-64 Wine installation, including `wine64`, `wineserver`, loader and all transitive x86-64 dependencies.
- Initialized Wine prefix and verified registry/configuration.
- A real Android window/surface integration and compositor path. `DISPLAY=:0` is not a graphics backend.
- Direct3D translation/backend integration appropriate to the actual Mali-G57 driver. DXVK cannot be assumed to work; Adreno-specific Turnip is not a Mali solution.
- Audio routing, Android input/gamepad mapping, lifecycle handling, frame pacing and memory management.
- On-device execution tests: PRoot, `box64 --version`, `wine64 --version`, a small Windows GUI app, graphics sample and finally PES 2021.

## Important interpretation
`readyForSmokeTest=true` means only that required files pass a limited structural ELF/layout audit. It does not resolve every ELF dependency and does not prove that a process can start. It does not mean the game can display video. The current project must not be described as a working PES 2021 port.

## Target device considerations
The previously stated target is a Realme Narzo 50 5G with Dimensity 810, Mali-G57 MC2 and 6 GB RAM. Compatibility depends on its exact Android build, GPU driver, available memory, game version and graphics backend. No reliable FPS or successful launch claim can be made without testing on that device.
