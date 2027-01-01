> **Historical note:** This document describes the pre-PanPlay runtime plan and is superseded by `PANPLAY_1.2.7_INTEGRATION_STATUS.md` and the imported PanPlay 1.2.7 engine source. Do not use its standalone PRoot/Box64/Wine paths as the active launch implementation.

# Runtime preflight — V0.10.0

This document describes the first Box64 + Wine execution bridge. It is not a claim that the runtime has been built or tested on the target phone.

## Required private app layout

```text
files/runtime/
  proot/root/bin/proot
  proot/root/lib/                 # if supplied by the Android PRoot package
  box64/bin/box64                 # ELF64 little-endian AArch64
  rootfs/etc/os-release
  rootfs/lib/ld-linux-aarch64.so.1 # or distro multiarch path
  rootfs/usr/bin/env
  rootfs/usr/lib/x86_64-linux-gnu/ # non-empty x86-64 dependency tree
  rootfs/opt/wine/bin/wine64      # ELF64 little-endian x86-64
  rootfs/opt/wine/lib/            # Wine runtime libraries
  rootfs/root/                    # writable Wine prefix parent
  games/                          # copied user-selected PE32+ x86-64 EXE
```

## Execution plan

1. PRoot starts on Android and enters `rootfs` with `/dev`, `/proc` and `/sys` bind mounts.
2. App-private `runtime/box64` is bound at `/opt/box64`.
3. For an EXE test, app-private `runtime/games` is bound at `/games`.
4. `/usr/bin/env -u LD_LIBRARY_PATH` removes the Android-side PRoot support-library path from the Linux child environment.
5. Box64 runs `/opt/wine/bin/wine64`; the selected EXE is passed as `/games/<filename>`.
6. The smoke test invokes `wine64 --version` and captures combined output, exit code and timeout state.

## Architecture gate

- PRoot: ELF64 AArch64 (183).
- Box64: ELF64 AArch64 (183).
- Wine: ELF64 x86-64 (62).
- Selected game executable: PE32+ AMD64 (0x8664 / 0x20B).

The first pass intentionally rejects 32-bit x86 and ARM Windows executables. A suitable Wine WOW64/Box32 route is a separate compatibility task; upstream marks parts of the Box64/Wine WOW64 route experimental.

## Not yet implemented or verified

- No complete rootfs/Wine artifact has been produced.
- No Box64 or PRoot build workflow has been executed yet.
- No Wine prefix has been created on the phone.
- No real process has been launched on Android.
- No X server/Android surface bridge, D3D backend, DXVK, audio, gamepad or touch mapping is connected.
- Therefore this version cannot yet claim that PES 2021 reaches a menu or displays video.

A successful filesystem preflight is only a prerequisite, not a runtime success result.
