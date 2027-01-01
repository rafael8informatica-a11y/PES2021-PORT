> **Historical note:** This document describes the pre-PanPlay runtime plan and is superseded by `PANPLAY_1.2.7_INTEGRATION_STATUS.md` and the imported PanPlay 1.2.7 engine source. Do not use its standalone PRoot/Box64/Wine paths as the active launch implementation.

# Runtime preflight — V0.8.0

This release adds a read-only audit of a runtime bundle in the app-private directory `files/runtime`. It does **not** ship Wine, Box64, PRoot, a Linux rootfs, DXVK, or Vortek. It does not execute arbitrary binaries.

Expected layout for the next integration stage:

```text
files/runtime/
  bin/proot                 # Android/ARM64 ELF64 executable
  bin/box64                 # Android/ARM64 ELF64 executable
  rootfs/etc/os-release
  rootfs/lib/ld-linux-aarch64.so.1  # or supported multiarch path
  rootfs/usr/bin/wine       # executable Wine entry point in the rootfs
  rootfs/usr/lib/wine/dxvk/ # optional, not validated by this audit
```

The audit checks ELF magic, little-endian encoding, ELF64 class and `e_machine=183` for the Android-side PRoot and Box64 launchers. It checks that Wine is present/executable and that the rootfs has an AArch64 dynamic loader. These are necessary file checks, not proof that the components are ABI-compatible or can start.

## Next engineering gate

1. Build or obtain reproducible Android/ARM64 PRoot and Box64 artifacts with compatible licenses and record their hashes/build provenance.
2. Prepare a matching ARM64 rootfs and Wine build; verify its loader and shared-library dependencies.
3. Add a controlled process supervisor with explicit argv/environment, cancellation and log capture.
4. Run a harmless Linux ARM64 smoke test, then a Windows console test under Wine.
5. Only after those pass, validate Vulkan presentation and a Direct3D 11 test.

Do not infer Mali-G57 DXVK support from Vulkan availability alone. DXVK's maintainers have stated that Mali hardware may lack features it requires, and Android is not an officially supported target. A fallback renderer or a separately engineered Vulkan translation path may be necessary.


## Graphics decision for Mali-G57

The Vulkan inventory is not a DXVK compatibility test. Current Mesa Panfrost documentation lists Mali-G57 as OpenGL/OpenGL ES-capable, but does not list Vulkan support for G57; the PanVK Vulkan implementation is listed for newer Valhall variants such as G610. Android OEM drivers may differ, so the app must query the actual device rather than infer support from the GPU name. The native diagnostic now also creates a small EGL/OpenGL ES 3 context and records vendor, renderer, version and texture limit.

DXVK remains conditional on a feature-level validation. If Vulkan requirements are not met, WineD3D/OpenGL is a candidate path to investigate, not a guaranteed fallback: its compatibility with the Android EGL/GLES stack and the target game still requires an end-to-end test.
