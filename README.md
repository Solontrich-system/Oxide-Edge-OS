# Oxide Edge OS

Oxide Edge OS is a touch-first Android desktop environment project.
It combines a Kotlin and Jetpack Compose shell with a Rust engine.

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

- Touch-friendly Home, Files, Apps, Settings, System, and Themes sections.
- Live system telemetry collected by the Rust engine through JNI.
- RAM usage, app-volume capacity, CPU count, CPU model, kernel, and uptime.
- Device model, Android release, SDK, ABI, and OxideFS runtime details.
- Native OxideFS file listing and file creation.
- Built-in Oxide Sandbox entry in the Apps list.
- Private workspace folders for app packages, sandbox data, publisher keys, and logs.
- Per-app sandbox folders split into files, cache, and config.
- Sandbox screen showing installed WASM package metadata and storage usage.
- Confined virtual paths backed by app-private storage.
- ARM64 Android APK build pipeline.

The Android app creates its workspace below Context.filesDir/workspace.
Android retains this private workspace between launches and removes it on uninstall.
The Sandbox screen reads package metadata from workspace/apps and reports sandbox folders.
Each sandbox folder uses files, cache, and config subdirectories.
WASM execution, signing enforcement, and live runtime controls require the runtime layer.
The Rust app catalog includes Shell and Oxide Sandbox as protected built-in entries.

The Rust engine reads Linux procfs and filesystem statistics every five seconds.
Storage figures describe the app-private volume, not all device storage.

## Project structure

- src/systeminfo.rs collects CPU, RAM, kernel, uptime, and volume telemetry.
- src/filemanager.rs provides the feature-level file manager API.
- src/oxidefs.rs provides confined virtual filesystem operations.
- src/theme.rs stores native Rust theme palettes.
- src/storage.rs reports mounted-volume capacity.
- src/apps.rs tracks app metadata, lifecycle state, and platform operation requests.
- src/settings.rs stores typed preferences with atomic file persistence.
- src/windowmanager.rs manages window geometry, focus, stacking, and state transitions.
- src/notifications.rs manages notification history, unread counts, and dismissal.

The app manager exposes requests for the Android shell to execute. It does not
install or launch Android packages by itself. The notification center stores
in-process notifications. Android notification delivery needs a platform bridge.
- android/ contains the Kotlin and Jetpack Compose application.
- Android UI screens live in separate files under app/ui/screens/.
- Shared UI components and theme definitions have dedicated files.
- .github/workflows/android.yml builds the Android APK.

## Platform note

Oxide Edge OS runs as an Android application. It does not replace Android.
Android controls hardware access, app permissions, and process isolation.
