//! Sandboxed WebAssembly execution using Wasmi.
//!
//! Each call creates a fresh Store and Instance. Modules receive no host
//! imports, filesystem access, networking, or Android APIs by default.

use std::{fs, path::Path};
use wasmi::{Config, Engine, Linker, Module, Store, StoreLimits, StoreLimitsBuilder};

#[derive(Debug, Clone)]
pub struct RuntimeConfig {
    pub fuel_limit: u64,
    pub memory_limit_bytes: usize,
    pub max_module_bytes: usize,
}

impl Default for RuntimeConfig {
    fn default() -> Self {
        Self {
            fuel_limit: 10_000_000,
            memory_limit_bytes: 64 * 1024 * 1024,
            max_module_bytes: 32 * 1024 * 1024,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ExecutionReport {
    pub entry_point: String,
    pub fuel_remaining: u64,
}

#[derive(Debug)]
struct HostState {
    limits: StoreLimits,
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

    /// Read and validate a local module after checking its size on disk.
    pub fn validate_file(&self, path: impl AsRef<Path>) -> Result<(), String> {
        let bytes = self.read_module_file(path.as_ref())?;
        self.validate_bytes(&bytes)
    }

    /// Load, validate, instantiate, and run an app from a local WASM file.
    ///
    /// Only modules without imports are accepted in this first runtime stage.
    /// The app entry point must export `_start` or `main` as () -> ().
    pub fn run_file(&self, path: impl AsRef<Path>) -> Result<ExecutionReport, String> {
        let bytes = self.read_module_file(path.as_ref())?;
        self.execute_bytes(&bytes)
    }

    fn read_module_file(&self, path: &Path) -> Result<Vec<u8>, String> {
        let metadata = fs::metadata(path)
            .map_err(|error| format!("Unable to inspect WASM application: {error}"))?;
        if metadata.len() > self.config.max_module_bytes as u64 {
            return Err(format!(
                "WASM module exceeds the {} byte size limit",
                self.config.max_module_bytes
            ));
        }
        fs::read(path).map_err(|error| format!("Unable to read WASM application: {error}"))
    }

    /// Execute module bytes in a fresh, isolated Wasmi Store.
    pub fn execute_bytes(&self, bytes: &[u8]) -> Result<ExecutionReport, String> {
        self.check_module_size(bytes)?;

        let engine = self.engine();
        let module = Module::new(&engine, bytes)
            .map_err(|error| format!("WASM validation failed: {error}"))?;

        if module.imports().next().is_some() {
            return Err("WASM imports are disabled until explicit host permissions exist".into());
        }

        let limits = StoreLimitsBuilder::new()
            .memory_size(self.config.memory_limit_bytes)
            .memories(1)
            .tables(4)
            .instances(1)
            .build();
        let state = HostState { limits };
        let mut store = Store::new(&engine, state);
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
        })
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
        Engine::new(&config)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn validates_a_wasm_module_before_execution() {
        let runtime = WasmRuntime::default();
        let wasm = br#"(module (func (export "main")))"#;
        assert!(runtime.validate_bytes(wasm).is_ok());
    }

    #[test]
    fn rejects_invalid_wasm_bytes() {
        let runtime = WasmRuntime::default();
        assert!(runtime.validate_bytes(b"not wasm").is_err());
    }

    #[test]
    fn executes_exported_main_in_a_fresh_instance() {
        let runtime = WasmRuntime::default();
        let wasm = br#"(module (func (export "main")))"#;
        let report = runtime.execute_bytes(wasm).unwrap();
        assert_eq!(report.entry_point, "main");
        assert!(report.fuel_remaining < runtime.config.fuel_limit);
    }

    #[test]
    fn rejects_modules_with_unapproved_imports() {
        let runtime = WasmRuntime::default();
        let wasm = br#"(module
            (import "oxide" "log" (func))
            (func (export "main"))
        )"#;
        let error = runtime.execute_bytes(wasm).unwrap_err();
        assert!(error.contains("imports are disabled"));
    }

    #[test]
    fn stops_infinite_loops_when_fuel_runs_out() {
        let runtime = WasmRuntime::new(RuntimeConfig {
            fuel_limit: 100,
            ..RuntimeConfig::default()
        });
        let wasm = br#"(module (func (export "main") (loop br 0)))"#;
        let error = runtime.execute_bytes(wasm).unwrap_err();
        assert!(error.contains("execution crashed"));
    }

    #[test]
    fn rejects_modules_over_the_configured_file_size() {
        let runtime = WasmRuntime::new(RuntimeConfig {
            max_module_bytes: 4,
            ..RuntimeConfig::default()
        });
        assert!(runtime.execute_bytes(b"12345").unwrap_err().contains("size limit"));
    }
}
