# Validation report — PES 2021 PORT + PanPlay 1.2.7

Date: 2027-01-01

## Scope

This report records checks performed in the available Linux workspace. It distinguishes source inspection from Android device/runtime validation.

## Passed checks

- PanPlay source provenance checked against the uploaded archive: commit `d32a7f49f41ecc1c9818f0bb81d28362e3ef2cd4`, app version `1.2.7`.
- The PES app tree contains the imported PanPlay/Winlator Java/Kotlin X server and native socket/shared-memory support.
- `BuiltinXServer.start()` is present and configures the in-process X server, `DISPLAY=:0`, `TMPDIR`, Unix socket, and optional SysV shared-memory broker.
- The Wine runner contains an EXE launch path and Box64/WoW64 emulator selection.
- All shell scripts passed `sh -n` syntax validation.
- Android manifest XML and bundled component/driver JSON parsed successfully.
- Native source files referenced by the merged CMake project exist.

Run `scripts/validate-source.sh` to repeat the offline structural checks.

## Failed or blocked checks

- Runtime fetch attempted with `scripts/fetch-launcher-components.sh`; failed because DNS could not resolve `downloads.gamenative.app` (`curl: (6) Could not resolve host`).
- All eight runtime archives listed in `app/bundled-components.json` are absent from the source tree: imagefs, Proton/Wine, FEX, DXVK, VKD3D, Box64, PulseAudio, and ALSA.
- APK build attempted with `./gradlew --no-daemon assembleDebug`; failed before Gradle configuration because the wrapper could not resolve `services.gradle.org` to download Gradle 9.5.0.
- Android SDK/NDK and a connected Android device are not available in this workspace.

## Not validated

- Wine or wineserver installation/boot.
- `box64 --version` or execution of an x86-64 Windows process.
- X11 server startup on Android or display of a guest window.
- PanVK driver loading on the target Mali-G57 GPU.
- Vulkan/DXVK/VKD3D rendering, audio, touch/gamepad input, or PES 2021 execution.

## What this ZIP is

A source-code integration package intended for a GitHub repository and CI build. It is **not an APK**, does not contain the large runtime archives, and is **not yet a validated playable build**.

## Next validation route

Push this project to GitHub and run the included Actions workflow (`Build PES 2021 PORT with PanPlay 1.2.7`). The workflow downloads/builds the pinned components, verifies SHA-256 hashes, runs JVM unit tests, and assembles a debug APK. Install that APK on the target Android device and collect its runtime/session logs to validate Wine, Box64, X11 and PanVK on actual hardware.
