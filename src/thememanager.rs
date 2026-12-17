//! Persistent Rustio theme selection and preview support.
use std::{io, path::Path};
use crate::{settings::Settings, theme::{by_name, ThemePalette, RUSTIO}};

pub struct ThemeManager {
    settings: Settings,
}

impl ThemeManager {
    pub fn open(path: impl AsRef<Path>) -> io::Result<Self> {
        let mut settings = Settings::open(path)?;
        if settings.get("theme").and_then(by_name).is_none() {
            settings.set("theme", RUSTIO.name)?;
            settings.save()?;
        }
        Ok(Self { settings })
    }

    pub fn active(&self) -> &'static ThemePalette {
        self.settings.get("theme").and_then(by_name).unwrap_or(&RUSTIO)
    }

    pub fn preview(&self, name: &str) -> Option<&'static ThemePalette> {
        by_name(name)
    }

    pub fn select(&mut self, name: &str) -> io::Result<()> {
        let palette = by_name(name).ok_or_else(|| {
            io::Error::new(io::ErrorKind::InvalidInput, "Rustio is the only supported theme")
        })?;
        self.settings.set("theme", palette.name)?;
        self.settings.save()
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::fs;

    #[test]
    fn defaults_to_rustio_and_rejects_removed_themes() {
        let path = std::env::temp_dir().join(format!("oxide-theme-{}.conf", std::process::id()));
        let mut manager = ThemeManager::open(&path).unwrap();
        assert_eq!(manager.active().name, "Rustio");
        assert!(manager.preview("Rustio").is_some());
        assert!(manager.preview("Forest").is_none());
        assert!(manager.select("Midnight").is_err());
        manager.select("Rustio").unwrap();
        fs::remove_file(path).unwrap();
    }
}
