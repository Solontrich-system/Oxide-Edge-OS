//! Verified .oxide directory package loading and atomic installation.
//!
//! A package contains manifest.toml, app.wasm, and signature.sig.
//! The signature is checked before any package enters the installed apps folder.

use std::{
    fs::{self, File, OpenOptions},
    io::{Read, Write},
    path::{Component, Path, PathBuf},
};

use toml::Value;

use crate::wasm_runtime::{Permission, PublisherTrustStore, WasmRuntime};

const MAX_MANIFEST_BYTES: usize = 64 * 1024;
const MAX_SIGNATURE_BYTES: usize = 64;
const MAX_ID_BYTES: usize = 64;


#[derive(Debug, Clone, PartialEq, Eq)]
pub struct PackagePreview {
    pub id: String,
    pub name: String,
    pub version: String,
    pub requested_permissions: Vec<String>,
}

/// Inspect an unpacked package without installing or executing it.
pub fn preview_package_directory(
    source: impl AsRef<Path>,
    runtime: &WasmRuntime,
) -> Result<PackagePreview, String> {
    let source = source.as_ref();
    let source_meta = fs::symlink_metadata(source)
        .map_err(|e| format!("Cannot inspect package directory: {e}"))?;
    if !source_meta.file_type().is_dir() {
        return Err("Package source must be a real directory".into());
    }
    validate_package_directory_entries(source)?;
    let manifest = read_bounded_regular_file(&source.join("manifest.toml"), MAX_MANIFEST_BYTES)?;
    let wasm = read_bounded_regular_file(&source.join("app.wasm"), 32 * 1024 * 1024)?;
    let signature = read_bounded_regular_file(&source.join("signature.sig"), MAX_SIGNATURE_BYTES)?;
    if signature.len() != MAX_SIGNATURE_BYTES {
        return Err("Package signature must contain exactly 64 bytes".into());
    }
    let metadata: Value = toml::from_str(std::str::from_utf8(&manifest)
        .map_err(|e| format!("Package manifest is not UTF-8: {e}"))?)
        .map_err(|e| format!("Invalid package manifest: {e}"))?;
    let id = required_string(&metadata, "id")?;
    validate_package_id(&id)?;
    let name = required_string(&metadata, "name")?;
    let version = required_string(&metadata, "version")?;
    let requested_permissions = metadata.get("permissions")
        .and_then(Value::as_array)
        .map(|items| items.iter().map(|item| item.as_str()
            .map(str::to_owned)
            .ok_or_else(|| "Manifest permission entries must be strings".to_string()))
            .collect::<Result<Vec<_>, _>>())
        .transpose()?.unwrap_or_default();
    // Reuse the runtime's strict permission parser.
    let mut unique = std::collections::BTreeSet::new();
    for permission in &requested_permissions {
        if !unique.insert(permission.clone()) {
            continue;
        }
        if !matches!(permission.as_str(), "files_read" | "files_write" | "network" | "clipboard" | "notifications") {
            return Err(format!("Unknown package permission: {permission}"));
        }
    }
    runtime.validate_bytes(&wasm)?;
    Ok(PackagePreview { id, name, version, requested_permissions })
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct InstalledPackage {
    pub id: String,
    pub name: String,
    pub version: String,
    pub publisher_fingerprint: String,
    pub install_path: PathBuf,
}

/// Verify and install one unpacked .oxide directory.
/// The package directory must contain only regular files for its three inputs.
pub fn install_package_directory(
    source: impl AsRef<Path>,
    apps_directory: impl AsRef<Path>,
    trust_store: &PublisherTrustStore,
    approved_permissions: &std::collections::BTreeSet<Permission>,
    runtime: &WasmRuntime,
) -> Result<InstalledPackage, String> {
    let source = source.as_ref();
    let apps_directory = apps_directory.as_ref();

    let source_meta = fs::symlink_metadata(source)
        .map_err(|e| format!("Cannot inspect package directory: {e}"))?;
    if !source_meta.file_type().is_dir() {
        return Err("Package source must be a real directory".into());
    }
    validate_package_directory_entries(source)?;

    let manifest = read_bounded_regular_file(&source.join("manifest.toml"), MAX_MANIFEST_BYTES)?;
    let wasm = read_bounded_regular_file(&source.join("app.wasm"), 32 * 1024 * 1024)?;
    let signature = read_bounded_regular_file(&source.join("signature.sig"), MAX_SIGNATURE_BYTES)?;
    if signature.len() != MAX_SIGNATURE_BYTES {
        return Err("Package signature must contain exactly 64 bytes".into());
    }

    let metadata: Value = toml::from_str(std::str::from_utf8(&manifest).map_err(|e| format!("Package manifest is not UTF-8: {e}"))?)
        .map_err(|e| format!("Invalid package manifest: {e}"))?;
    let id = required_string(&metadata, "id")?;
    let name = required_string(&metadata, "name")?;
    let version = required_string(&metadata, "version")?;
    validate_package_id(&id)?;

    // Reject malformed modules before installation, without executing them.
    runtime.validate_bytes(&wasm)?;

    // Signature and permission approval are checked before writing any installed files.
    let fingerprint = fingerprint_from_signature_check(
        trust_store,
        &manifest,
        &wasm,
        &signature,
        approved_permissions,
    )?;

    fs::create_dir_all(apps_directory)
        .map_err(|e| format!("Cannot create installed apps folder: {e}"))?;
    let destination = apps_directory.join(&id);
    if destination.exists() {
        return Err(format!("Application {id} is already installed"));
    }

    let staging = apps_directory.join(format!(".{id}.installing"));
    fs::create_dir(&staging)
        .map_err(|e| format!("Cannot create package staging folder: {e}"))?;

    let result = (|| {
        write_new_file(&staging.join("manifest.toml"), &manifest)?;
        write_new_file(&staging.join("app.wasm"), &wasm)?;
        write_new_file(&staging.join("signature.sig"), &signature)?;
        File::open(&staging)
            .and_then(|dir| dir.sync_all())
            .map_err(|e| format!("Cannot sync package staging folder: {e}"))?;
        fs::rename(&staging, &destination)
            .map_err(|e| format!("Cannot commit package installation: {e}"))?;
        Ok(())
    })();

    if let Err(error) = result {
        let _ = fs::remove_dir_all(&staging);
        return Err(error);
    }

    Ok(InstalledPackage {
        id,
        name,
        version,
        publisher_fingerprint: fingerprint,
        install_path: destination,
    })
}

fn fingerprint_from_signature_check(
    trust_store: &PublisherTrustStore,
    manifest: &[u8],
    wasm: &[u8],
    signature: &[u8],
    approved_permissions: &std::collections::BTreeSet<Permission>,
) -> Result<String, String> {
    // Fingerprints are resolved from the trust store, never from package data.
    for fingerprint in trust_store.list_fingerprints() {
        if trust_store.verify_package(
            &fingerprint,
            manifest,
            wasm,
            signature,
            approved_permissions,
            32 * 1024 * 1024,
        ).is_ok() {
            return Ok(fingerprint);
        }
    }
    Err("No trusted publisher verified this package and its permissions".into())
}

fn validate_package_directory_entries(source: &Path) -> Result<(), String> {
    let mut names = std::collections::BTreeSet::new();
    for entry in fs::read_dir(source)
        .map_err(|e| format!("Cannot list package directory: {e}"))?
    {
        let entry = entry.map_err(|e| format!("Cannot read package directory entry: {e}"))?;
        let metadata = fs::symlink_metadata(entry.path())
            .map_err(|e| format!("Cannot inspect package directory entry: {e}"))?;
        if !metadata.file_type().is_file() {
            return Err("Package directory entries must be regular files".into());
        }
        let name = entry.file_name().to_string_lossy().into_owned();
        if !matches!(name.as_str(), "manifest.toml" | "app.wasm" | "signature.sig") {
            return Err(format!("Unexpected file in package directory: {name}"));
        }
        names.insert(name);
    }
    if names.len() != 3 {
        return Err("Package requires manifest.toml, app.wasm, and signature.sig".into());
    }
    Ok(())
}

fn read_bounded_regular_file(path: &Path, limit: usize) -> Result<Vec<u8>, String> {
    let metadata = fs::symlink_metadata(path)
        .map_err(|e| format!("Cannot inspect package file {}: {e}", path.display()))?;
    if !metadata.file_type().is_file() {
        return Err(format!("Package input is not a regular file: {}", path.display()));
    }
    if metadata.len() > limit as u64 {
        return Err(format!("Package input exceeds its size limit: {}", path.display()));
    }
    let file = File::open(path)
        .map_err(|e| format!("Cannot open package file {}: {e}", path.display()))?;
    let mut bytes = Vec::with_capacity(metadata.len() as usize);
    file.take((limit as u64).saturating_add(1))
        .read_to_end(&mut bytes)
        .map_err(|e| format!("Cannot read package file {}: {e}", path.display()))?;
    if bytes.len() > limit {
        return Err(format!("Package input exceeds its size limit: {}", path.display()));
    }
    Ok(bytes)
}

fn write_new_file(path: &Path, bytes: &[u8]) -> Result<(), String> {
    let mut file = OpenOptions::new()
        .write(true)
        .create_new(true)
        .open(path)
        .map_err(|e| format!("Cannot create installed package file: {e}"))?;
    file.write_all(bytes)
        .and_then(|_| file.sync_all())
        .map_err(|e| format!("Cannot write installed package file: {e}"))
}

fn required_string(value: &Value, field: &str) -> Result<String, String> {
    value.get(field)
        .and_then(Value::as_str)
        .map(str::to_owned)
        .filter(|value| !value.trim().is_empty())
        .ok_or_else(|| format!("Package manifest requires a non-empty {field}"))
}

fn validate_package_id(id: &str) -> Result<(), String> {
    if id.len() > MAX_ID_BYTES
        || id == "."
        || id == ".."
        || id.is_empty()
        || !id.bytes().all(|byte| byte.is_ascii_alphanumeric() || matches!(byte, b'-' | b'_' | b'.'))
        || Path::new(id).components().any(|part| !matches!(part, Component::Normal(_)))
    {
        return Err("Package id contains unsafe path characters".into());
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;
    use ed25519_dalek::{Signer, SigningKey};

    #[test]
    fn rejects_unsafe_package_ids() {
        for id in ["", ".", "..", "../escape", "app/name", "two words"] {
            assert!(validate_package_id(id).is_err(), "accepted {id}");
        }
        assert!(validate_package_id("oxide-notes_2.0").is_ok());
    }

    #[test]
    fn installs_only_a_valid_signed_package() {
        let root = std::env::temp_dir().join(format!("oxide-package-install-{}", std::process::id()));
        let _ = fs::remove_dir_all(&root);
        let source = root.join("source");
        let apps = root.join("apps");
        fs::create_dir_all(&source).unwrap();
        let manifest = b"id = \"sample-app\"\nname = \"Sample App\"\nversion = \"1.0.0\"\n";
        let wasm = b"\0asm\x01\0\0\0";
        let key = SigningKey::from_bytes(&[19u8; 32]);
        let mut payload = Vec::new();
        payload.extend_from_slice(b"OXIDE-EDGE-PACKAGE-V1\0");
        payload.extend_from_slice(&(manifest.len() as u64).to_le_bytes());
        payload.extend_from_slice(manifest);
        payload.extend_from_slice(&(wasm.len() as u64).to_le_bytes());
        payload.extend_from_slice(wasm);
        let signature = key.sign(&payload).to_bytes();
        fs::write(source.join("manifest.toml"), manifest).unwrap();
        fs::write(source.join("app.wasm"), wasm).unwrap();
        fs::write(source.join("signature.sig"), signature).unwrap();

        let mut trust = PublisherTrustStore::new();
        let fingerprint = trust.trust_publisher(key.verifying_key().to_bytes()).unwrap();
        let installed = install_package_directory(
            &source,
            &apps,
            &trust,
            &std::collections::BTreeSet::new(),
            &WasmRuntime::default(),
        ).unwrap();
        assert_eq!(installed.id, "sample-app");
        assert_eq!(installed.publisher_fingerprint, fingerprint);
        assert_eq!(fs::read(installed.install_path.join("app.wasm")).unwrap(), wasm);
        let _ = fs::remove_dir_all(root);
    }

    #[test]
    fn rejects_unexpected_package_files() {
        let root = std::env::temp_dir().join(format!("oxide-package-extra-{}", std::process::id()));
        let _ = fs::remove_dir_all(&root);
        fs::create_dir_all(&root).unwrap();
        for name in ["manifest.toml", "app.wasm", "signature.sig"] {
            fs::write(root.join(name), b"x").unwrap();
        }
        fs::write(root.join("payload.bin"), b"unexpected").unwrap();
        assert!(validate_package_directory_entries(&root).is_err());
        let _ = fs::remove_dir_all(root);
    }

    #[test]
    fn rejects_symlink_package_inputs() {
        let root = std::env::temp_dir().join(format!("oxide-package-symlink-{}", std::process::id()));
        let _ = fs::remove_dir_all(&root);
        fs::create_dir_all(&root).unwrap();
        let target = root.join("target");
        fs::write(&target, b"content").unwrap();
        let link = root.join("link");
        #[cfg(unix)]
        std::os::unix::fs::symlink(&target, &link).unwrap();
        #[cfg(unix)]
        assert!(read_bounded_regular_file(&link, 128).is_err());
        let _ = fs::remove_dir_all(root);
    }
}
