# Oxide Edge OS

Oxide Edge OS is a touch-first Android desktop environment project.
It combines a Kotlin and Jetpack Compose shell with a Rust engine.

## Rust system information dashboard

A standalone desktop mockup is available in `examples/system_info.rs`.
It uses Rust and egui. It displays host OS, architecture, CPU threads,
memory readings, uptime, and Oxide Edge OS component status.

Run it from the repository root:

```bash
cargo run --example system_info
```

Memory and uptime readings use `/proc` when the host exposes those files.
Other platform values show as unavailable when the host blocks access.
The OxideFS and service statuses describe the current project roadmap.

## Android app

The Android app is the primary target.

- Compose provides the phone interface and touch navigation.
- Rust provides the native engine through JNI.
- OxideFS manages app-private workspace storage.
- OxideFS uses rust-vfs 0.13 with the PhysicalFS backend.
- GitHub Actions builds ARM64 debug and signed release APKs.

Open the Android build workflow:
https://github.com/Solontrich-system/Oxide-Edge-OS/actions/workflows/android.yml

Download the `oxide-edge-os-android-arm64-debug` artifact for testing.
Download the `oxide-edge-os-android-arm64-signed` artifact for installation.

## Current Android features

- Touch-friendly Home, Files, Apps, and Settings sections.
- Rust engine status displayed inside the Android interface.
- Native OxideFS file listing and file creation.
- Confined virtual paths backed by app-private storage.
- ARM64 Android APK build pipeline.

## Planned next features

1. Add Android Storage Access Framework support for shared folders.
2. Add Room entities and DAOs for persistent settings and app metadata.
3. Add a touch text editor and terminal interface.
4. Add draggable desktop windows and a taskbar layout.
5. Add a Rust GPU renderer using wgpu for advanced desktop effects.
6. Add Vulkan-first rendering with hardware checks and OpenGL ES fallback.

## Project structure

- src/ contains the Rust engine and OxideFS implementation.
- examples/ contains the standalone Rust system information dashboard.
- android/ contains the Kotlin and Jetpack Compose application.
- .github/workflows/android.yml builds the Android APK.

## Platform note

Oxide Edge OS runs as an Android application. It does not replace Android.
Android controls hardware access, app permissions, and process isolation.
