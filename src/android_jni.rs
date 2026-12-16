use jni::{objects::{JClass, JString}, sys::{jboolean, jstring}, JNIEnv};
use cogfs::{CogFs, Credentials, EntryKind, Permissions};
use std::path::PathBuf;

fn result_string(env: &mut JNIEnv<'_>, value: String) -> jstring {
    env.new_string(value).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut())
}

fn storage_root(value: String) -> Result<CogFs, String> {
    CogFs::open(PathBuf::from(value)).map_err(|error| error.to_string())
}

#[no_mangle]
pub extern "system" fn Java_com_eguideskos_app_RustBridge_nativeVersion(mut env: JNIEnv<'_>, _class: JClass<'_>) -> jstring {
    result_string(&mut env, "Oxide Edge OS Rust Engine 0.6.0 | CogFS".into())
}

#[no_mangle]
pub extern "system" fn Java_com_eguideskos_app_RustBridge_nativeListFiles(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>) -> jstring {
    let root: String = match env.get_string(&root) {
        Ok(value) => value.into(),
        Err(_) => return result_string(&mut env, "ERROR\\tInvalid storage path".into()),
    };
    let result = storage_root(root).and_then(|storage| {
        let credentials = Credentials::admin("oxide");
        storage.list_dir("/", &credentials).map(|items| {
            items.into_iter().map(|item| {
                let kind = match item.kind { EntryKind::Directory => "DIR", EntryKind::File => "FILE" };
                format!("{}\\t{}\\t{}", kind, item.name, item.size)
            }).collect::<Vec<_>>().join("\\n")
        }).map_err(|error| error.to_string())
    });
    result_string(&mut env, result.unwrap_or_else(|error| format!("ERROR\\t{error}")))
}

#[no_mangle]
pub extern "system" fn Java_com_eguideskos_app_RustBridge_nativeCreateFile(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>, name: JString<'_>) -> jboolean {
    let root: String = match env.get_string(&root) { Ok(value) => value.into(), Err(_) => return 0 };
    let name: String = match env.get_string(&name) { Ok(value) => value.into(), Err(_) => return 0 };
    if name.trim().is_empty() || name.contains('/') || name.contains('\\\\') || name == "." || name == ".." { return 0; }
    let result = storage_root(root).and_then(|mut storage| {
        let credentials = Credentials::admin("oxide");
        storage.write_file(&format!("/{name}"), &[], &credentials, Permissions::from_bits(0o644))
            .map_err(|error| error.to_string())
    });
    if result.is_ok() { 1 } else { 0 }
}
