use jni::{objects::{JClass, JString}, sys::{jboolean, jstring}, JNIEnv};
use crate::filemanager::FileManager;

fn result_string(env: &mut JNIEnv<'_>, value: String) -> jstring {
    env.new_string(value).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeVersion(mut env: JNIEnv<'_>, _class: JClass<'_>) -> jstring {
    result_string(&mut env, "Oxide Edge OS Rust Engine 0.6.0".into())
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeListFiles(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>) -> jstring {
    let root: String = match env.get_string(&root) { Ok(v) => v.into(), Err(_) => return result_string(&mut env, "ERROR\tInvalid storage path".into()) };
    let result = FileManager::open(root).and_then(|manager| manager.list_wire(""));
    result_string(&mut env, result.unwrap_or_else(|e| format!("ERROR\t{e}")))
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeCreateFile(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>, name: JString<'_>) -> jboolean {
    let root: String = match env.get_string(&root) { Ok(v) => v.into(), Err(_) => return 0 };
    let name: String = match env.get_string(&name) { Ok(v) => v.into(), Err(_) => return 0 };
    if name.trim().is_empty() || name.contains('/') || name.contains('\\') || name == "." || name == ".." { return 0; }
    match FileManager::open(root).and_then(|manager| manager.create_file(name)) { Ok(()) => 1, Err(_) => 0 }
}

#[no_mangle]
pub extern "system" fn Java_com_oxideedgeos_app_RustBridge_nativeSystemInfo(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    device: JString<'_>,
    android: JString<'_>,
    sdk: JString<'_>,
    abi: JString<'_>,
    package: JString<'_>,
    workspace: JString<'_>,
) -> jstring {
    let read = |env: &mut JNIEnv<'_>, value: JString<'_>| -> String {
        env.get_string(&value).map(|v| v.into()).unwrap_or_default()
    };
    let device = read(&mut env, device);
    let android = read(&mut env, android);
    let sdk = read(&mut env, sdk);
    let abi = read(&mut env, abi);
    let package = read(&mut env, package);
    let workspace = read(&mut env, workspace);
    let info = crate::systeminfo::SystemInfo::collect(std::path::Path::new(&workspace));
    result_string(&mut env, info.to_wire(&device, &android, &sdk, &abi, &package, &workspace))
}
