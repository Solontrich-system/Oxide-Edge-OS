//! Storage capacity information for a mounted filesystem path.
use std::{io, path::Path};

#[derive(Debug, Clone, Copy, Default, PartialEq, Eq)]
pub struct StorageInfo { pub total_bytes: u64, pub available_bytes: u64, pub used_bytes: u64 }

impl StorageInfo {
    pub fn for_path(path: impl AsRef<Path>) -> io::Result<Self> {
        #[cfg(unix)] {
            use std::{ffi::CString, os::unix::ffi::OsStrExt};
            let path = CString::new(path.as_ref().as_os_str().as_bytes()).map_err(|_| io::Error::new(io::ErrorKind::InvalidInput, "storage path contains a null byte"))?;
            let mut stats = std::mem::MaybeUninit::<libc::statvfs>::uninit();
            if unsafe { libc::statvfs(path.as_ptr(), stats.as_mut_ptr()) } != 0 { return Err(io::Error::last_os_error()); }
            let stats = unsafe { stats.assume_init() };
            let unit = stats.f_frsize as u64;
            let total = (stats.f_blocks as u64).saturating_mul(unit);
            let available = (stats.f_bavail as u64).saturating_mul(unit);
            return Ok(Self { total_bytes: total, available_bytes: available, used_bytes: total.saturating_sub(available) });
        }
        #[cfg(not(unix))] { let _ = path; Err(io::Error::new(io::ErrorKind::Unsupported, "storage metrics require a Unix platform")) }
    }
}
