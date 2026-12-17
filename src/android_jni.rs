use jni::{objects::{JClass, JString}, sys::{jboolean, jlong, jstring}, JNIEnv};
use std::sync::{Mutex, OnceLock};
use crate::{filemanager::FileManager, apps::{AppInfo, AppManager, AppOperation, AppState}, windowmanager::{Position, Size, WindowManager}, notifications::{NotificationCenter, NotificationLevel}};

static APP_MANAGER: OnceLock<Mutex<AppManager>> = OnceLock::new();
static WINDOW_MANAGER: OnceLock<Mutex<WindowManager>> = OnceLock::new();
static NOTIFICATION_CENTER: OnceLock<Mutex<NotificationCenter>> = OnceLock::new();

fn apps() -> &'static Mutex<AppManager> { APP_MANAGER.get_or_init(|| Mutex::new(AppManager::new())) }
fn windows() -> &'static Mutex<WindowManager> { WINDOW_MANAGER.get_or_init(|| Mutex::new(WindowManager::new())) }
fn notifications() -> &'static Mutex<NotificationCenter> { NOTIFICATION_CENTER.get_or_init(|| Mutex::new(NotificationCenter::new())) }

fn read_java_string(env: &mut JNIEnv<'_>, value: JString<'_>) -> Option<String> {
    env.get_string(&value).ok().map(Into::into)
}
fn result_string(env: &mut JNIEnv<'_>, value: String) -> jstring {
    env.new_string(value).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut())
}
fn wire_field(value: &str) -> String {
    value.replace('\\', "\\\\").replace('\t', " ").replace('\n', " ").replace('\r', " ")
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeVersion(mut env: JNIEnv<'_>, _class: JClass<'_>) -> jstring {
    result_string(&mut env, "Oxide Edge OS Rust Engine 0.6.0".into())
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeSlogan(mut env: JNIEnv<'_>, _class: JClass<'_>) -> jstring {
    result_string(&mut env, crate::theme::APP_SLOGAN.into())
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeListFiles(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>) -> jstring {
    let root = match read_java_string(&mut env, root) { Some(v) => v, None => return result_string(&mut env, "ERROR\tInvalid storage path".into()) };
    let result = FileManager::open(root).and_then(|manager| manager.list_wire(""));
    result_string(&mut env, result.unwrap_or_else(|e| format!("ERROR\t{e}")))
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeCreateFile(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>, name: JString<'_>) -> jboolean {
    let root = match read_java_string(&mut env, root) { Some(v) => v, None => return 0 };
    let name = match read_java_string(&mut env, name) { Some(v) => v, None => return 0 };
    if name.trim().is_empty() || name.contains('/') || name.contains('\\') || name == "." || name == ".." { return 0; }
    match FileManager::open(root).and_then(|manager| manager.create_file(name)) { Ok(()) => 1, Err(_) => 0 }
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeSystemInfo(
    mut env: JNIEnv<'_>, _class: JClass<'_>, device: JString<'_>, android: JString<'_>,
    sdk: JString<'_>, abi: JString<'_>, package: JString<'_>, workspace: JString<'_>,
) -> jstring {
    let device = read_java_string(&mut env, device).unwrap_or_default();
    let android = read_java_string(&mut env, android).unwrap_or_default();
    let sdk = read_java_string(&mut env, sdk).unwrap_or_default();
    let abi = read_java_string(&mut env, abi).unwrap_or_default();
    let package = read_java_string(&mut env, package).unwrap_or_default();
    let workspace = read_java_string(&mut env, workspace).unwrap_or_default();
    let info = crate::systeminfo::SystemInfo::collect(std::path::Path::new(&workspace));
    result_string(&mut env, info.to_wire(&device, &android, &sdk, &abi, &package, &workspace))
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeRegisterApp(
    mut env: JNIEnv<'_>, _class: JClass<'_>, id: JString<'_>, name: JString<'_>,
    package: JString<'_>, installed: jboolean, system_app: jboolean,
) -> jboolean {
    let id = match read_java_string(&mut env, id) { Some(v) => v, None => return 0 };
    let name = match read_java_string(&mut env, name) { Some(v) => v, None => return 0 };
    let package = read_java_string(&mut env, package).unwrap_or_default();
    // Android-installed packages never enter the native Oxide app catalog.
    if !package.is_empty() { return 0; }
    let mut app = AppInfo::new(id, name);
    app.package_name = if package.is_empty() { None } else { Some(package) };
    app.state = if installed != 0 { AppState::Installed } else { AppState::Available };
    app.system_app = system_app != 0;
    apps().lock().map_err(|_| ()).and_then(|mut manager| manager.register(app).map_err(|_| ())).map(|_| 1).unwrap_or(0)
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeRequestAppOperation(
    mut env: JNIEnv<'_>, _class: JClass<'_>, id: JString<'_>, operation: JString<'_>,
) -> jboolean {
    let id = match read_java_string(&mut env, id) { Some(v) => v, None => return 0 };
    let operation = match read_java_string(&mut env, operation).as_deref() {
        Some("install") => AppOperation::Install, Some("launch") => AppOperation::Launch,
        Some("stop") => AppOperation::Stop, Some("disable") => AppOperation::Disable,
        Some("enable") => AppOperation::Enable, Some("uninstall") => AppOperation::Uninstall,
        _ => return 0,
    };
    apps().lock().map(|mut manager| manager.request(&id, operation).is_ok()).unwrap_or(false) as jboolean
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeListApps(mut env: JNIEnv<'_>, _class: JClass<'_>) -> jstring {
    let output = apps().lock().map(|manager| manager.list().into_iter().map(|app| format!("{}\t{}\t{}\t{}", wire_field(&app.id), wire_field(&app.name), app.state.as_str(), wire_field(app.package_name.as_deref().unwrap_or("")))).collect::<Vec<_>>().join("\n")).unwrap_or_default();
    result_string(&mut env, output)
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeLoadSettings(mut env: JNIEnv<'_>, _class: JClass<'_>, path: JString<'_>) -> jstring {
    let path = match read_java_string(&mut env, path) { Some(v) => v, None => return result_string(&mut env, String::new()) };
    let output = crate::settings::Settings::open(path).map(|settings| settings.iter().map(|(k,v)| format!("{}\t{}", wire_field(k), wire_field(v))).collect::<Vec<_>>().join("\n")).unwrap_or_default();
    result_string(&mut env, output)
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeSetSetting(
    mut env: JNIEnv<'_>, _class: JClass<'_>, path: JString<'_>, key: JString<'_>, value: JString<'_>,
) -> jboolean {
    let path = match read_java_string(&mut env, path) { Some(v) => v, None => return 0 };
    let key = match read_java_string(&mut env, key) { Some(v) => v, None => return 0 };
    let value = match read_java_string(&mut env, value) { Some(v) => v, None => return 0 };
    let result = crate::settings::Settings::open(path).and_then(|mut settings| { settings.set(key, value)?; settings.save() });
    result.is_ok() as jboolean
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeSetTheme(
    mut env: JNIEnv<'_>, _class: JClass<'_>, path: JString<'_>, name: JString<'_>,
) -> jboolean {
    let path = match read_java_string(&mut env, path) { Some(v) => v, None => return 0 };
    let name = match read_java_string(&mut env, name) { Some(v) => v, None => return 0 };
    crate::thememanager::ThemeManager::open(path)
        .and_then(|mut manager| manager.select(&name))
        .is_ok() as jboolean
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeOpenWindow(
    mut env: JNIEnv<'_>, _class: JClass<'_>, id: JString<'_>, title: JString<'_>,
    x: i32, y: i32, width: i32, height: i32,
) -> jboolean {
    let id = match read_java_string(&mut env, id) { Some(v) => v, None => return 0 };
    let title = match read_java_string(&mut env, title) { Some(v) => v, None => return 0 };
    if width <= 0 || height <= 0 { return 0; }
    let is_shell = id.eq_ignore_ascii_case("shell");
    if is_shell {
        let Ok(mut catalog) = apps().lock() else { return 0; };
        let Some(shell) = catalog.get("shell") else { return 0; };
        match shell.state {
            AppState::Installed | AppState::Stopped => {
                if catalog.request("shell", AppOperation::Launch).is_err() { return 0; }
            }
            AppState::Running => {}
            _ => return 0,
        }
    }
    let opened = windows().lock()
        .map(|mut manager| manager.open(id.clone(), title, Position { x, y }, Size { width: width as u32, height: height as u32 }).is_ok())
        .unwrap_or(false);
    if !opened && is_shell {
        if let Ok(mut catalog) = apps().lock() {
            let _ = catalog.request("shell", AppOperation::Stop);
        }
    }
    opened as jboolean
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeWindowAction(
    mut env: JNIEnv<'_>, _class: JClass<'_>, id: JString<'_>, action: JString<'_>, width: i32, height: i32,
) -> jboolean {
    let id = match read_java_string(&mut env, id) { Some(v) => v, None => return 0 };
    let action = match read_java_string(&mut env, action) { Some(v) => v, None => return 0 };
    let Ok(mut manager) = windows().lock() else { return 0 };
    let is_shell = id.eq_ignore_ascii_case("shell");
    let result = match action.as_str() {
        "focus" => manager.focus(&id),
        "minimize" => manager.minimize(&id),
        "maximize" if width > 0 && height > 0 => manager.maximize(&id, Size { width: width as u32, height: height as u32 }),
        "restore" => manager.restore(&id),
        "close" => manager.close(&id).map(|_| ()),
        _ => return 0,
    };
    let succeeded = result.is_ok();
    drop(manager);
    if succeeded && is_shell && action == "close" {
        if let Ok(mut catalog) = apps().lock() {
            if catalog.get("shell").is_some_and(|app| app.state == AppState::Running) {
                let _ = catalog.request("shell", AppOperation::Stop);
            }
        }
    }
    succeeded as jboolean
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeListWindows(mut env: JNIEnv<'_>, _class: JClass<'_>) -> jstring {
    let output = windows().lock().map(|manager| manager.list().iter().map(|w| format!("{}\t{}\t{}\t{}\t{}\t{}", wire_field(&w.id), wire_field(&w.title), w.position.x, w.position.y, w.size.width, w.size.height)).collect::<Vec<_>>().join("\n")).unwrap_or_default();
    result_string(&mut env, output)
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativePushNotification(
    mut env: JNIEnv<'_>, _class: JClass<'_>, title: JString<'_>, message: JString<'_>, level: JString<'_>,
) -> jlong {
    let title = match read_java_string(&mut env, title) { Some(v) => v, None => return -1 };
    let message = read_java_string(&mut env, message).unwrap_or_default();
    let level = match read_java_string(&mut env, level).as_deref() {
        Some("success") => NotificationLevel::Success, Some("warning") => NotificationLevel::Warning,
        Some("error") => NotificationLevel::Error, _ => NotificationLevel::Info,
    };
    notifications().lock().map(|mut center| center.push(title, message, level).map(|id| id as jlong).unwrap_or(-1)).unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeListNotifications(mut env: JNIEnv<'_>, _class: JClass<'_>) -> jstring {
    let output = notifications().lock().map(|center| center.list().map(|n| format!("{}\t{}\t{}\t{}\t{}\t{}", n.id, wire_field(&n.title), wire_field(&n.message), n.level.as_str(), n.created_at, n.read)).collect::<Vec<_>>().join("\n")).unwrap_or_default();
    result_string(&mut env, output)
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeMarkNotificationRead(_env: JNIEnv<'_>, _class: JClass<'_>, id: jlong) -> jboolean {
    notifications().lock().map(|mut center| center.mark_read(id as u64).is_ok()).unwrap_or(false) as jboolean
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeDismissNotification(_env: JNIEnv<'_>, _class: JClass<'_>, id: jlong) -> jboolean {
    notifications().lock().map(|mut center| center.dismiss(id as u64).is_ok()).unwrap_or(false) as jboolean
}


/// Validate a local WASM module without executing untrusted package code.
#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeValidateWasm(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    path: JString<'_>,
) -> jstring {
    let path = match read_java_string(&mut env, path) {
        Some(value) => value,
        None => return result_string(&mut env, "ERROR\tInvalid WASM path".into()),
    };
    let result = crate::wasm_runtime::WasmRuntime::default().validate_file(&path);
    let output = match result {
        Ok(()) => "OK\tWASM module validated successfully".to_string(),
        Err(error) => format!("ERROR\t{}", wire_field(&error)),
    };
    result_string(&mut env, output)
}


/// Calculate a publisher fingerprint before the user trusts the key.
#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativePublisherFingerprint(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    public_key_hex: JString<'_>,
) -> jstring {
    let encoded = match read_java_string(&mut env, public_key_hex) {
        Some(value) => value,
        None => return result_string(&mut env, "ERROR\tInvalid publisher key".into()),
    };
    let output = crate::wasm_runtime::decode_public_key_hex(&encoded)
        .map(|key| format!("OK\t{}", crate::wasm_runtime::fingerprint_public_key(&key)))
        .unwrap_or_else(|error| format!("ERROR\t{}", wire_field(&error)));
    result_string(&mut env, output)
}

/// Trust a publisher only after the UI confirms the displayed fingerprint.
#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeTrustPublisher(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    path: JString<'_>,
    public_key_hex: JString<'_>,
    expected_fingerprint: JString<'_>,
) -> jstring {
    let path = match read_java_string(&mut env, path) {
        Some(value) => value,
        None => return result_string(&mut env, "ERROR\tInvalid trust store path".into()),
    };
    let encoded = match read_java_string(&mut env, public_key_hex) {
        Some(value) => value,
        None => return result_string(&mut env, "ERROR\tInvalid publisher key".into()),
    };
    let expected = match read_java_string(&mut env, expected_fingerprint) {
        Some(value) => value,
        None => return result_string(&mut env, "ERROR\tMissing fingerprint confirmation".into()),
    };
    let result = (|| -> Result<String, String> {
        let public_key = crate::wasm_runtime::decode_public_key_hex(&encoded)?;
        let mut store = crate::wasm_runtime::PublisherTrustStore::load(&path)?;
        let fingerprint = store.trust_publisher(public_key)?;
        if fingerprint != expected {
            return Err("Fingerprint confirmation does not match this public key".into());
        }
        store.save(&path)?;
        Ok(fingerprint)
    })();
    let output = result
        .map(|fingerprint| format!("OK\t{fingerprint}"))
        .unwrap_or_else(|error| format!("ERROR\t{}", wire_field(&error)));
    result_string(&mut env, output)
}

/// List trusted publisher fingerprints without exposing private signing material.
#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeListTrustedPublishers(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    path: JString<'_>,
) -> jstring {
    let path = match read_java_string(&mut env, path) {
        Some(value) => value,
        None => return result_string(&mut env, String::new()),
    };
    let output = crate::wasm_runtime::PublisherTrustStore::load(&path)
        .map(|store| store.list_fingerprints().join("\n"))
        .unwrap_or_default();
    result_string(&mut env, output)
}

/// Revoke a trusted publisher and persist the updated public-key store.
#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeRevokePublisher(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    path: JString<'_>,
    fingerprint: JString<'_>,
) -> jboolean {
    let path = match read_java_string(&mut env, path) { Some(value) => value, None => return 0 };
    let fingerprint = match read_java_string(&mut env, fingerprint) { Some(value) => value, None => return 0 };
    let result = crate::wasm_runtime::PublisherTrustStore::load(&path)
        .and_then(|mut store| {
            if !store.revoke_publisher(&fingerprint) {
                return Err("Publisher fingerprint is not trusted".into());
            }
            store.save(&path)
        });
    result.is_ok() as jboolean
}


/// Inspect package metadata and requested permissions without installing it.
#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeInspectOxidePackage(
    mut env: JNIEnv<'_>, _class: JClass<'_>, source: JString<'_>,
) -> jstring {
    let source = match read_java_string(&mut env, source) {
        Some(value) => value,
        None => return result_string(&mut env, "ERROR\\tInvalid package path".into()),
    };
    let result = crate::oxide_package::preview_package_directory(
        source,
        &crate::wasm_runtime::WasmRuntime::default(),
    );
    let output = match result {
        Ok(package) => format!(
            "OK\\t{}\\t{}\\t{}\\t{}",
            wire_field(&package.id),
            wire_field(&package.name),
            wire_field(&package.version),
            package.requested_permissions.join(",")
        ),
        Err(error) => format!("ERROR\\t{}", wire_field(&error)),
    };
    result_string(&mut env, output)
}

/// Install only after the Android permission dialog supplies explicit grants.
#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeInstallOxidePackage(
    mut env: JNIEnv<'_>, _class: JClass<'_>,
    source: JString<'_>, apps_dir: JString<'_>, trust_path: JString<'_>, approvals: JString<'_>,
) -> jstring {
    let source = match read_java_string(&mut env, source) { Some(v) => v, None => return result_string(&mut env, "ERROR\\tInvalid source path".into()) };
    let apps_dir = match read_java_string(&mut env, apps_dir) { Some(v) => v, None => return result_string(&mut env, "ERROR\\tInvalid apps path".into()) };
    let trust_path = match read_java_string(&mut env, trust_path) { Some(v) => v, None => return result_string(&mut env, "ERROR\\tInvalid trust path".into()) };
    let approvals = read_java_string(&mut env, approvals).unwrap_or_default();
    let result = (|| -> Result<crate::oxide_package::InstalledPackage, String> {
        use std::collections::BTreeSet;
        let mut approved = BTreeSet::new();
        for name in approvals.split(',').filter(|name| !name.is_empty()) {
            let permission = match name {
                "files_read" => crate::wasm_runtime::Permission::FilesRead,
                "files_write" => crate::wasm_runtime::Permission::FilesWrite,
                "network" => crate::wasm_runtime::Permission::Network,
                "clipboard" => crate::wasm_runtime::Permission::Clipboard,
                "notifications" => crate::wasm_runtime::Permission::Notifications,
                _ => return Err(format!("Unknown permission approval: {name}")),
            };
            approved.insert(permission);
        }
        let trust = crate::wasm_runtime::PublisherTrustStore::load(&trust_path)?;
        crate::oxide_package::install_package_directory(
            source, apps_dir, &trust, &approved, &crate::wasm_runtime::WasmRuntime::default()
        )
    })();
    let output = match result {
        Ok(package) => format!("OK\\t{}\\t{}", wire_field(&package.id), package.publisher_fingerprint),
        Err(error) => format!("ERROR\\t{}", wire_field(&error)),
    };
    result_string(&mut env, output)
}
