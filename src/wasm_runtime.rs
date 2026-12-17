//! Sandboxed WebAssembly execution and package trust controls.
//!
//! Every execution receives a fresh Wasmi Store. No host imports are exposed.
//! Package signatures use Ed25519 and bind the manifest plus WASM bytes.

use std::{
    collections::{BTreeMap, BTreeSet},
    fs::{self, File},
    io::{Read, Write},
    path::{Path, PathBuf},
};
use ed25519_dalek::{Signature, VerifyingKey};
use sha2::{Digest, Sha256};
use wasmi::{Config, Engine, Linker, Module, Store, StoreLimits, StoreLimitsBuilder};

const SIGNING_DOMAIN: &[u8] = b"OXIDE-EDGE-PACKAGE-V1\0";
const MAX_MANIFEST_BYTES: usize = 64 * 1024;

#[derive(Debug, Clone)]
pub struct RuntimeConfig {
    pub fuel_limit: u64,
    pub memory_limit_bytes: usize,
    pub max_module_bytes: usize,
    pub max_table_elements: usize,
}

impl Default for RuntimeConfig {
    fn default() -> Self {
        Self {
            fuel_limit: 10_000_000,
            memory_limit_bytes: 64 * 1024 * 1024,
            max_module_bytes: 32 * 1024 * 1024,
            max_table_elements: 100_000,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, PartialOrd, Ord)]
pub enum Permission {
    FilesRead,
    FilesWrite,
    Network,
    Clipboard,
    Notifications,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ExecutionReport {
    pub entry_point: String,
    pub fuel_remaining: u64,
    pub publisher_fingerprint: String,
}

#[derive(Debug)]
struct HostState {
    limits: StoreLimits,
}

/// A verified package token. Its fields stay private to prevent forged tokens.
#[derive(Debug)]
pub struct VerifiedPackage {
    manifest: Vec<u8>,
    wasm: Vec<u8>,
    signature: Vec<u8>,
    publisher_fingerprint: String,
}

#[derive(Default)]
pub struct PublisherTrustStore {
    publishers: BTreeMap<String, VerifyingKey>,
}

impl PublisherTrustStore {
    pub fn new() -> Self {
        Self::default()
    }

    /// Add a publisher key after the user verifies its fingerprint.
    /// The public key must come from a trusted source, not the package.
    pub fn trust_publisher(&mut self, public_key: [u8; 32]) -> Result<String, String> {
        let key = VerifyingKey::from_bytes(&public_key)
            .map_err(|error| format!("Invalid publisher public key: {error}"))?;
        let fingerprint = fingerprint_public_key(&public_key);
        self.publishers.insert(fingerprint.clone(), key);
        Ok(fingerprint)
    }

    pub fn revoke_publisher(&mut self, fingerprint: &str) -> bool {
        self.publishers.remove(fingerprint).is_some()
    }

    pub fn contains(&self, fingerprint: &str) -> bool {
        self.publishers.contains_key(fingerprint)
    }

    pub fn list_fingerprints(&self) -> Vec<String> {
        self.publishers.keys().cloned().collect()
    }

    /// Verify the signature and require approval for every requested permission.
    ///
    /// Signature bytes cover the domain separator, exact manifest bytes,
    /// and exact WASM bytes. Public keys are resolved only from this trust store.
    pub fn verify_package(
        &self,
        publisher_fingerprint: &str,
        manifest: &[u8],
        wasm: &[u8],
        signature_bytes: &[u8],
        approved_permissions: &BTreeSet<Permission>,
        max_module_bytes: usize,
    ) -> Result<VerifiedPackage, String> {
        if manifest.is_empty() || manifest.len() > MAX_MANIFEST_BYTES {
            return Err("Package manifest is empty or exceeds its size limit".into());
        }
        if wasm.is_empty() || wasm.len() > max_module_bytes {
            return Err("WASM module is empty or exceeds its size limit".into());
        }

        let key = self.publishers.get(publisher_fingerprint)
            .ok_or_else(|| "Publisher is not trusted".to_string())?;
        let signature_array: [u8; 64] = signature_bytes.try_into()
            .map_err(|_| "Ed25519 signature must contain exactly 64 bytes".to_string())?;
        let signature = Signature::from_bytes(&signature_array);

        let mut signed_data = Vec::with_capacity(
            SIGNING_DOMAIN.len() + manifest.len() + wasm.len() + 8
        );
        signed_data.extend_from_slice(SIGNING_DOMAIN);
        signed_data.extend_from_slice(&(manifest.len() as u64).to_le_bytes());
        signed_data.extend_from_slice(manifest);
        signed_data.extend_from_slice(&(wasm.len() as u64).to_le_bytes());
        signed_data.extend_from_slice(wasm);

        key.verify_strict(&signed_data, &signature)
            .map_err(|_| "Package signature verification failed".to_string())?;

        let requested_permissions = parse_manifest_permissions(manifest)?;
        for permission in &requested_permissions {
            if !approved_permissions.contains(permission) {
                return Err(format!("Permission approval required: {permission:?}"));
            }
        }

        Ok(VerifiedPackage {
            manifest: manifest.to_vec(),
            wasm: wasm.to_vec(),
            signature: signature_bytes.to_vec(),
            publisher_fingerprint: publisher_fingerprint.to_string(),
        })
    }

    /// Save public publisher keys in the app-private trust store.
    pub fn save(&self, path: impl AsRef<Path>) -> Result<(), String> {
        let path = path.as_ref();
        let parent = path.parent().ok_or("Trust store path has no parent directory")?;
        fs::create_dir_all(parent).map_err(|e| format!("Cannot create trust store folder: {e}"))?;
        let mut rows = String::new();
        for (fingerprint, key) in &self.publishers {
            rows.push_str(fingerprint);
            rows.push('\t');
            rows.push_str(&hex_encode(key.as_bytes()));
            rows.push('\n');
        }
        let temp = temporary_path(path);
        let mut file = File::create(&temp).map_err(|e| format!("Cannot write trust store: {e}"))?;
        file.write_all(rows.as_bytes()).map_err(|e| format!("Cannot write trust store: {e}"))?;
        file.sync_all().map_err(|e| format!("Cannot sync trust store: {e}"))?;
        fs::rename(&temp, path).map_err(|e| {
            let _ = fs::remove_file(&temp);
            format!("Cannot replace trust store: {e}")
        })?;
        Ok(())
    }

    pub fn load(path: impl AsRef<Path>) -> Result<Self, String> {
        let path = path.as_ref();
        if !path.exists() {
            return Ok(Self::new());
        }
        let metadata = fs::metadata(path).map_err(|e| format!("Cannot inspect trust store: {e}"))?;
        if metadata.len() > 1024 * 1024 {
            return Err("Publisher trust store exceeds its size limit".into());
        }
        let content = fs::read_to_string(path).map_err(|e| format!("Cannot read trust store: {e}"))?;
        let mut store = Self::new();
        for (line_number, line) in content.lines().enumerate() {
            let Some((expected_fingerprint, encoded_key)) = line.split_once('\t') else {
                return Err(format!("Invalid trust store row {}", line_number + 1));
            };
            let bytes = hex_decode(encoded_key)?;
            let public_key: [u8; 32] = bytes.try_into()
                .map_err(|_| format!("Invalid public key on trust store row {}", line_number + 1))?;
            let actual_fingerprint = store.trust_publisher(public_key)?;
            if actual_fingerprint != expected_fingerprint {
                return Err(format!("Publisher fingerprint mismatch on row {}", line_number + 1));
            }
        }
        Ok(store)
    }
}

pub struct WasmRuntime {
    config: RuntimeConfig,
}

impl Default for WasmRuntime {
    fn default() -> Self {
        Self::new(RuntimeConfig::default())
    }
}

impl WasmRuntime {
    pub fn new(config: RuntimeConfig) -> Self {
        Self { config }
    }

    /// Parse and validate a module without executing it.
    pub fn validate_bytes(&self, bytes: &[u8]) -> Result<(), String> {
        self.check_module_size(bytes)?;
        let engine = self.engine();
        Module::new(&engine, bytes)
            .map(|_| ())
            .map_err(|error| format!("WASM validation failed: {error}"))
    }

    /// Read and validate a local module without executing it.
    pub fn validate_file(&self, path: impl AsRef<Path>) -> Result<(), String> {
        let bytes = self.read_module_file(path.as_ref())?;
        self.validate_bytes(&bytes)
    }

    /// Execute only a package token produced by PublisherTrustStore.
    pub fn run_verified(
        &self,
        package: &VerifiedPackage,
        trust_store: &PublisherTrustStore,
        approved_permissions: &BTreeSet<Permission>,
    ) -> Result<ExecutionReport, String> {
        // Recheck trust and permission grants at every launch, including after revocation.
        let current = trust_store.verify_package(
            &package.publisher_fingerprint,
            &package.manifest,
            &package.wasm,
            &package.signature,
            approved_permissions,
            self.config.max_module_bytes,
        )?;
        let report = self.execute_bytes(&current.wasm)?;
        Ok(ExecutionReport {
            publisher_fingerprint: package.publisher_fingerprint.clone(),
            ..report
        })
    }

    fn execute_bytes(&self, bytes: &[u8]) -> Result<ExecutionReport, String> {
        self.check_module_size(bytes)?;
        let engine = self.engine();
        let module = Module::new(&engine, bytes)
            .map_err(|error| format!("WASM validation failed: {error}"))?;

        if module.imports().next().is_some() {
            return Err("WASM imports are disabled until approved host APIs exist".into());
        }

        let limits = StoreLimitsBuilder::new()
            .memory_size(self.config.memory_limit_bytes)
            .memories(1)
            .tables(1)
            .table_elements(self.config.max_table_elements)
            .instances(1)
            .trap_on_grow_failure(true)
            .build();

        let mut store = Store::new(&engine, HostState { limits });
        store.limiter(|state| &mut state.limits);
        store.set_fuel(self.config.fuel_limit)
            .map_err(|error| format!("Unable to set WASM fuel limit: {error}"))?;

        let linker = Linker::<HostState>::new(&engine);
        let instance = linker.instantiate_and_start(&mut store, &module)
            .map_err(|error| format!("WASM startup failed: {error}"))?;

        let entry_point = if instance.get_func(&store, "_start").is_some() {
            "_start"
        } else if instance.get_func(&store, "main").is_some() {
            "main"
        } else {
            return Err("WASM app must export _start or main with signature () -> ()".into());
        };
        let function = instance.get_typed_func::<(), ()>(&store, entry_point)
            .map_err(|error| format!("Invalid {entry_point} entry point signature: {error}"))?;
        function.call(&mut store, ())
            .map_err(|error| format!("WASM execution crashed: {error}"))?;
        let fuel_remaining = store.get_fuel()
            .map_err(|error| format!("Unable to read WASM fuel usage: {error}"))?;

        Ok(ExecutionReport {
            entry_point: entry_point.to_string(),
            fuel_remaining,
            publisher_fingerprint: String::new(),
        })
    }

    fn read_module_file(&self, path: &Path) -> Result<Vec<u8>, String> {
        let file = File::open(path)
            .map_err(|error| format!("Unable to open WASM application: {error}"))?;
        let mut bytes = Vec::new();
        file.take((self.config.max_module_bytes as u64).saturating_add(1))
            .read_to_end(&mut bytes)
            .map_err(|error| format!("Unable to read WASM application: {error}"))?;
        self.check_module_size(&bytes)?;
        Ok(bytes)
    }

    fn check_module_size(&self, bytes: &[u8]) -> Result<(), String> {
        if bytes.is_empty() {
            return Err("WASM module is empty".into());
        }
        if bytes.len() > self.config.max_module_bytes {
            return Err(format!(
                "WASM module exceeds the {} byte size limit",
                self.config.max_module_bytes
            ));
        }
        Ok(())
    }

    fn engine(&self) -> Engine {
        let mut config = Config::default();
        config.consume_fuel(true);
        config.set_max_recursion_depth(256);
        config.set_max_stack_height(1024 * 1024);
        // Reject Wasm start sections. Only the verified app entry point runs.
        config.allow_start_fn(false);
        Engine::new(&config)
    }
}


fn parse_manifest_permissions(manifest: &[u8]) -> Result<BTreeSet<Permission>, String> {
    let source = std::str::from_utf8(manifest)
        .map_err(|_| "Package manifest is not valid UTF-8".to_string())?;
    let value: toml::Value = toml::from_str(source)
        .map_err(|error| format!("Invalid package manifest: {error}"))?;
    let Some(items) = value.get("permissions") else {
        return Ok(BTreeSet::new());
    };
    let items = items.as_array()
        .ok_or("Manifest permissions must be a TOML array")?;
    let mut permissions = BTreeSet::new();
    for item in items {
        let name = item.as_str()
            .ok_or("Manifest permission entries must be strings")?;
        let permission = match name {
            "files_read" => Permission::FilesRead,
            "files_write" => Permission::FilesWrite,
            "network" => Permission::Network,
            "clipboard" => Permission::Clipboard,
            "notifications" => Permission::Notifications,
            _ => return Err(format!("Unknown package permission: {name}")),
        };
        permissions.insert(permission);
    }
    Ok(permissions)
}

pub fn fingerprint_public_key(public_key: &[u8; 32]) -> String {
    let digest = Sha256::digest(public_key);
    hex_encode(&digest)
}

fn hex_encode(bytes: &[u8]) -> String {
    const HEX: &[u8; 16] = b"0123456789abcdef";
    let mut output = String::with_capacity(bytes.len() * 2);
    for byte in bytes {
        output.push(HEX[(byte >> 4) as usize] as char);
        output.push(HEX[(byte & 0x0f) as usize] as char);
    }
    output
}

fn hex_decode(value: &str) -> Result<Vec<u8>, String> {
    if value.len() % 2 != 0 {
        return Err("Invalid hexadecimal value in publisher trust store".into());
    }
    let mut output = Vec::with_capacity(value.len() / 2);
    for pair in value.as_bytes().chunks_exact(2) {
        let high = (pair[0] as char).to_digit(16)
            .ok_or("Invalid hexadecimal value in publisher trust store")?;
        let low = (pair[1] as char).to_digit(16)
            .ok_or("Invalid hexadecimal value in publisher trust store")?;
        output.push(((high << 4) | low) as u8);
    }
    Ok(output)
}

pub fn decode_public_key_hex(value: &str) -> Result<[u8; 32], String> {
    let bytes = hex_decode(value)?;
    bytes.try_into().map_err(|_| "Ed25519 public key must contain exactly 32 bytes".into())
}

fn temporary_path(path: &Path) -> PathBuf {
    let mut name = path.as_os_str().to_os_string();
    name.push(".tmp");
    PathBuf::from(name)
}

#[cfg(test)]
mod tests {
    use super::*;
    use ed25519_dalek::{Signer, SigningKey};

    fn signed_package() -> (SigningKey, Vec<u8>, Vec<u8>, Vec<u8>, Vec<u8>) {
        let signing_key = SigningKey::from_bytes(&[7u8; 32]);
        let manifest = br#"id = "sample"
name = "Sample"
version = "1.0.0"
"#.to_vec();
        let wasm = br#"(module (func (export "main")))"#.to_vec();
        let mut payload = Vec::new();
        payload.extend_from_slice(SIGNING_DOMAIN);
        payload.extend_from_slice(&(manifest.len() as u64).to_le_bytes());
        payload.extend_from_slice(&manifest);
        payload.extend_from_slice(&(wasm.len() as u64).to_le_bytes());
        payload.extend_from_slice(&wasm);
        let signature = signing_key.sign(&payload).to_bytes().to_vec();
        (signing_key, manifest, wasm, signature, payload)
    }

    #[test]
    fn validates_a_wasm_module_before_execution() {
        assert!(WasmRuntime::default().validate_bytes(br#"(module)"#).is_ok());
    }

    #[test]
    fn rejects_invalid_wasm_bytes() {
        assert!(WasmRuntime::default().validate_bytes(b"not wasm").is_err());
    }

    #[test]
    fn rejects_modules_with_unapproved_imports() {
        let (key, manifest, _wasm, signature, _) = signed_package();
        let imported = br#"(module (import "oxide" "log" (func)) (func (export "main")))"#;
        let mut store = PublisherTrustStore::new();
        let fingerprint = store.trust_publisher(key.verifying_key().to_bytes()).unwrap();
        let mut payload = Vec::new();
        payload.extend_from_slice(SIGNING_DOMAIN);
        payload.extend_from_slice(&(manifest.len() as u64).to_le_bytes());
        payload.extend_from_slice(&manifest);
        payload.extend_from_slice(&(imported.len() as u64).to_le_bytes());
        payload.extend_from_slice(imported);
        let imported_signature = key.sign(&payload).to_bytes();
        let approved = BTreeSet::new();
        let package = store.verify_package(&fingerprint, &manifest, imported, &imported_signature, &approved, 1024).unwrap();
        assert!(WasmRuntime::default().run_verified(&package, &store, &BTreeSet::new()).unwrap_err().contains("imports are disabled"));
        assert!(!signature.is_empty());
    }

    #[test]
    fn rejects_unknown_publishers_and_bad_signatures() {
        let (key, manifest, wasm, signature, _) = signed_package();
        let mut store = PublisherTrustStore::new();
        let fingerprint = store.trust_publisher(key.verifying_key().to_bytes()).unwrap();
        let approved = BTreeSet::new();
        let mut changed = wasm.clone();
        changed.push(0);
        assert!(store.verify_package(&fingerprint, &manifest, &changed, &signature, &approved, 1024).is_err());
        assert!(store.verify_package("unknown", &manifest, &wasm, &signature, &approved, 1024).is_err());
    }

    #[test]
    fn requires_explicit_permission_approval() {
        let (key, _manifest, wasm, _signature, _) = signed_package();
        let mut store = PublisherTrustStore::new();
        let fingerprint = store.trust_publisher(key.verifying_key().to_bytes()).unwrap();
        let manifest = br#"id = "sample"
name = "Sample"
version = "1.0.0"
permissions = ["files_read"]
"#;
        let mut payload = Vec::new();
        payload.extend_from_slice(SIGNING_DOMAIN);
        payload.extend_from_slice(&(manifest.len() as u64).to_le_bytes());
        payload.extend_from_slice(manifest);
        payload.extend_from_slice(&(wasm.len() as u64).to_le_bytes());
        payload.extend_from_slice(&wasm);
        let signature = key.sign(&payload).to_bytes();
        let approved = BTreeSet::new();
        assert!(store.verify_package(&fingerprint, manifest, &wasm, &signature, &approved, 1024)
            .unwrap_err().contains("Permission approval required"));
    }

    #[test]
    fn runs_only_verified_packages_with_fuel_limits() {
        let (key, manifest, wasm, signature, _) = signed_package();
        let mut store = PublisherTrustStore::new();
        let fingerprint = store.trust_publisher(key.verifying_key().to_bytes()).unwrap();
        let approved = BTreeSet::new();
        let package = store.verify_package(&fingerprint, &manifest, &wasm, &signature, &approved, 1024).unwrap();
        let report = WasmRuntime::default().run_verified(&package, &store, &approved).unwrap();
        assert_eq!(report.entry_point, "main");
        assert_eq!(report.publisher_fingerprint, fingerprint);
        assert!(report.fuel_remaining < RuntimeConfig::default().fuel_limit);
    }

    #[test]
    fn stops_infinite_loops_when_fuel_runs_out() {
        let (key, manifest, _, _, _) = signed_package();
        let wasm = br#"(module (func (export "main") (loop br 0)))"#;
        let mut payload = Vec::new();
        payload.extend_from_slice(SIGNING_DOMAIN);
        payload.extend_from_slice(&(manifest.len() as u64).to_le_bytes());
        payload.extend_from_slice(&manifest);
        payload.extend_from_slice(&(wasm.len() as u64).to_le_bytes());
        payload.extend_from_slice(wasm);
        let signature = key.sign(&payload).to_bytes();
        let mut trust = PublisherTrustStore::new();
        let fingerprint = trust.trust_publisher(key.verifying_key().to_bytes()).unwrap();
        let package = trust.verify_package(&fingerprint, &manifest, wasm, &signature, &BTreeSet::new(), 1024).unwrap();
        let runtime = WasmRuntime::new(RuntimeConfig { fuel_limit: 100, ..RuntimeConfig::default() });
        assert!(runtime.run_verified(&package, &trust, &BTreeSet::new()).unwrap_err().contains("execution crashed"));
    }

    #[test]
    fn rejects_start_sections_before_running_untrusted_initializers() {
        let (key, manifest, _, _, _) = signed_package();
        let wasm = br#"(module (func $init) (start $init) (func (export "main")))"#;
        let mut payload = Vec::new();
        payload.extend_from_slice(SIGNING_DOMAIN);
        payload.extend_from_slice(&(manifest.len() as u64).to_le_bytes());
        payload.extend_from_slice(&manifest);
        payload.extend_from_slice(&(wasm.len() as u64).to_le_bytes());
        payload.extend_from_slice(wasm);
        let signature = key.sign(&payload).to_bytes();
        let mut trust = PublisherTrustStore::new();
        let fingerprint = trust.trust_publisher(key.verifying_key().to_bytes()).unwrap();
        let package = trust.verify_package(&fingerprint, &manifest, wasm, &signature, &BTreeSet::new(), 1024).unwrap();
        assert!(WasmRuntime::default().run_verified(&package, &trust, &BTreeSet::new()).is_err());
    }

    #[test]
    fn rejects_modules_over_the_configured_size() {
        let runtime = WasmRuntime::new(RuntimeConfig { max_module_bytes: 4, ..RuntimeConfig::default() });
        assert!(runtime.validate_bytes(b"12345").unwrap_err().contains("size limit"));
    }


    #[test]
    fn revocation_blocks_previously_verified_packages() {
        let (key, manifest, wasm, signature, _) = signed_package();
        let mut trust = PublisherTrustStore::new();
        let fingerprint = trust.trust_publisher(key.verifying_key().to_bytes()).unwrap();
        let package = trust.verify_package(&fingerprint, &manifest, &wasm, &signature, &BTreeSet::new(), 1024).unwrap();
        trust.revoke_publisher(&fingerprint);
        assert!(WasmRuntime::default().run_verified(&package, &trust, &BTreeSet::new())
            .unwrap_err().contains("Publisher is not trusted"));
    }

    #[test]
    fn permission_revocation_blocks_previously_verified_packages() {
        let (key, _, wasm, _, _) = signed_package();
        let manifest = br#"id = "sample"
name = "Sample"
version = "1.0.0"
permissions = ["files_read"]
"#;
        let mut payload = Vec::new();
        payload.extend_from_slice(SIGNING_DOMAIN);
        payload.extend_from_slice(&(manifest.len() as u64).to_le_bytes());
        payload.extend_from_slice(manifest);
        payload.extend_from_slice(&(wasm.len() as u64).to_le_bytes());
        payload.extend_from_slice(&wasm);
        let signature = key.sign(&payload).to_bytes();
        let mut trust = PublisherTrustStore::new();
        let fingerprint = trust.trust_publisher(key.verifying_key().to_bytes()).unwrap();
        let approved = [Permission::FilesRead].into_iter().collect();
        let package = trust.verify_package(&fingerprint, manifest, &wasm, &signature, &approved, 1024).unwrap();
        assert!(WasmRuntime::default().run_verified(&package, &trust, &BTreeSet::new())
            .unwrap_err().contains("Permission approval required"));
    }

    #[test]
    fn enforces_linear_memory_limit_during_instantiation() {
        let (key, manifest, _, _, _) = signed_package();
        let wasm = br#"(module (memory 2) (func (export "main")))"#;
        let mut payload = Vec::new();
        payload.extend_from_slice(SIGNING_DOMAIN);
        payload.extend_from_slice(&(manifest.len() as u64).to_le_bytes());
        payload.extend_from_slice(&manifest);
        payload.extend_from_slice(&(wasm.len() as u64).to_le_bytes());
        payload.extend_from_slice(wasm);
        let signature = key.sign(&payload).to_bytes();
        let mut trust = PublisherTrustStore::new();
        let fingerprint = trust.trust_publisher(key.verifying_key().to_bytes()).unwrap();
        let package = trust.verify_package(&fingerprint, &manifest, wasm, &signature, &BTreeSet::new(), 1024).unwrap();
        let runtime = WasmRuntime::new(RuntimeConfig {
            memory_limit_bytes: 64 * 1024,
            ..RuntimeConfig::default()
        });
        assert!(runtime.run_verified(&package, &trust, &BTreeSet::new()).unwrap_err().contains("startup failed"));
    }


    #[test]
    fn validates_publisher_public_key_hex_and_fingerprint() {
        let (key, _, _, _, _) = signed_package();
        let encoded = hex_encode(&key.verifying_key().to_bytes());
        let decoded = decode_public_key_hex(&encoded).unwrap();
        assert_eq!(decoded, key.verifying_key().to_bytes());
        assert_eq!(fingerprint_public_key(&decoded).len(), 64);
        assert!(decode_public_key_hex("abcd").is_err());
    }

    #[test]
    fn persists_only_trusted_public_keys() {
        let (key, _, _, _, _) = signed_package();
        let mut store = PublisherTrustStore::new();
        let fingerprint = store.trust_publisher(key.verifying_key().to_bytes()).unwrap();
        let path = std::env::temp_dir().join(format!("oxide-trust-{}.txt", fingerprint));
        store.save(&path).unwrap();
        let loaded = PublisherTrustStore::load(&path).unwrap();
        assert!(loaded.contains(&fingerprint));
        let _ = fs::remove_file(path);
    }
}
