//! OxideFS: a confined filesystem adapter built on rust-vfs.
//!
//! PhysicalFS provides the host storage backend. VfsPath provides virtual paths.

use std::{
    fs,
    io::{self, Write},
    path::{Component, Path, PathBuf},
};

use vfs::{PhysicalFS, VfsFileType, VfsPath};

#[derive(Debug, Clone)]
pub struct Entry {
    pub path: PathBuf,
    pub is_dir: bool,
    pub size: u64,
}

#[derive(Debug, Clone)]
pub struct OxideFs {
    root: PathBuf,
    vfs_root: VfsPath,
}

impl OxideFs {
    pub fn open(root: impl AsRef<Path>) -> io::Result<Self> {
        fs::create_dir_all(root.as_ref())?;
        let root = fs::canonicalize(root)?;
        let vfs_root = VfsPath::new(PhysicalFS::new(root.clone()));
        Ok(Self { root, vfs_root })
    }

    pub fn root(&self) -> &Path {
        &self.root
    }

    fn resolve(&self, path: impl AsRef<Path>) -> io::Result<VfsPath> {
        let path = path.as_ref();

        if path.components().any(|component| {
            matches!(
                component,
                Component::ParentDir | Component::RootDir | Component::Prefix(_)
            )
        }) {
            return Err(io::Error::new(
                io::ErrorKind::PermissionDenied,
                "path escapes OxideFS root",
            ));
        }

        let relative = path.to_str().ok_or_else(|| {
            io::Error::new(io::ErrorKind::InvalidInput, "path is not valid UTF-8")
        })?;

        if !relative.is_empty() {
            let full = self.root.join(path);
            let checked = match fs::symlink_metadata(&full) {
                Ok(metadata) if metadata.file_type().is_symlink() => {
                    fs::canonicalize(&full).map_err(|_| {
                        io::Error::new(
                            io::ErrorKind::PermissionDenied,
                            "symlink target is unavailable or outside OxideFS",
                        )
                    })?
                }
                Ok(_) => fs::canonicalize(&full)?,
                Err(error) if error.kind() == io::ErrorKind::NotFound => {
                    fs::canonicalize(full.parent().unwrap_or(&self.root))?
                }
                Err(error) => return Err(error),
            };

            if !checked.starts_with(&self.root) {
                return Err(io::Error::new(
                    io::ErrorKind::PermissionDenied,
                    "path escapes OxideFS root",
                ));
            }
        }

        if relative.is_empty() {
            Ok(self.vfs_root.clone())
        } else {
            self.vfs_root
                .join(relative)
                .map_err(|error| io::Error::new(io::ErrorKind::Other, error.to_string()))
        }
    }

    pub fn list(&self, directory: impl AsRef<Path>) -> io::Result<Vec<Entry>> {
        let directory = self.resolve(directory)?;
        let children = directory
            .read_dir()
            .map_err(|error| io::Error::new(io::ErrorKind::Other, error.to_string()))?;

        let mut entries = Vec::new();

        for child in children {
            let host_path = self.root.join(child.as_str().trim_start_matches('/'));
            let resolved = match fs::canonicalize(&host_path) {
                Ok(path) if path.starts_with(&self.root) => path,
                _ => continue,
            };

            let metadata = child
                .metadata()
                .map_err(|error| io::Error::new(io::ErrorKind::Other, error.to_string()))?;

            entries.push(Entry {
                path: resolved,
                is_dir: metadata.file_type == VfsFileType::Directory,
                size: metadata.len,
            });
        }

        entries.sort_by_key(|entry| {
            (
                !entry.is_dir,
                entry
                    .path
                    .file_name()
                    .unwrap_or_default()
                    .to_string_lossy()
                    .to_lowercase(),
            )
        });

        Ok(entries)
    }

    pub fn read_text(&self, path: impl AsRef<Path>) -> io::Result<String> {
        self.resolve(path)?
            .read_to_string()
            .map_err(|error| io::Error::new(io::ErrorKind::Other, error.to_string()))
    }

    pub fn write_text(&self, path: impl AsRef<Path>, contents: &str) -> io::Result<()> {
        let file = self.resolve(path)?;
        let mut output = file
            .create_file()
            .map_err(|error| io::Error::new(io::ErrorKind::Other, error.to_string()))?;
        output.write_all(contents.as_bytes())
    }

    pub fn create_file(&self, path: impl AsRef<Path>) -> io::Result<()> {
        let file = self.resolve(path)?;

        if file
            .exists()
            .map_err(|error| io::Error::new(io::ErrorKind::Other, error.to_string()))?
        {
            return Err(io::Error::new(
                io::ErrorKind::AlreadyExists,
                "file or directory already exists",
            ));
        }

        file.create_file()
            .map(|_| ())
            .map_err(|error| io::Error::new(io::ErrorKind::Other, error.to_string()))
    }

    pub fn create_dir(&self, path: impl AsRef<Path>) -> io::Result<()> {
        self.resolve(path)?
            .create_dir()
            .map_err(|error| io::Error::new(io::ErrorKind::Other, error.to_string()))
    }

    pub fn remove_file(&self, path: impl AsRef<Path>) -> io::Result<()> {
        self.resolve(path)?
            .remove_file()
            .map_err(|error| io::Error::new(io::ErrorKind::Other, error.to_string()))
    }

    pub fn remove_empty_dir(&self, path: impl AsRef<Path>) -> io::Result<()> {
        self.resolve(path)?
            .remove_dir()
            .map_err(|error| io::Error::new(io::ErrorKind::Other, error.to_string()))
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn temp_root() -> PathBuf {
        std::env::temp_dir().join(format!(
            "oxidefs-test-{}-{}",
            std::process::id(),
            std::time::SystemTime::now()
                .duration_since(std::time::UNIX_EPOCH)
                .unwrap()
                .as_nanos()
        ))
    }

    #[test]
    fn creates_lists_reads_and_removes_files() {
        let root = temp_root();
        let filesystem = OxideFs::open(&root).unwrap();

        filesystem.create_file("hello.txt").unwrap();
        filesystem.write_text("hello.txt", "hello").unwrap();

        assert_eq!(filesystem.read_text("hello.txt").unwrap(), "hello");
        assert_eq!(filesystem.list("").unwrap().len(), 1);

        filesystem.remove_file("hello.txt").unwrap();
        fs::remove_dir_all(root).unwrap();
    }

    #[test]
    fn rejects_parent_traversal() {
        let root = temp_root();
        let filesystem = OxideFs::open(&root).unwrap();

        assert_eq!(
            filesystem.read_text("../outside").unwrap_err().kind(),
            io::ErrorKind::PermissionDenied
        );

        fs::remove_dir_all(root).unwrap();
    }
}
