# Android app

Oxide Edge OS now has a Kotlin and Jetpack Compose Android shell with a Rust
native engine. The first Android target is ARM64.

## Architecture

- Kotlin and Jetpack Compose render the touch-first Android interface.
- Rust exposes native engine calls through JNI.
- RustDeskFS manages the app-private workspace.
- GitHub Actions builds the ARM64 Rust library and debug APK.
- Room dependencies prepare the persistent SQLite data layer.

## Build

Open the Android APK workflow in GitHub Actions. Download the
egui-desk-os-android-arm64 artifact after a successful run.

The APK installs as a normal Android app. It does not replace Android.
The current file manager uses app-private storage. Shared storage access
through Android's Storage Access Framework is a planned next step.

## Local build requirements

Install Android Studio, JDK 17, Android SDK 35, and Android NDK r27c.
Install Rust stable with the aarch64-linux-android target and cargo-ndk.

Build the Rust library:

    cargo ndk -t arm64-v8a -o android/app/src/main/jniLibs build --release --lib

Build the APK from the android directory:

    gradle assembleDebug
