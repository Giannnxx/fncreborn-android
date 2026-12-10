# FNC Reborn Android (Kotlin & Jetpack Compose)

A modern Kotlin and Jetpack Compose rewrite of the **FNC Reborn** Android launcher for **Fight Night Champion** (Xbox 360, 2011), preserving the core launcher, disc installer, graphics/audio configurator, custom GPU driver manager, and Xbox 360 controller remapper.

> FNC Reborn Android is a fan project based on [FNC Reborn by Whompay](https://github.com/whompay/FNCReborn). It contains no game assets or copyrighted files; you must supply your own legally acquired Xbox 360 disc image.

## Features

- **Xbox 360 Disc Image Installer (`IsoInstaller`)**: Parses XDVDFS partitions (`XGD1`, `XGD2`, `XGD3`, bare partition), verifies `default.xex` size and FNV-1a checksum for *Fight Night Champion (USA, Europe)*, and extracts game files into private app storage with live MB progress and cancellation.
- **TOML Settings Configurator (`GameSettings`)**: Reads and updates `FNCReborn.toml` in place (preserving comments and manual edits) for frame rate limit (`30`/`40`/`50`/`60`/`120` fps), rendering resolution (`720p`/`1440p`), upscaling (`FSR 1`, `CAS`, `Bilinear`), GPU queued frames (`1`–`3`), texture readback mode (`fast`, `careful`, `full`, `off`), FPS counter overlay, audio output (`AAudio` / `OpenSL ES`), audio buffer size, audio recording dump, and profiler/GPU timing toggles.
- **Custom Vulkan GPU Driver Manager (`GpuDriver`)**: Installs and validates Mesa Turnip / AdrenoTools `.zip` packages (`meta.json` + driver `.so`), switches back to the system driver, and configures `TU_DEBUG` rendering modes (`automatic`, `sysmem`, `gmem`).
- **Controller Remapper (`ControlsScreen`)**: Supports Xbox default and Nintendo (`A/B` & `X/Y` swapped) presets plus live hardware controller button, trigger, and D-pad axis remapping saved to `pad_button_map`.
- **Adaptive Material 3 & Gamepad-Friendly UI**: Designed with a dark boxing-ring palette, gold focus outlines for D-pad navigation, and responsive single-column / two-pane layouts across phones, handhelds, and tablets.

## Native Runtime Note

This repository contains the pure Kotlin/Jetpack Compose Android application. `GameActivity` configures the required environment variables (`FNC_HOME`, `FNC_GAME`, `REX_VULKAN_DRIVER_*`, `SDL_AUDIO_DRIVER`, `TU_DEBUG`) and checks for `librexruntime.so` and `libmain.so` in `nativeLibraryDir`. Running the statically recompiled Xbox 360 executable requires bundling the prebuilt ReXGlue SDK and game shared libraries built separately.

## Building

```sh
./gradlew assembleDebug
```

## Legal

Released under the [Apache License 2.0](LICENSE). See [NOTICE](NOTICE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
