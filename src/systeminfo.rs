//! Live Android and Linux system telemetry collected by the Rust engine.
use std::{fs, path::Path};

#[derive(Debug, Default, Clone)]
pub struct SystemInfo {
    pub total_ram: u64, pub available_ram: u64, pub uptime_seconds: u64,
    pub cpu_cores: usize, pub cpu_model: String, pub kernel: String,
    pub storage_total: u64, pub storage_available: u64,
}
impl SystemInfo {
    pub fn collect(storage_path: &Path) -> Self {
        let mut info = Self::default();
        if let Ok(contents) = fs::read_to_string("/proc/meminfo") {
            for line in contents.lines() {
                let mut parts = line.split_whitespace();
                let key = parts.next().unwrap_or("").trim_end_matches(':');
                let kb = parts.next().and_then(|v| v.parse::<u64>().ok()).unwrap_or(0);
                match key {
                    "MemTotal" => info.total_ram = kb.saturating_mul(1024),
                    "MemAvailable" => info.available_ram = kb.saturating_mul(1024),
                    _ => {}
                }
            }
        }
        info.uptime_seconds = fs::read_to_string("/proc/uptime").ok()
            .and_then(|s| s.split_whitespace().next()?.parse::<f64>().ok())
            .map(|v| v as u64).unwrap_or(0);
        info.cpu_cores = std::thread::available_parallelism().map(|n| n.get()).unwrap_or(1);
        if let Ok(cpuinfo) = fs::read_to_string("/proc/cpuinfo") {
            info.cpu_model = cpuinfo.lines().find_map(|line| {
                let (key, value) = line.split_once(':')?;
                if ["Hardware", "model name", "Processor"].contains(&key.trim()) {
                    Some(value.trim().to_string())
                } else { None }
            }).unwrap_or_default();
        }
        info.kernel = fs::read_to_string("/proc/version").unwrap_or_default()
            .split_whitespace().take(3).collect::<Vec<_>>().join(" ");
        #[cfg(unix)] {
            use std::{ffi::CString, os::unix::ffi::OsStrExt};
            if let Ok(path) = CString::new(storage_path.as_os_str().as_bytes()) {
                let mut stats = std::mem::MaybeUninit::<libc::statvfs>::uninit();
                if unsafe { libc::statvfs(path.as_ptr(), stats.as_mut_ptr()) } == 0 {
                    let stats = unsafe { stats.assume_init() };
                    let unit = stats.f_frsize as u64;
                    info.storage_total = (stats.f_blocks as u64).saturating_mul(unit);
                    info.storage_available = (stats.f_bavail as u64).saturating_mul(unit);
                }
            }
        }
        info
    }
    pub fn to_wire(&self, device: &str, android: &str, sdk: &str, abi: &str, package: &str, workspace: &str) -> String {
        let rows = [
            ("device", device.to_string()), ("android", android.to_string()), ("sdk", sdk.to_string()),
            ("abi", abi.to_string()), ("cpu_cores", self.cpu_cores.to_string()),
            ("cpu_model", self.cpu_model.clone()), ("kernel", self.kernel.clone()),
            ("uptime", self.uptime_seconds.to_string()), ("ram_total", self.total_ram.to_string()),
            ("ram_available", self.available_ram.to_string()),
            ("ram_used", self.total_ram.saturating_sub(self.available_ram).to_string()),
            ("storage_total", self.storage_total.to_string()),
            ("storage_available", self.storage_available.to_string()),
            ("storage_used", self.storage_total.saturating_sub(self.storage_available).to_string()),
            ("package", package.to_string()), ("workspace", workspace.to_string()),
            ("engine", "Oxide Edge OS Rust Engine 0.6.0".to_string()),
        ];
        rows.iter().map(|(k,v)| format!("{k}\t{v}")).collect::<Vec<_>>().join("\n")
    }
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn reads_cpu_and_uptime() {
        let info = SystemInfo::collect(Path::new("/"));
        assert!(info.cpu_cores >= 1);
        assert!(info.uptime_seconds > 0);
    }
}
