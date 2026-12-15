use jni::{objects::{JClass, JString}, sys::{jboolean, jstring}, JNIEnv};
use std::path::PathBuf;
use crate::rustdeskfs::RustDeskFs;

fn result_string(env: &mut JNIEnv<'_>, value: String) -> jstring {
    env.new_string(value).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_eguideskos_app_RustBridge_nativeVersion(mut env: JNIEnv<'_>, _class: JClass<'_>) -> jstring {
    result_string(&mut env, "Oxide Edge OS Rust Engine 0.5.0".into())
}

#[no_mangle]
pub extern "system" fn Java_com_eguideskos_app_RustBridge_nativeListFiles(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>) -> jstring {
    let root: String = match env.get_string(&root) { Ok(v) => v.into(), Err(_) => return result_string(&mut env, "ERROR\tInvalid storage path".into()) };
    let result = RustDeskFs::open(PathBuf::from(root)).and_then(|storage| storage.list("").map(|items| {
        items.into_iter().map(|item| {
            let name = item.path.file_name().unwrap_or_default().to_string_lossy();
            format!("{}\t{}\t{}", if item.is_dir { "DIR" } else { "FILE" }, name, item.size)
        }).collect::<Vec<_>>().join("\n")
    }));
    result_string(&mut env, result.unwrap_or_else(|e| format!("ERROR\t{e}")))
}

#[no_mangle]
pub extern "system" fn Java_com_eguideskos_app_RustBridge_nativeCreateFile(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>, name: JString<'_>) -> jboolean {
    let root: String = match env.get_string(&root) { Ok(v) => v.into(), Err(_) => return 0 };
    let name: String = match env.get_string(&name) { Ok(v) => v.into(), Err(_) => return 0 };
    if name.trim().is_empty() || name.contains('/') || name.contains('\\') || name == "." || name == ".." { return 0; }
    match RustDeskFs::open(root).and_then(|storage| storage.create_file(name)) { Ok(()) => 1, Err(_) => 0 }
}
