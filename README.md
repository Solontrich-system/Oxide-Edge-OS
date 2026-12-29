# Oxide Edge OS

Oxide Edge OS is an Android desktop-style environment built for phones.
It gives you a touch-friendly workspace for files, apps, system information,
and WebAssembly applications. It runs as an Android app and does not replace
Android or act as a standalone phone operating system.

## What the app does

- Provides a desktop-inspired interface with Home, Files, Apps, and Settings.
- Lets you browse and create files inside Oxide's private workspace.
- Connects to a phone folder through Android's Storage Access Framework.
- Creates an `Oxide-OS` folder inside the selected phone folder.
- Imports files and folders from phone storage into the Oxide workspace.
- Exports files and folders from the Oxide workspace back to phone storage.
- Shows transfer progress and supports transfer cancellation and recovery.
- Displays device details and system information collected by the Rust engine.
- Provides themes, preferences, window management, and in-app notifications.
- Manages installed WebAssembly packages and their private app data folders.
- Validates signed WebAssembly packages and checks trusted publisher keys.
- Runs supported WebAssembly modules through Wasmi in an Android isolated
  service process.

## How the app is built

The Android interface uses Kotlin and Jetpack Compose. The native engine uses
Rust and connects to Android through JNI. OxideFS manages the app-private
workspace and confines file operations to approved workspace paths.

The Android app stores its workspace under the app's private files directory.
Android protects this directory from other ordinary apps. Uninstalling Oxide
removes its private workspace unless you export or back up your files first.

## Phone file transfers

Open Files and select Mount phone. Choose a parent folder with Android's
folder picker. Oxide creates an `Oxide-OS` folder inside it. Import copies
phone files into the private workspace. Export copies workspace files back.
The mount uses Android's Storage Access Framework. It is not a kernel-level
filesystem mount and does not grant unrestricted access to phone storage.

## WebAssembly app security

Oxide accepts signed `.oxide` packages containing a manifest, a WASM module,
and a signature. The app checks the package signature against a publisher key
stored in Oxide's private trust store. You should verify a publisher's key
fingerprint through a trusted channel before trusting it.

The runtime validates modules and applies execution fuel and memory limits.
WASM runs in a separate Android isolated-process service with its own isolated
UID. All WASM apps currently share that service UID. Each app also receives a
separate Oxide-managed data directory, but Android does not assign each WASM
app its own UID.

WASM host imports are disabled. Modules do not receive direct filesystem,
network, clipboard, notification, or Android API access. Packages requiring
those host capabilities remain blocked until secure host APIs are implemented.

## Current project status

Oxide Edge OS is under active development. Some screens and engine services
are functional, while other operating-system features remain incomplete.
It is an Android application, not a replacement for Android. Hardware access,
Android permissions, and the main application lifecycle remain controlled by
Android.

Builds and device tests are not represented as passing by this README. Check
the repository's GitHub Actions workflows for the latest build results.

## Build downloads

The Android workflow builds ARM64 APK artifacts:

- Debug APK: `oxide-edge-os-android-arm64-debug`
- Signed release APK: `oxide-edge-os-android-arm64-signed`

View the [Android build workflow](https://github.com/Solontrich-system/Oxide-Edge-OS/actions/workflows/android.yml).
