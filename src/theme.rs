//! Shared Rust-side theme definitions for native engine surfaces.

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

pub const RUSTIO: ThemePalette = ThemePalette { name: "Rustio", background: 0xFF0C0F13, panel: 0xFF191D22, panel_alt: 0xFF242A30, accent: 0xFFDA7736, muted: 0xFF9DA3A9, selected: 0xFF4A2D1D, border: 0xFF5C3B27 };
pub const MIDNIGHT: ThemePalette = ThemePalette { name: "Midnight", background: 0xFF0A101C, panel: 0xFF141E30, panel_alt: 0xFF1D2B40, accent: 0xFF4FA6FF, muted: 0xFF91A4BE, selected: 0xFF1E3E5B, border: 0xFF304156 };
pub const FOREST: ThemePalette = ThemePalette { name: "Forest", background: 0xFF0C1412, panel: 0xFF17241F, panel_alt: 0xFF20372D, accent: 0xFF5BBE89, muted: 0xFF96AEA0, selected: 0xFF1F4433, border: 0xFF345B45 };
pub const VIOLET: ThemePalette = ThemePalette { name: "Violet", background: 0xFF120F19, panel: 0xFF201A2B, panel_alt: 0xFF2D253B, accent: 0xFFAE87EB, muted: 0xFFA99EBB, selected: 0xFF412E57, border: 0xFF53406B };

pub const PRESETS: [ThemePalette; 4] = [RUSTIO, MIDNIGHT, FOREST, VIOLET];

pub fn by_name(name: &str) -> Option<&'static ThemePalette> {
    PRESETS.iter().find(|theme| theme.name.eq_ignore_ascii_case(name))
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn finds_theme_without_case_sensitivity() {
        assert_eq!(by_name("midnight").unwrap().accent, MIDNIGHT.accent);
        assert!(by_name("missing").is_none());
    }
}
