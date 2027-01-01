> **Historical note:** This document describes the pre-PanPlay runtime plan and is superseded by `PANPLAY_1.2.7_INTEGRATION_STATUS.md` and the imported PanPlay 1.2.7 engine source. Do not use its standalone PRoot/Box64/Wine paths as the active launch implementation.

# Runtime integration plan — V0.9.0

## Current implementation status

V0.10.0 adds a real process-launch path: Android host → PRoot ARM64 → Box64 ARM64 → x86-64 Wine → selected Windows EXE. The app has a Wine `--version` smoke-test action and a selected-EXE launch action. The runtime binaries/rootfs are not bundled, and this integration has not yet been validated on a physical Android device. A preflight pass checks files and ELF machine types only; it does not guarantee successful startup.

## Runtime stack required for a real port

A Windows x86-64 game on Android ARM64 needs a complete Linux userspace/container, Wine, an x86-64 translator such as Box64, graphics translation, audio, input, display/window integration, and storage integration. These are separate upstream projects with distinct licenses and build systems. They cannot safely be replaced by a few JNI calls or by copying arbitrary shared libraries into the APK.

### Proposed integration sequence

1. **Build environment:** establish reproducible ARM64 Linux rootfs and artifact provenance; pin exact upstream revisions and licenses.
2. **CPU/runtime layer:** build and run Box64 inside the ARM64 userspace, with its ARM64 dynarec enabled; validate a tiny x86-64 Linux ELF before Wine.
3. **Windows API layer:** stage an x86-64 Wine build (prefer a WOW64 build for a future 32-bit compatibility gate) plus its x86-64 Linux libraries; launch it through Box64. Validate `wine64 --version`, prefix creation, then a minimal Windows executable.
4. **Graphics:** enumerate Vulkan device extensions/features on the target phone; select a backend only after real driver validation. Then test a small D3D11 sample through the chosen DXVK version.
5. **Android host bridge:** implement lifecycle, surface, input, audio, filesystem permissions, process supervision, logs, and clean shutdown.
6. **Game gate:** test PES 2021 only after the preceding gates pass. Keep the game files user-supplied; do not redistribute them.

## Device-specific constraints

The target device previously identified is MediaTek Dimensity 810 / Mali-G57 MC2 / 6 GB RAM. Turnip is not the default choice for this Mali GPU; it is primarily associated with Qualcomm Adreno. A successful Vulkan instance or device enumeration is not proof that the driver supports the feature set required by a particular DXVK release. Mobile Android drivers are not automatically equivalent to supported desktop Linux drivers.

## Important upstream facts

- Box64 is an x86-64 Linux userspace emulator for ARM64 and other hosts; it is not itself a Windows API implementation. Its Android notes also describe manual `binfmt_misc` registration because Android does not use systemd.
- DXVK translates Direct3D 8/9/10/11 to Vulkan for Wine. Its driver requirements vary by DXVK version; do not assume a current DXVK build will run on the phone merely because Vulkan exists.
- Winlator is a useful reference implementation for the overall Android/Wine/Box64 stack, but this project must not claim to control or embed Winlator without a documented integration and compatible licenses.

## Validation gates (must all be evidenced)

- [ ] Reproducible ARM64 rootfs artifact generated and checksummed.
- [ ] Box64 starts and runs a known x86-64 Linux test binary in that rootfs.
- [ ] Wine initializes a prefix and runs a known Windows test executable.
- [ ] Vulkan feature/extension report compared against the selected DXVK release requirements.
- [ ] D3D11 test scene renders on the target GPU.
- [ ] Android input, audio, surface lifecycle, storage, and process shutdown pass.
- [ ] PES 2021 reaches its menu, then a match is tested with measured FPS, RAM, and thermal behavior.

## Explicit non-goals

- No automatic or undocumented Winlator control/IPC.
- No extraction or redistribution of proprietary game files.
- No claim of compatibility based only on PE headers or Vulkan enumeration.
- No promise of 60 FPS or of a playable match before device testing.


## V0.9.0 runtime preflight and graphics checks

The app performs a read-only audit of `files/runtime`: PRoot and Box64 must be ELF64 AArch64; Wine must be an ELF64 x86-64 `wine64` binary; the rootfs must contain an AArch64 loader and `os-release`, plus x86-64 Wine libraries. The launcher builds a PRoot command, bind-mounts Box64 and the selected EXE, then invokes `box64 wine64`. The first runtime action runs `wine64 --version`; it does not run automatically during app startup.

The native graphics report now includes an EGL/OpenGL ES 3 context probe in addition to Vulkan enumeration. This gives a second data point for the Mali-G57 target. The existence of OpenGL ES does not prove that WineD3D can present a game correctly, and Vulkan enumeration does not prove DXVK compatibility.


## V0.9.0 staging layout and PRoot build

The app-private staging layout is now defined as:

```text
files/runtime/
  proot/                  # unpack PRoot Android package here
    root/bin/proot
  box64/bin/box64          # ELF64 AArch64 translator
  rootfs/                  # ARM64 Linux userspace + x86-64 Wine dependencies
    etc/os-release
    lib/ld-linux-aarch64.so.1 (or distro multiarch equivalent)
    usr/lib/x86_64-linux-gnu/ # x86-64 Linux dependencies for Wine
    opt/wine/bin/wine64    # ELF64 x86-64 Wine executable
    opt/wine/lib/          # Wine runtime libraries
```

A separate workflow builds and verifies the PRoot AArch64 component. It does not create a Linux rootfs and does not build Box64 or Wine. The PRoot archive must be unpacked preserving executable permissions and its accompanying loader files. Do not mark the runtime ready based on the presence of `proot` alone.

Box64 runs Linux x86-64 programs. The Windows execution chain therefore still needs a compatible ARM64 Wine build, Box64 plus the correct x86-64 Linux userspace libraries, and a graphics path validated on the target GPU.


## V0.10.0 — Box64 + Wine launch bridge

`WineBox64Runner` centralizes the argument vector (no shell-string concatenation), binds the app-private Box64 directory into the rootfs, binds the staged game directory at `/games`, sets the Box64/Wine environment and supervises output, timeout and exit code. The UI exposes a `wine64 --version` smoke test and an EXE launch action. The selected EXE is copied from its Android document URI into app-private runtime storage before launch.

The runtime layout intentionally uses **x86-64 Wine**, not ARM64 Wine, because this route translates the Wine Linux executable through Box64. A WOW64 Wine build may handle 32-bit Windows programs without a separate 32-bit Linux userspace, but upstream documentation marks this path experimental. No 32-bit compatibility is claimed.

Remaining blockers: build/package Box64 and Wine artifacts with pinned provenance; validate PRoot's Android loader/support files; create and populate the multi-architecture rootfs; run the smoke test; validate Wine prefix creation and a small Windows executable; then tackle graphics/audio/input. No PES 2021 launch has been proven yet.


## Box64 ARM64 build pipeline

A separate GitHub Actions workflow (`build-box64-runtime.yml`) builds Box64 natively on a GitHub ARM64 runner, enables the ARM64 dynamic recompiler, disables experimental Box32 for the first x86-64-only Wine gate, checks the resulting ELF machine type and uploads a provenance/checksum artifact. GitHub documents `ubuntu-24.04-arm` as an ARM64 hosted-runner label; availability and billing depend on repository visibility and account plan. The workflow has been authored and YAML-validated locally but has **not** been executed yet. It produces Box64 only—not Wine or the multi-architecture rootfs.
