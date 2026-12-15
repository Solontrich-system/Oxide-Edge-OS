# Android ARM64 build groundwork

The project now selects eframe's GameActivity backend for Android targets.
The target is `aarch64-linux-android` and the APK packaging step remains separate.

## Linux build host

Install Rust, the Android NDK, Android platform tools, and Java.
Install the Rust Android target:

```sh
rustup target add aarch64-linux-android
cargo install cargo-ndk
```

Set the NDK environment variable to your installed NDK directory:

```sh
export ANDROID_NDK_HOME="$HOME/Android/Sdk/ndk/<installed-version>"
export ANDROID_NDK_ROOT="$ANDROID_NDK_HOME"
```

## Current limitation

This repository still launches through the desktop `main` entry point.
It does not yet contain the Android `android_main` entry point or Gradle wrapper.
Therefore, this groundwork does not produce an installable APK yet.
Android storage permissions and the Rust program runner also need Android-specific work.
Choose GameActivity for future touch and soft-keyboard input support.
