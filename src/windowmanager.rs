//! Desktop window registry, focus order, and window state transitions.
use std::io;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct Position { pub x: i32, pub y: i32 }

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct Size { pub width: u32, pub height: u32 }

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum WindowState { Normal, Minimized, Maximized }

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Window {
    pub id: String,
    pub title: String,
    pub position: Position,
    pub size: Size,
    pub state: WindowState,
    pub focused: bool,
    pub visible: bool,
    restore_position: Position,
    restore_size: Size,
}

#[derive(Debug, Default, Clone)]
pub struct WindowManager {
    windows: Vec<Window>,
    focused: Option<String>,
    next_z: u64,
    z_order: Vec<String>,
}

impl WindowManager {
    pub fn new() -> Self { Self::default() }

    pub fn open(&mut self, id: impl Into<String>, title: impl Into<String>, position: Position, size: Size) -> io::Result<()> {
        let id = id.into();
        if id.trim().is_empty() || id.contains('/') || id.contains('\\') {
            return Err(io::Error::new(io::ErrorKind::InvalidInput, "invalid window identifier"));
        }
        if size.width == 0 || size.height == 0 {
            return Err(io::Error::new(io::ErrorKind::InvalidInput, "window dimensions must be positive"));
        }
        if self.windows.iter().any(|window| window.id == id) {
            return Err(io::Error::new(io::ErrorKind::AlreadyExists, "window is already open"));
        }
        self.windows.push(Window {
            id: id.clone(), title: title.into(), position, size, state: WindowState::Normal,
            focused: false, visible: true, restore_position: position, restore_size: size,
        });
        self.focus(&id)?;
        Ok(())
    }

    pub fn list(&self) -> &[Window] { &self.windows }

    pub fn get(&self, id: &str) -> Option<&Window> { self.windows.iter().find(|window| window.id == id) }

    pub fn focused(&self) -> Option<&Window> {
        self.focused.as_deref().and_then(|id| self.get(id))
    }

    pub fn focus(&mut self, id: &str) -> io::Result<()> {
        let index = self.windows.iter().position(|window| window.id == id)
            .ok_or_else(|| io::Error::new(io::ErrorKind::NotFound, "window is not open"))?;
        if !self.windows[index].visible || self.windows[index].state == WindowState::Minimized {
            return Err(io::Error::new(io::ErrorKind::InvalidInput, "minimized window cannot receive focus"));
        }
        for window in &mut self.windows { window.focused = false; }
        self.windows[index].focused = true;
        self.focused = Some(id.to_string());
        self.z_order.retain(|item| item != id);
        self.z_order.push(id.to_string());
        self.next_z = self.next_z.saturating_add(1);
        Ok(())
    }

    pub fn move_to(&mut self, id: &str, position: Position) -> io::Result<()> {
        let window = self.find_mut(id)?;
        if window.state == WindowState::Normal {
            window.position = position;
            window.restore_position = position;
        }
        Ok(())
    }

    pub fn resize(&mut self, id: &str, size: Size) -> io::Result<()> {
        if size.width == 0 || size.height == 0 {
            return Err(io::Error::new(io::ErrorKind::InvalidInput, "window dimensions must be positive"));
        }
        let window = self.find_mut(id)?;
        if window.state == WindowState::Normal {
            window.size = size;
            window.restore_size = size;
        }
        Ok(())
    }

    pub fn maximize(&mut self, id: &str, screen: Size) -> io::Result<()> {
        if screen.width == 0 || screen.height == 0 {
            return Err(io::Error::new(io::ErrorKind::InvalidInput, "screen dimensions must be positive"));
        }
        let window = self.find_mut(id)?;
        if window.state == WindowState::Normal {
            window.restore_position = window.position;
            window.restore_size = window.size;
        }
        window.position = Position { x: 0, y: 0 };
        window.size = screen;
        window.state = WindowState::Maximized;
        window.visible = true;
        self.focus(id)
    }

    pub fn minimize(&mut self, id: &str) -> io::Result<()> {
        let window = self.find_mut(id)?;
        window.state = WindowState::Minimized;
        window.visible = false;
        window.focused = false;
        if self.focused.as_deref() == Some(id) { self.focused = None; }
        self.focus_next();
        Ok(())
    }

    pub fn restore(&mut self, id: &str) -> io::Result<()> {
        let window = self.find_mut(id)?;
        if window.state == WindowState::Maximized {
            window.position = window.restore_position;
            window.size = window.restore_size;
        }
        window.state = WindowState::Normal;
        window.visible = true;
        self.focus(id)
    }

    pub fn close(&mut self, id: &str) -> io::Result<Window> {
        let index = self.windows.iter().position(|window| window.id == id)
            .ok_or_else(|| io::Error::new(io::ErrorKind::NotFound, "window is not open"))?;
        let removed = self.windows.remove(index);
        self.z_order.retain(|item| item != id);
        if self.focused.as_deref() == Some(id) { self.focused = None; self.focus_next(); }
        Ok(removed)
    }

    fn find_mut(&mut self, id: &str) -> io::Result<&mut Window> {
        self.windows.iter_mut().find(|window| window.id == id)
            .ok_or_else(|| io::Error::new(io::ErrorKind::NotFound, "window is not open"))
    }

    fn focus_next(&mut self) {
        let candidate = self.z_order.iter().rev().find(|id| {
            self.windows.iter().any(|window| window.id == **id && window.visible)
        }).cloned();
        if let Some(id) = candidate { let _ = self.focus(&id); }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn size(width: u32, height: u32) -> Size { Size { width, height } }

    #[test]
    fn tracks_focus_minimize_restore_and_close() {
        let mut manager = WindowManager::new();
        manager.open("files", "Files", Position { x: 10, y: 10 }, size(640, 480)).unwrap();
        manager.open("settings", "Settings", Position { x: 20, y: 20 }, size(400, 300)).unwrap();
        assert_eq!(manager.focused().unwrap().id, "settings");
        manager.minimize("settings").unwrap();
        assert_eq!(manager.focused().unwrap().id, "files");
        manager.restore("settings").unwrap();
        assert_eq!(manager.focused().unwrap().id, "settings");
        manager.close("settings").unwrap();
        assert_eq!(manager.focused().unwrap().id, "files");
    }

    #[test]
    fn restores_maximized_geometry() {
        let mut manager = WindowManager::new();
        manager.open("terminal", "Terminal", Position { x: 5, y: 7 }, size(500, 300)).unwrap();
        manager.maximize("terminal", size(1080, 1920)).unwrap();
        manager.restore("terminal").unwrap();
        assert_eq!(manager.get("terminal").unwrap().size, size(500, 300));
    }
}
