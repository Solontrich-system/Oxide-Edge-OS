//! Typed system preferences with safe, atomic file persistence.
use std::{collections::BTreeMap, fs, io, path::{Path, PathBuf}};

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Settings {
    path: Option<PathBuf>,
    values: BTreeMap<String, String>,
}

impl Default for Settings {
    fn default() -> Self { Self { path: None, values: BTreeMap::new() } }
}

impl Settings {
    pub fn new() -> Self { Self::default() }

    pub fn open(path: impl AsRef<Path>) -> io::Result<Self> {
        let path = path.as_ref().to_path_buf();
        let mut settings = Self { path: Some(path.clone()), values: BTreeMap::new() };
        if path.exists() {
            let contents = fs::read_to_string(&path)?;
            for (line_number, line) in contents.lines().enumerate() {
                if line.is_empty() { continue; }
                let (key, value) = line.split_once('\t').ok_or_else(|| {
                    io::Error::new(io::ErrorKind::InvalidData, format!("invalid settings row {}", line_number + 1))
                })?;
                validate_key(key)?;
                settings.values.insert(key.to_string(), decode(value)?);
            }
        }
        Ok(settings)
    }

    pub fn get(&self, key: &str) -> Option<&str> { self.values.get(key).map(String::as_str) }

    pub fn get_bool(&self, key: &str) -> Option<bool> {
        match self.get(key)? { "true" => Some(true), "false" => Some(false), _ => None }
    }

    pub fn get_u64(&self, key: &str) -> Option<u64> { self.get(key)?.parse().ok() }

    pub fn set(&mut self, key: impl Into<String>, value: impl Into<String>) -> io::Result<()> {
        let key = key.into();
        validate_key(&key)?;
        self.values.insert(key, value.into());
        Ok(())
    }

    pub fn set_bool(&mut self, key: impl Into<String>, value: bool) -> io::Result<()> {
        self.set(key, if value { "true" } else { "false" })
    }

    pub fn set_u64(&mut self, key: impl Into<String>, value: u64) -> io::Result<()> {
        self.set(key, value.to_string())
    }

    pub fn remove(&mut self, key: &str) -> Option<String> { self.values.remove(key) }

    pub fn iter(&self) -> impl Iterator<Item = (&str, &str)> {
        self.values.iter().map(|(key, value)| (key.as_str(), value.as_str()))
    }

    pub fn save(&self) -> io::Result<()> {
        let path = self.path.as_ref().ok_or_else(|| io::Error::new(io::ErrorKind::InvalidInput, "settings store has no file path"))?;
        if let Some(parent) = path.parent() { fs::create_dir_all(parent)?; }
        let temporary = path.with_extension("tmp");
        let mut output = String::new();
        for (key, value) in &self.values {
            output.push_str(key);
            output.push('\t');
            output.push_str(&encode(value));
            output.push('\n');
        }
        fs::write(&temporary, output)?;
        fs::rename(temporary, path)
    }
}

fn validate_key(key: &str) -> io::Result<()> {
    if key.trim().is_empty() || key.contains('\t') || key.contains('\n') || key.contains('\r') {
        return Err(io::Error::new(io::ErrorKind::InvalidInput, "invalid settings key"));
    }
    Ok(())
}

fn encode(value: &str) -> String {
    let mut result = String::new();
    for byte in value.as_bytes() {
        if byte.is_ascii_alphanumeric() || b" _-./:".contains(byte) {
            result.push(*byte as char);
        } else {
            result.push_str(&format!("%{byte:02X}"));
        }
    }
    result
}

fn decode(value: &str) -> io::Result<String> {
    let bytes = value.as_bytes();
    let mut decoded = Vec::with_capacity(bytes.len());
    let mut index = 0;
    while index < bytes.len() {
        if bytes[index] == b'%' {
            if index + 2 >= bytes.len() {
                return Err(io::Error::new(io::ErrorKind::InvalidData, "invalid settings escape"));
            }
            let hex = std::str::from_utf8(&bytes[index + 1..index + 3])
                .map_err(|_| io::Error::new(io::ErrorKind::InvalidData, "invalid settings escape"))?;
            decoded.push(u8::from_str_radix(hex, 16)
                .map_err(|_| io::Error::new(io::ErrorKind::InvalidData, "invalid settings escape"))?);
            index += 3;
        } else {
            decoded.push(bytes[index]);
            index += 1;
        }
    }
    String::from_utf8(decoded).map_err(|_| io::Error::new(io::ErrorKind::InvalidData, "settings value is not UTF-8"))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn persists_and_restores_values() {
        let path = std::env::temp_dir().join(format!("oxide-settings-{}.conf", std::process::id()));
        let mut settings = Settings { path: Some(path.clone()), values: BTreeMap::new() };
        settings.set("theme", "Midnight / Blue").unwrap();
        settings.set_bool("notifications.enabled", true).unwrap();
        settings.set_u64("display.scale", 125).unwrap();
        settings.save().unwrap();
        let loaded = Settings::open(&path).unwrap();
        assert_eq!(loaded.get("theme"), Some("Midnight / Blue"));
        assert_eq!(loaded.get_bool("notifications.enabled"), Some(true));
        assert_eq!(loaded.get_u64("display.scale"), Some(125));
        fs::remove_file(path).unwrap();
    }
}
