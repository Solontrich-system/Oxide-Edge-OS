# Egui Desk OS

Egui Desk OS is an early Rust desktop-environment prototype. It provides a persistent workspace filesystem, a text editor, and a Rust build/run panel.

## What works in this prototype

- Creates and browses files and folders under the `workspace/` directory.
- Reads and writes text files.
- Routes workspace reads, writes, listing, creation, and deletion through RustDeskFS.
- Rejects parent traversal and symlinks which escape the workspace root.
- Includes storage tests for basic file operations and path traversal.
- Deletes files and empty folders.
- Opens a starter Cargo project.
- Runs Cargo projects with `cargo run`.
- Compiles and runs a standalone `.rs` file with `rustc`.
- Displays compiler diagnostics and program output.

This is an application-level desktop environment, not a bootable kernel. RustDeskFS v0.1 provides a confined storage API over a host directory. It is not yet a raw disk filesystem or a RedoxFS implementation. Run commands execute with the same permissions as Egui Desk OS.

## Requirements

- Rust stable toolchain installed with rustup.
- Cargo and rustc available on `PATH`.
- A desktop environment supported by eframe/winit.

Install Rust from https://rustup.rs.

## Run

```sh
cargo run
```

The app creates `workspace/hello-rust/` on first launch.

## Run the sample project

Select `workspace/hello-rust/src/main.rs`, then press **Run Rust**. The app detects the nearest `Cargo.toml` and runs the project with Cargo.

## Build a release binary

```sh
cargo build --release
```

The binary is located under `target/release/`.

## Android status

Cargo now selects eframe GameActivity for Android targets. ARM64 build notes live in `android/README.md`. This is build groundwork only. The Android entry point, Gradle packaging, permissions, and on-device tests remain unfinished. The desktop runner invokes host `cargo` or `rustc`. Android needs a separate compiler/runtime strategy.

## Next milestones

1. Add rename, copy, move, metadata, and search to RustDeskFS.
2. Add a journaled disk-image backend with crash recovery tests.
3. Add the Android entry point and Gradle packaging.
4. Add Android scoped-storage integration.
5. Add a safe Rust compiler and program runner for Android.
