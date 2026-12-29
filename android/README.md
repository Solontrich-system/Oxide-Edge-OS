# Android app

Oxide Edge OS has a Kotlin and Jetpack Compose Android shell with a Rust
native engine. The first Android target is ARM64.

## Architecture

- Kotlin and Jetpack Compose render the touch-first Android interface.
- Rust exposes native engine calls through JNI.
- RustDeskFS manages the app-private workspace.
- GitHub Actions builds the ARM64 Rust library and APKs.
- Room dependencies prepare the persistent SQLite data layer.

## Build

Open the Android APK workflow:
https://github.com/Solontrich-system/Oxide-Edge-OS/actions/workflows/android.yml

Download `oxide-edge-os-android-arm64-debug` for testing.
Download `oxide-edge-os-android-arm64-signed` for installation.

The APK installs as a normal Android app. It does not replace Android.
The file manager stores Oxide files in app-private storage. From Files, select
Mount phone to grant access to an Android folder through the Storage Access
Framework. Import copies files into Oxide. Export copies workspace files back.
Android keeps the folder permission across app restarts. This is a SAF-backed
folder mount, not a kernel or POSIX filesystem mount. Transfers support files
up to 1 GiB and avoid overwriting existing names.

## Local build requirements

Install Android Studio, JDK 17, Android SDK 35, and Android NDK r27c.
Install Rust stable with the aarch64-linux-android target and cargo-ndk.

Build the Rust library:

    cargo ndk -t arm64-v8a -o android/app/src/main/jniLibs build --release --lib

Build the APK from the android directory:

    gradle assembleDebug


### Phone storage folder

In Files, choose a parent folder once using Android's folder picker. Oxide creates and uses an `Oxide-OS` folder inside it. For example, selecting `Documents` creates `Documents/Oxide-OS`. Imports and exports then use this dedicated folder automatically. Android's scoped-storage rules prevent ordinary apps from silently creating arbitrary folders at the shared-storage root on newer Android versions.

Folder transfers preserve nested directories in both directions. Select a phone folder and choose Import folder, or choose Export folder beside a workspace directory. Transfers avoid overwriting existing names by adding a numbered suffix. Each transfer is limited to 1 GiB, 10,000 entries, and 32 directory levels. Symbolic links are not exported.


## WASM runtime isolation

Signed packages are rechecked before execution. Oxide transfers verified module bytes
to a non-exported Android isolated-process service through a Binder pipe. The service
runs under an isolated Android UID, separate from the main Oxide app UID. It receives
no workspace paths and exposes no WASM host imports. Fuel, memory, module size, and
table limits remain enforced by Wasmi. Packages requesting host permissions remain
blocked until capability-backed host APIs exist.

Android assigns one isolated UID to this runtime service. WASM modules share it.
A unique Android UID for every WASM app requires a separate installed Android package
for each app. The current runtime does not claim per-module UID separation.
