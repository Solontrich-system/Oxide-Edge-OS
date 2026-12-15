//! RustDeskFS v0.1: a confined, host-directory storage backend.
//!
//! This is an application filesystem layer, not yet a raw disk filesystem.

use std::{fs, io, path::{Component, Path, PathBuf}};

#[derive(Debug, Clone)]
pub struct Entry {
    pub path: PathBuf,
    pub is_dir: bool,
    pub size: u64,
}

#[derive(Debug, Clone)]
pub struct RustDeskFs {
    root: PathBuf,
}

impl RustDeskFs {
    pub fn open(root: impl AsRef<Path>) -> io::Result<Self> {
        fs::create_dir_all(root.as_ref())?;
        let root = fs::canonicalize(root)?;
        Ok(Self { root })
    }

    pub fn root(&self) -> &Path { &self.root }

    fn resolve(&self, path: impl AsRef<Path>) -> io::Result<PathBuf> {
        let path = path.as_ref();
        if path.components().any(|c| matches!(c, Component::ParentDir | Component::RootDir | Component::Prefix(_))) {
            return Err(io::Error::new(io::ErrorKind::PermissionDenied, "path escapes RustDeskFS root"));
        }
        let full = self.root.join(path);
        let parent = if full.exists() { full.clone() } else {
            full.parent().unwrap_or(&self.root).to_path_buf()
        };
        let resolved_parent = fs::canonicalize(parent)?;
        if !resolved_parent.starts_with(&self.root) {
            return Err(io::Error::new(io::ErrorKind::PermissionDenied, "path escapes RustDeskFS root"));
        }
        if full.exists() {
            let resolved = fs::canonicalize(&full)?;
            if !resolved.starts_with(&self.root) {
                return Err(io::Error::new(io::ErrorKind::PermissionDenied, "symlink escapes RustDeskFS root"));
            }
            Ok(resolved)
        } else {
            Ok(full)
        }
    }

    pub fn list(&self, directory: impl AsRef<Path>) -> io::Result<Vec<Entry>> {
        let dir = self.resolve(directory)?;
        let mut entries = Vec::new();
        for item in fs::read_dir(dir)? {
            let item = item?;
            let path = item.path();
            let resolved = fs::canonicalize(&path)?;
            if !resolved.starts_with(&self.root) { continue; }
            let metadata = fs::metadata(&resolved)?;
            entries.push(Entry { path: resolved, is_dir: metadata.is_dir(), size: metadata.len() });
        }
        entries.sort_by_key(|e| (!e.is_dir, e.path.file_name().unwrap_or_default().to_string_lossy().to_lowercase()));
        Ok(entries)
    }

    pub fn read_text(&self, path: impl AsRef<Path>) -> io::Result<String> {
        fs::read_to_string(self.resolve(path)?)
    }

    pub fn write_text(&self, path: impl AsRef<Path>, contents: &str) -> io::Result<()> {
        fs::write(self.resolve(path)?, contents)
    }

    pub fn create_file(&self, path: impl AsRef<Path>) -> io::Result<()> {
        use std::io::Write;
        let mut file = fs::OpenOptions::new().write(true).create_new(true).open(self.resolve(path)?)?;
        file.flush()
    }

    pub fn create_dir(&self, path: impl AsRef<Path>) -> io::Result<()> {
        fs::create_dir(self.resolve(path)?)
    }

    pub fn remove_file(&self, path: impl AsRef<Path>) -> io::Result<()> {
        fs::remove_file(self.resolve(path)?)
    }

    pub fn remove_empty_dir(&self, path: impl AsRef<Path>) -> io::Result<()> {
        fs::remove_dir(self.resolve(path)?)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn temp_root() -> PathBuf {
        std::env::temp_dir().join(format!("rustdeskfs-test-{}-{}",
            std::process::id(),
            std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH).unwrap().as_nanos()))
    }

    #[test]
    fn creates_lists_reads_and_removes_files() {
        let root = temp_root();
        let fsys = RustDeskFs::open(&root).unwrap();
        fsys.create_file("hello.txt").unwrap();
        fsys.write_text("hello.txt", "hello").unwrap();
        assert_eq!(fsys.read_text("hello.txt").unwrap(), "hello");
        assert_eq!(fsys.list("").unwrap().len(), 1);
        fsys.remove_file("hello.txt").unwrap();
        std::fs::remove_dir_all(root).unwrap();
    }

    #[test]
    fn rejects_parent_traversal() {
        let root = temp_root();
        let fsys = RustDeskFs::open(&root).unwrap();
        assert_eq!(fsys.read_text("../outside").unwrap_err().kind(), io::ErrorKind::PermissionDenied);
        std::fs::remove_dir_all(root).unwrap();
    }
}
