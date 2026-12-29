# Workspace security changes

This update strengthens the Android workspace boundary.

- WorkspaceManager rejects symbolic links in existing path components.
- Managed app, sandbox, publisher, and log directories are checked before use.
- App listings ignore symbolic links and non-regular package files.
- Workspace size scans skip symbolic links and remain inside the workspace.
- Phone imports and exports validate workspace paths before file operations.
- Package installation validates the destination apps directory before calling Rust.

Rust OxideFS remains the primary confined file-manager implementation.

Important limitation:
Kotlin still performs some transfer and package-staging operations through Java File APIs.
Path checks reduce exposure but do not provide descriptor-relative race protection.
A later migration should route those operations through Rust OxideFS JNI methods.


## Rust-controlled workspace operations

This update moves the critical transfer operations into Rust OxideFS.

- Kotlin creates workspace directories through Rust JNI.
- Phone imports first enter app-private cache staging.
- Rust imports each staged file through no-follow source opens.
- Rust writes imports through descriptor-relative workspace operations.
- Rust publishes imported files and folders with `renameat2(RENAME_NOREPLACE)`.
- Rust exports files through descriptor-relative no-follow opens.
- Rust supplies directory listings for folder exports.
- Package installation writes staged package files through OxideFS.
- Package installation publishes app folders without replacing existing apps.
- Package input files use no-follow opens.
- Startup cleanup removes abandoned cache staging files after transfers stop.

Remaining boundary work:
- Kotlin still walks Android Storage Access Framework documents.
- Kotlin still creates and deletes SAF entries because Android owns those APIs.
- Workspace UI metadata and some app listings still use Java File metadata.
- The Android package preview still stages source files in private cache before Rust validation.
- These remaining operations need further review and runtime tests.


## Settings and publisher trust persistence

- Settings reads reject symlinks and non-regular files.
- Settings files have a 256 KiB read limit.
- Settings writes use unique, exclusive temporary files.
- Temporary settings files use private 0600 permissions on Unix platforms.
- Settings data and parent directory metadata are synced before success.
- Publisher trust reads reject symlinks and non-regular files.
- Publisher trust data remains limited to 1 MiB.
- Publisher trust writes use unique, exclusive temporary files.
- Publisher trust files use private 0600 permissions on Unix platforms.
- JNI settings and publisher operations share one process-wide persistence lock.
- Package installation holds the same lock while reading publisher trust.

Remaining limitation:
The process-wide lock does not coordinate separate OS processes.
The current Android app uses one process for these native persistence operations.
If Oxide adds multiple processes, persistence needs an OS-level file lock.

## Package installation integrity

- Package source directories open through component-by-component no-follow descriptors.
- Package input files open relative to the verified directory descriptor.
- Package inputs must remain regular files with strict size limits.
- Package directories reject extra files and non-regular entries.
- Manifest, WASM, and signature bytes are captured before verification.
- Installation stages those exact captured bytes instead of reopening source paths.
- OxideFS adds bounded binary writes with private temporary files.
- Binary package files publish with exclusive no-replace links.
- Final app publication still uses atomic no-replace directory rename.
- Failed installs remove their private staging directory.

Verification remains paused by request. These source changes are uncompiled and untested.


## WebAssembly runtime hardening

- WASM files open with no-follow flags on Unix platforms.
- WASM input must be a regular file.
- File metadata is checked before bounded reads.
- Runtime fuel, memory, module, and table limits reject unsafe values.
- Runtime configuration has hard upper bounds.
- Regression tests cover symlink files, directory inputs, and unsafe limits.

Verification remains paused by request. These source changes are uncompiled and untested.

## WebAssembly crash containment and recovery

- WebAssembly validation runs inside a Rust panic boundary.
- Verified execution runs inside the same panic boundary.
- Unexpected Rust panics return a stable runtime error to the caller.
- Wasmi execution traps remain ordinary errors with their failure details.
- Every launch still creates a fresh Engine and Store.
- A failed execution does not reuse the previous Store or instance.
- Regression tests cover panic containment and normal error preservation.

Important limitation:
Rust panic containment works only with unwind panic strategy.
A process abort, native crash, or out-of-memory kill cannot be recovered in-process.
Build configuration and runtime behavior remain unverified because builds and tests are paused.

## WebAssembly execution resource isolation

- Added a process-wide limit of two simultaneous WASM app executions.
- Acquire an execution permit only after package signature and permission checks.
- Reject additional launches while both execution slots remain occupied.
- Release each permit automatically after success, failure, or Rust unwinding.
- Keep each app in its own Wasmi Store and instance.
- Keep Wasmi memory, table, instance, fuel, recursion, and stack limits active.
- Store and instance resources drop when the execution call returns.
- Added a regression test for concurrency limits and permit release.
- This is in-process isolation, not an operating-system process sandbox.
- Native process aborts and out-of-memory kills remain outside panic recovery.
- Compilation and tests remain unverified because verification is paused.

## Android storage mount and transfer reliability

- Mount selection now requires a content URI with both read and write grants.
- The selected tree must exist and support directory reads and writes before saving.
- Persist the new grant and preference before releasing the previous mount grant.
- Save mount preferences synchronously and fail if persistence fails.
- Handle revoked Android storage permissions without crashing mount lookup.
- Bound visible phone-folder listings to 2,000 entries.
- Bound provider folder reads and recovery traversal to 10,000 entries.
- Bound recovery traversal and cleanup depth to 32 levels.
- Delete interrupted export trees post-order and retain recovery state on failure.
- Keep transfer byte, entry, depth, cancellation, and no-overwrite limits active.

Verification remains paused by request. Android compilation and device transfers remain unverified.

## Weakness 10: Android workspace permissions and lifecycle recovery

- Disabled Android cloud/device backup for the private app workspace and settings.
- Disabled cleartext network traffic at the application manifest level.
- Replaced the startup crash path with a contained workspace error screen and retry action.
- Removed the startup code that overwrote the saved theme preference on every launch.
- Persisted the current navigation section, expanded navigation state, and file-name draft across activity recreation.
- Wrapped interrupted-transfer recovery so storage permission or recovery errors appear as an app notice instead of escaping the Compose startup effect.
- Kept the existing Storage Access Framework persisted-grant workflow and Rust-owned workspace operations.

Builds and device tests were intentionally not run. Android compilation and runtime behavior remain unverified.

## Weakness 11: JNI boundary panic containment and repository layout

- Every exported Rust JNI function now runs inside a shared panic boundary.
- JNI panic fallbacks return null strings, false values, or the notification error sentinel.
- Ordinary successful JNI return values remain unchanged.
- Added regression tests for panic fallback and successful result preservation.
- Restored Cargo configuration, ignore rules, and GitHub workflows to the repository root.
- Removed an accidental nested copy of the older project tree.

Important limitation:
JNI panic containment requires Rust unwind panic strategy.
Process aborts, native faults, and out-of-memory termination remain unrecoverable.
Builds and tests remain paused, so this change is not compiled or runtime-verified.

## Weakness 12: GitHub Pages workflow and website structure

The Pages workflow previously uploaded a `site` directory that did not exist
in the repository. The project website files actually lived at the repository
root, so deployment would fail when the artifact upload step ran.

The workflow now assembles a clean `site` directory from the maintained root
files: `index.html`, `app.js`, `styles.css`, and `assets/oxide_edge_logo.webp`.
Its path filters now watch those source files and the workflow itself.
The workflow validates each required output before uploading the Pages artifact.
The deployment permissions remain limited to repository read, Pages write,
and the OIDC identity token. No GitHub repository changes were made here.


## Weakness 13: Android storage permission validation and recovery

- Replaced the storage folder picker callback with an explicit document-tree intent.
- Request read, write, persistable, and prefix grants from Android.
- Use the actual read/write grant flags returned by Android.
- Confirm Android retained both persisted grants before saving the selected folder.
- Probe real write access with a uniquely named temporary file, then remove it.
- Preserve the previous mount when a new grant or write probe fails.
- Avoid releasing an existing grant when saving the same mount fails.
- Release only the actual permissions held by the previous mount after a successful replacement.
- Treat a mount as connected only while both persisted grants remain valid.
- Refresh mount access and visible phone files whenever the app resumes.

Builds and device tests remain paused. Android compilation and provider behavior remain unverified.

## Weakness 14: per-application filesystem boundaries

- Added a Rust `AppSandbox` handle rooted inside `sandboxes/<app-id>`.
- Separate descriptor-backed roots now serve each app's `files`, `cache`, and `config` areas.
- App identifiers must use a bounded ASCII allowlist before directory creation.
- File and config operations remain relative to the selected app root.
- Added JNI initialization for app sandboxes.
- Android `WorkspaceManager.ensureSandbox` now asks Rust to create and validate all three roots.
- Added regression coverage for cross-app read isolation and traversal identifiers.
- WASM modules still receive no host imports. This remains the primary runtime boundary.
- This is filesystem API confinement inside the Oxide process, not Android UID isolation.
- Compilation and runtime tests remain unverified by request.


## Weakness 15: WASM execution in an Android isolated UID

- Added a non-exported Android service with `android:isolatedProcess="true"`.
- Android runs this service under an isolated UID, separate from Oxide's main app UID.
- The service receives module bytes through a Binder-passed pipe, not workspace paths.
- The main process rechecks the installed package signature and publisher trust before transfer.
- The signed manifest app ID must match the installed directory name.
- Packages requesting host permissions are refused because no host APIs exist yet.
- The isolated process executes with fresh Wasmi state, no host imports, fuel limits, memory limits, module limits, and table limits.
- The isolated service has no direct access to the main app's private workspace.
- Added a Run isolated action for installed WASM apps.

Android UID limitation:
The current service gives the WASM runtime one isolated UID, separate from Oxide's main UID.
All WASM apps share that isolated service UID. Android does not assign a unique package UID to each module.
True per-app Android UIDs require installing each app as a separate Android package, or another OS-managed package boundary.
The current design therefore provides process-level separation from the host, not unique UID separation between WASM apps.

Builds and tests remain paused by request. Kotlin, JNI, Rust, and device behavior are uncompiled and unverified.
