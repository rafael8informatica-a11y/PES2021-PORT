> **Historical note:** This document describes the pre-PanPlay runtime plan and is superseded by `PANPLAY_1.2.7_INTEGRATION_STATUS.md` and the imported PanPlay 1.2.7 engine source. Do not use its standalone PRoot/Box64/Wine paths as the active launch implementation.

# Graphics and runtime integration roadmap — V0.12.0

This document records the remaining engineering work. It is intentionally explicit so that a structural prototype is not mistaken for a game port.

## Runtime staging contract
Expected private app directory layout:

```text
files/runtime/
  proot/root/bin/proot
  proot/root/lib/                  # PRoot support libraries, if required
  box64/bin/box64
  rootfs/etc/os-release
  rootfs/usr/bin/env
  rootfs/lib/ld-linux-aarch64.so.1 # or supported multiarch location
  rootfs/lib64/ld-linux-x86-64.so.2
  rootfs/usr/lib/x86_64-linux-gnu/libc.so.6
  rootfs/opt/wine/bin/wine64
  rootfs/opt/wine/bin/wineserver
  rootfs/opt/wine/lib/             # complete Wine libraries
  rootfs/usr/lib/x86_64-linux-gnu/ # complete x86-64 dependencies
  rootfs/root/.wine/               # initialized prefix; not included yet
```

The app's current preflight checks representative files and architectures only. A production preflight must additionally parse `PT_INTERP` and `DT_NEEDED`, resolve every dependency against the staged rootfs, verify checksums/provenance and execute a smoke test in the actual Android process environment.

## Graphics work required
1. **Partially completed:** add an Android `GLSurfaceView` ES 3 surface probe with pause/resume lifecycle and frame/error counters. This proves only the Android app's own surface path when built and run; it does not pass a surface to Wine.
2. Implement a native `SurfaceView`/`ANativeWindow` bridge and pass a valid surface to the guest graphics backend.
3. Select a real rendering strategy based on device capabilities. Probe Vulkan extensions/features and OpenGL ES capabilities on-device; do not infer support from the Android API level alone.
4. Implement or integrate a Wine graphics path (WineD3D/OpenGL ES translation or a verified Vulkan path) and connect its swapchain/window operations to the Android surface.
5. Handle resize, pause/resume, surface loss/recreation, orientation and process teardown.
6. Implement touch/gamepad input translation and audio output.
7. Add a deterministic graphics test executable and measure frame pacing, memory, thermal behavior and crashes before trying a large game.

## Mali-specific cautions
- Turnip is a Mesa Vulkan driver associated with Qualcomm Adreno; it is not the driver to select for Mali-G57.
- Do not enable DXVK merely because Vulkan is listed. Verify the actual Mali driver, Vulkan version, required extensions and Wine integration on the target device.
- If the device driver lacks required Vulkan features, evaluate a WineD3D/OpenGL ES route or stop and report the limitation rather than advertising unsupported compatibility.

## Validation gates
- Gate A: Android APK builds and unit tests pass.
- Gate B: real PRoot launches inside app sandbox.
- Gate C: real Box64 starts and reports version in the staged rootfs.
- Gate D: real Wine starts, initializes prefix and runs a simple console Windows program.
- Gate E: a simple Windows GUI/3D sample renders to Android surface with input/audio.
- Gate F: PES 2021 launches, renders, accepts controls and completes repeatable play sessions without unacceptable crashes/thermal throttling.

The V0.12.0 surface probe does not pass Gate E: it is not a guest Windows renderer and has not yet been run on-device. Only Gate F supports a claim that PES 2021 runs on the target phone. No gate has been passed on the target phone yet.
