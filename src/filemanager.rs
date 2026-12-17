//! Feature-level file manager API built on the confined OxideFS backend.
use std::{io, path::{Path, PathBuf}};
use crate::oxidefs::{Entry, OxideFs};

#[derive(Debug, Clone)]
pub struct FileManager { filesystem: OxideFs }

impl FileManager {
    pub fn open(root: impl AsRef<Path>) -> io::Result<Self> {
        Ok(Self { filesystem: OxideFs::open(root)? })
    }

    pub fn root(&self) -> &Path { self.filesystem.root() }

    pub fn list(&self, directory: impl AsRef<Path>) -> io::Result<Vec<Entry>> {
        self.filesystem.list(directory)
    }

    pub fn list_wire(&self, directory: impl AsRef<Path>) -> io::Result<String> {
        Ok(self.list(directory)?.into_iter().map(|entry| {
            let name = entry.path.file_name().unwrap_or_default().to_string_lossy();
            format!("{}\\t{}\\t{}", if entry.is_dir { "DIR" } else { "FILE" }, name, entry.size)
        }).collect::<Vec<_>>().join("\\n"))
    }

    pub fn read_text(&self, path: impl AsRef<Path>) -> io::Result<String> { self.filesystem.read_text(path) }
    pub fn write_text(&self, path: impl AsRef<Path>, contents: &str) -> io::Result<()> { self.filesystem.write_text(path, contents) }
    pub fn create_file(&self, path: impl AsRef<Path>) -> io::Result<()> { self.filesystem.create_file(path) }
    pub fn create_dir(&self, path: impl AsRef<Path>) -> io::Result<()> { self.filesystem.create_dir(path) }
    pub fn remove_file(&self, path: impl AsRef<Path>) -> io::Result<()> { self.filesystem.remove_file(path) }
    pub fn remove_empty_dir(&self, path: impl AsRef<Path>) -> io::Result<()> { self.filesystem.remove_empty_dir(path) }

    pub fn rename(&self, from: impl AsRef<Path>, to: impl AsRef<Path>) -> io::Result<()> {
        let source = self.filesystem.root().join(from);
        let destination = self.filesystem.root().join(to);
        let source = std::fs::canonicalize(source)?;
        let parent = destination.parent().unwrap_or(self.filesystem.root());
        let parent = std::fs::canonicalize(parent)?;
        if !source.starts_with(self.filesystem.root()) || !parent.starts_with(self.filesystem.root()) {
            return Err(io::Error::new(io::ErrorKind::PermissionDenied, "rename escapes FileManager root"));
        }
        std::fs::rename(source, PathBuf::from(parent).join(destination.file_name().ok_or_else(|| io::Error::new(io::ErrorKind::InvalidInput, "missing destination name"))?))
    }
}
