//! Application catalog and lifecycle request management.
//!
//! Platform launch, install, and uninstall operations are performed by the
//! Android shell. This module tracks app metadata and requested operations.

use std::collections::BTreeMap;
use std::io;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum AppState {
    Available,
    Installed,
    Running,
    Stopped,
    Disabled,
}

impl AppState {
    pub fn as_str(self) -> &'static str {
        match self {
            Self::Available => "available",
            Self::Installed => "installed",
            Self::Running => "running",
            Self::Stopped => "stopped",
            Self::Disabled => "disabled",
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct AppInfo {
    pub id: String,
    pub name: String,
    pub version: String,
    pub description: String,
    pub package_name: Option<String>,
    pub state: AppState,
    pub system_app: bool,
}

impl AppInfo {
    pub fn new(id: impl Into<String>, name: impl Into<String>) -> Self {
        Self {
            id: id.into(),
            name: name.into(),
            version: String::new(),
            description: String::new(),
            package_name: None,
            state: AppState::Available,
            system_app: false,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum AppOperation {
    Install,
    Launch,
    Stop,
    Disable,
    Enable,
    Uninstall,
}

impl AppOperation {
    pub fn as_str(self) -> &'static str {
        match self {
            Self::Install => "install",
            Self::Launch => "launch",
            Self::Stop => "stop",
            Self::Disable => "disable",
            Self::Enable => "enable",
            Self::Uninstall => "uninstall",
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct AppRequest {
    pub app_id: String,
    pub operation: AppOperation,
}

#[derive(Debug, Clone)]
pub struct AppManager {
    apps: BTreeMap<String, AppInfo>,
    pending: Vec<AppRequest>,
}

impl Default for AppManager {
    fn default() -> Self {
        let mut apps = BTreeMap::new();
        let mut shell = AppInfo::new("shell", "Shell");
        shell.description = "Native Rust command workspace".into();
        shell.state = AppState::Installed;
        shell.system_app = true;
        apps.insert(shell.id.clone(), shell);

        let mut sandbox = AppInfo::new("sandbox", "Oxide Sandbox");
        sandbox.description = "Manage isolated WASM application storage and security".into();
        sandbox.state = AppState::Installed;
        sandbox.system_app = true;
        apps.insert(sandbox.id.clone(), sandbox);

        Self { apps, pending: Vec::new() }
    }
}

impl AppManager {
    pub fn new() -> Self { Self::default() }

    pub fn register(&mut self, app: AppInfo) -> io::Result<()> {
        validate_id(&app.id)?;
        if app.name.trim().is_empty() {
            return Err(io::Error::new(io::ErrorKind::InvalidInput, "app name cannot be empty"));
        }
        if app.package_name.is_some() {
            return Err(io::Error::new(
                io::ErrorKind::PermissionDenied,
                "Android package apps are not part of the Oxide application catalog",
            ));
        }
        if self.apps.contains_key(&app.id) {
            return Err(io::Error::new(io::ErrorKind::AlreadyExists, "native app identifier is already registered"));
        }
        self.apps.insert(app.id.clone(), app);
        Ok(())
    }

    pub fn get(&self, id: &str) -> Option<&AppInfo> { self.apps.get(id) }

    /// Lists native Oxide applications only. Android package apps are excluded.
    pub fn list(&self) -> Vec<&AppInfo> {
        self.apps.values().filter(|app| app.package_name.is_none()).collect()
    }

    pub fn remove(&mut self, id: &str) -> io::Result<AppInfo> {
        self.apps.remove(id).ok_or_else(|| io::Error::new(io::ErrorKind::NotFound, "app is not registered"))
    }

    pub fn request(&mut self, id: &str, operation: AppOperation) -> io::Result<()> {
        let app = self.apps.get_mut(id).ok_or_else(|| io::Error::new(io::ErrorKind::NotFound, "app is not registered"))?;
        match operation {
            AppOperation::Install if app.state != AppState::Available =>
                return Err(io::Error::new(io::ErrorKind::InvalidInput, "app is not available for installation")),
            AppOperation::Launch if !matches!(app.state, AppState::Installed | AppState::Stopped) =>
                return Err(io::Error::new(io::ErrorKind::InvalidInput, "app must be installed and enabled before launch")),
            AppOperation::Stop if app.state != AppState::Running =>
                return Err(io::Error::new(io::ErrorKind::InvalidInput, "app is not running")),
            AppOperation::Disable if app.system_app =>
                return Err(io::Error::new(io::ErrorKind::PermissionDenied, "system apps cannot be disabled through this manager")),
            AppOperation::Uninstall if app.system_app =>
                return Err(io::Error::new(io::ErrorKind::PermissionDenied, "system apps cannot be uninstalled through this manager")),
            AppOperation::Uninstall if app.state == AppState::Available =>
                return Err(io::Error::new(io::ErrorKind::InvalidInput, "app is not installed")),
            _ => {}
        }
        match operation {
            AppOperation::Install => app.state = AppState::Installed,
            AppOperation::Launch => app.state = AppState::Running,
            AppOperation::Stop => app.state = AppState::Stopped,
            AppOperation::Disable => app.state = AppState::Disabled,
            AppOperation::Enable => {
                if app.state != AppState::Disabled {
                    return Err(io::Error::new(io::ErrorKind::InvalidInput, "app is not disabled"));
                }
                app.state = AppState::Installed;
            }
            AppOperation::Uninstall => app.state = AppState::Available,
        }
        self.pending.push(AppRequest { app_id: id.to_string(), operation });
        Ok(())
    }

    pub fn drain_requests(&mut self) -> Vec<AppRequest> {
        std::mem::take(&mut self.pending)
    }
}

fn validate_id(id: &str) -> io::Result<()> {
    if id.trim().is_empty() || id.contains('/') || id.contains('\\') || id == "." || id == ".." {
        return Err(io::Error::new(io::ErrorKind::InvalidInput, "invalid app identifier"));
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn tracks_app_lifecycle_and_requests() {
        let mut manager = AppManager::new();
        manager.register(AppInfo::new("notes", "Notes")).unwrap();
        manager.request("notes", AppOperation::Install).unwrap();
        manager.request("notes", AppOperation::Launch).unwrap();
        assert_eq!(manager.get("notes").unwrap().state, AppState::Running);
        assert_eq!(manager.drain_requests().len(), 2);
    }

    #[test]
    fn shell_is_the_protected_builtin_application() {
        let manager = AppManager::new();
        let shell = manager.get("shell").unwrap();
        assert_eq!(shell.name, "Shell");
        assert_eq!(shell.state, AppState::Installed);
        assert!(shell.system_app);
        assert!(shell.package_name.is_none());
        assert_eq!(manager.list().len(), 2);
    }

    #[test]
    fn sandbox_is_a_protected_builtin_application() {
        let manager = AppManager::new();
        let sandbox = manager.get("sandbox").unwrap();
        assert_eq!(sandbox.name, "Oxide Sandbox");
        assert_eq!(sandbox.state, AppState::Installed);
        assert!(sandbox.system_app);
        assert!(sandbox.package_name.is_none());
    }

    #[test]
    fn rejects_android_package_apps() {
        let mut manager = AppManager::new();
        let mut android_app = AppInfo::new("com.example.notes", "Notes");
        android_app.package_name = Some("com.example.notes".into());
        assert_eq!(
            manager.register(android_app).unwrap_err().kind(),
            io::ErrorKind::PermissionDenied
        );
        assert_eq!(manager.list().len(), 2);
    }

    #[test]
    fn protects_system_apps() {
        let mut manager = AppManager::new();
        let mut app = AppInfo::new("settings", "Settings");
        app.system_app = true;
        app.state = AppState::Installed;
        manager.register(app).unwrap();
        assert_eq!(manager.request("settings", AppOperation::Uninstall).unwrap_err().kind(), io::ErrorKind::PermissionDenied);
    }
}
