//! Single shared Rustio palette for native and Android surfaces.

/// Product slogan shared with the Android interface through JNI.
pub const APP_SLOGAN: &str = "Beyond Limits. Built in Rust.";

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct ThemePalette {
    pub name: &'static str,
    pub background: u32,
    pub panel: u32,
    pub panel_alt: u32,
    pub accent: u32,
    pub muted: u32,
    pub selected: u32,
    pub border: u32,
}

pub const RUSTIO: ThemePalette = ThemePalette {
    name: "Rustio",
    background: 0xFF0C0F13,
    panel: 0xFF191D22,
    panel_alt: 0xFF242A30,
    accent: 0xFFDA7736,
    muted: 0xFF9DA3A9,
    selected: 0xFF4A2D1D,
    border: 0xFF5C3B27,
};

pub const PRESETS: [ThemePalette; 1] = [RUSTIO];

pub fn by_name(name: &str) -> Option<&'static ThemePalette> {
    if RUSTIO.name.eq_ignore_ascii_case(name) { Some(&RUSTIO) } else { None }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn rustio_is_the_only_theme() {
        assert_eq!(PRESETS.len(), 1);
        assert_eq!(by_name("rustio").unwrap().accent, RUSTIO.accent);
        assert!(by_name("midnight").is_none());
        assert!(by_name("forest").is_none());
        assert!(by_name("violet").is_none());
    }

    #[test]
    fn product_slogan_is_available() {
        assert_eq!(APP_SLOGAN, "Beyond Limits. Built in Rust.");
    }
}
