# Oxide Edge OS

Oxide Edge OS is a touch-first Android desktop environment project.
It combines a Kotlin and Jetpack Compose shell with a Rust engine.

## Project website

The GitHub Pages workflow assembles the website from the root web files.
It publishes index.html, app.js, styles.css, and the Oxide logo.
Changes to those files trigger deployment on the main branch.
You can also start deployment manually from GitHub Actions.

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
- Wasmi 2.0.6 runtime core with module validation, isolated stores, fuel metering, and memory limits.
- Android JNI bridge for validating local WASM modules from the Sandbox screen.
- Confined virtual paths backed by app-private storage.
- ARM64 Android APK build pipeline.

The Android app creates its workspace below Context.filesDir/workspace.
Android retains this private workspace between launches and removes it on uninstall.
The Sandbox screen reads package metadata from workspace/apps and reports sandbox folders.
Each sandbox folder uses files, cache, and config subdirectories.
The Wasmi runtime validates modules before execution and creates a fresh Store per run.
Each Store receives a fuel budget and a bounded linear-memory allocation.
Modules receive no host imports, filesystem access, networking, or Android APIs.
The Android Sandbox screen exposes module validation through the Rust JNI bridge.
App launch remains disabled until publisher signature verification and permission approval exist.
The first runtime entry points are exported _start or main functions with () -> () signatures.
The Rust app catalog includes Shell and Oxide Sandbox as protected built-in entries.

The Rust engine reads Linux procfs and filesystem statistics every five seconds.
Storage figures describe the app-private volume, not all device storage.

## Project structure

- src/systeminfo.rs collects CPU, RAM, kernel, uptime, and volume telemetry.
- src/filemanager.rs provides the feature-level file manager API.
- src/oxidefs.rs provides confined filesystem operations.

### OxideFS security model

OxideFS anchors operations to an open workspace directory descriptor.
It opens each parent directory with `O_NOFOLLOW`.
Absolute paths, traversal components, and symlinks are rejected.
File creation uses exclusive creation flags.
Text updates use temporary files and atomic rename.
Text reads and writes have a 16 MiB size limit.
OxideFS supports Android ARM64 and Unix desktop targets.
- src/theme.rs stores native Rust theme palettes.
- src/storage.rs reports mounted-volume capacity.
- src/apps.rs tracks app metadata, lifecycle state, and platform operation requests.
- src/settings.rs stores typed preferences with atomic file persistence.
- src/windowmanager.rs manages window geometry, focus, stacking, and state transitions.
- src/notifications.rs manages notification history, unread counts, and dismissal.
- src/wasm_runtime.rs validates and executes isolated WebAssembly modules with Wasmi.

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


## Wasmi package security

Oxide validates WebAssembly modules without running them.
Execution requires a VerifiedPackage returned by PublisherTrustStore.
Publisher keys must be trusted separately from package contents.
Never trust a public key supplied inside an imported package.

The Ed25519 signature covers a domain separator, manifest length,
exact manifest bytes, WASM length, and exact WASM bytes.
The signature file contains the raw 64-byte Ed25519 signature.
The publisher public key stays in the app-private trust store.
The trust store stores public keys only and supports key revocation.

The manifest permissions field accepts files_read, files_write, network,
clipboard, and notifications. Every requested permission needs approval.
No host imports are currently implemented, even after approval.
WASM start sections are rejected to prevent pre-entry execution.
Fuel, memory, table, instance, recursion, stack, and module-size limits apply.


Publisher trust starts empty. Oxide's official public signing key still needs
to be supplied and verified by the project owner before official packages
receive automatic trust. Do not insert a placeholder or generated key.
The runtime rechecks publisher trust and permission approval on every launch,
so revoking a key or permission blocks previously verified packages.

The Android Sandbox screen supports publisher-key import and revocation.
It previews the SHA-256 fingerprint before accepting a public key.
Users must compare this fingerprint through a trusted channel.
The publisher store starts empty until the owner adds the official key.


## Signed .oxide package installation core

The Rust package installer accepts an unpacked .oxide directory containing
manifest.toml, app.wasm, and signature.sig. It rejects symlinks, extra files,
unsafe app identifiers, oversized inputs, invalid modules, unknown publishers,
and missing permission approvals. It verifies Ed25519 signatures before writing.
It stages files inside the private apps directory, then commits by directory rename.
The installer core is exposed as oxide_package::install_package_directory.
The Android Sandbox screen imports unpacked package folders through Android's
Storage Access Framework. It copies bounded inputs into app-private cache storage,
previews the manifest, and asks users to approve each requested permission.
Installation calls the Rust verifier, which checks publisher trust, signatures,
permissions, module validity, and safe package identifiers before committing.
Approved permissions do not expose host APIs yet. WASM imports remain disabled.


## Storage durability and transfer recovery

OxideFS syncs file contents before publishing atomic writes. It also syncs
parent directories after create, remove, and rename operations. Opening the
FileManager removes abandoned `.oxide-tmp-*` files without following symlinks.

Android imports stage content inside the private workspace. Oxide publishes
completed imports with an atomic move, so partial imports never appear as final
files. Android exports use temporary SAF entries and rename completed entries
into their final names. Startup cleanup removes abandoned import and export
staging entries. Some Android document providers do not support rename. Oxide
will stop the export rather than expose an incomplete final file.

These protections reduce crash damage. They do not replace verified backups
or guarantee durability on every third-party Android storage provider.
