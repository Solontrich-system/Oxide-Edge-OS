# Oxide Edge OS

Oxide Edge OS is a touch-first Android desktop environment project.
It combines a Kotlin and Jetpack Compose shell with a Rust engine.

## Android app

The Android app is the primary target.

- Compose provides the phone interface and touch navigation.
- Rust provides the native engine through JNI.
- CogFS manages the app-private workspace through SQLite metadata and Rust storage APIs.
- CogFS owns the persistent SQLite metadata layer.
- GitHub Actions builds an installable ARM64 debug APK.

Open the Android build workflow:
https://github.com/Solontrich-system/egui-desk-os/actions/workflows/android.yml

Download the oxide-edge-os-android-arm64 artifact after a successful run.

## Current Android features

- Touch-friendly Home, Files, Apps, and Settings sections.
- Rust engine status displayed inside the Android interface.
- Native CogFS-backed file listing and file creation.
- App-private workspace storage.
- ARM64 Android APK build pipeline.

## Integration status\n\n- CogFS is pinned to a reviewed Cogdesk OS commit.\n- Android JNI now routes workspace listing and file creation through CogFS.\n- CogFS stores namespace metadata in SQLite and payloads in app-private objects.\n- Existing app-private workspace files remain separate from CogFS until migration tools are added.\n- Android shared-storage access still requires Storage Access Framework integration.\n\n## Planned next features

1. Add Android Storage Access Framework support for shared folders.
2. Add Room entities and DAOs for persistent settings and app metadata.
3. Add a touch text editor and terminal interface.
4. Add draggable desktop windows and a taskbar layout.
5. Add a Rust GPU renderer using wgpu for advanced desktop effects.
6. Add Vulkan-first rendering with hardware checks and OpenGL ES fallback.

## Project structure

- src/ contains the Rust engine and RustDeskFS.
- android/ contains the Kotlin and Jetpack Compose application.
- kernel/ retains the earlier experimental PC UEFI prototype.
- .github/workflows/android.yml builds the Android APK.

## Platform note

Oxide Edge OS runs as an Android application. It does not replace Android.
Android controls hardware access, app permissions, and process isolation.
