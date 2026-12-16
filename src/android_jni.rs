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
        Err(_) => return result_string(&mut env, "ERROR\tInvalid storage path".into()),
    };
    let result = storage_root(root).and_then(|storage| {
        let credentials = Credentials::admin("oxide");
        storage.list_dir("/", &credentials).map(|items| {
            items.into_iter().map(|item| {
                let kind = match item.kind { EntryKind::Directory => "DIR", EntryKind::File => "FILE" };
                format!("{}\t{}\t{}", kind, item.name, item.size)
            }).collect::<Vec<_>>().join("\n")
        }).map_err(|error| error.to_string())
    });
    result_string(&mut env, result.unwrap_or_else(|error| format!("ERROR\t{error}")))
}

#[no_mangle]
pub extern "system" fn Java_com_eguideskos_app_RustBridge_nativeCreateFile(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>, name: JString<'_>) -> jboolean {
    let root: String = match env.get_string(&root) { Ok(value) => value.into(), Err(_) => return 0 };
    let name: String = match env.get_string(&name) { Ok(value) => value.into(), Err(_) => return 0 };
    if name.trim().is_empty() || name.contains('/') || name.contains('\\') || name == "." || name == ".." { return 0; }
    let result = storage_root(root).and_then(|mut storage| {
        let credentials = Credentials::admin("oxide");
        storage.write_file(&format!("/{name}"), &[], &credentials, Permissions::from_bits(0o644))
            .map_err(|error| error.to_string())
    });
    if result.is_ok() { 1 } else { 0 }
}



fn jstring_arg(env: &mut JNIEnv<'_>, value: JString<'_>) -> Result<String, String> {
    env.get_string(&value).map(|s| s.into()).map_err(|e| e.to_string())
}

fn valid_relative_path(path: &str) -> bool {
    !path.trim().is_empty()
        && !path.starts_with('/')
        && !path.split('/').any(|part| part.is_empty() || part == "." || part == "..")
        && !path.contains('\\')
}

#[no_mangle]
pub extern "system" fn Java_com_eguideskos_app_RustBridge_nativeReadFile(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>, path: JString<'_>) -> jstring {
    let result: Result<String, String> = (|| -> Result<String, String> {
        let root = jstring_arg(&mut env, root)?;
        let path = jstring_arg(&mut env, path)?;
        if !valid_relative_path(&path) { return Err("Invalid file path".into()); }
        let storage = storage_root(root)?;
        let data = storage.read_file(&format!("/{path}"), &Credentials::admin("oxide"))
            .map_err(|e| e.to_string())?;
        String::from_utf8(data).map_err(|_| "File is not valid UTF-8 text".into())
    })();
    result_string(&mut env, result.unwrap_or_else(|e| format!("ERROR\t{e}")))
}

#[no_mangle]
pub extern "system" fn Java_com_eguideskos_app_RustBridge_nativeWriteFile(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>, path: JString<'_>, contents: JString<'_>) -> jboolean {
    let result = (|| {
        let root = jstring_arg(&mut env, root)?;
        let path = jstring_arg(&mut env, path)?;
        let contents = jstring_arg(&mut env, contents)?;
        if !valid_relative_path(&path) { return Err("Invalid file path".into()); }
        let mut storage = storage_root(root)?;
        storage.write_file(&format!("/{path}"), contents.as_bytes(), &Credentials::admin("oxide"), Permissions::from_bits(0o644))
            .map_err(|e| e.to_string())
    })();
    if result.is_ok() { 1 } else { 0 }
}

#[no_mangle]
pub extern "system" fn Java_com_eguideskos_app_RustBridge_nativeDeleteFile(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>, path: JString<'_>) -> jboolean {
    let result = (|| {
        let root = jstring_arg(&mut env, root)?;
        let path = jstring_arg(&mut env, path)?;
        if !valid_relative_path(&path) { return Err("Invalid file path".into()); }
        let mut storage = storage_root(root)?;
        storage.remove_file(&format!("/{path}"), &Credentials::admin("oxide")).map_err(|e| e.to_string())
    })();
    if result.is_ok() { 1 } else { 0 }
}

#[no_mangle]
pub extern "system" fn Java_com_eguideskos_app_RustBridge_nativeCreateDirectory(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>, path: JString<'_>) -> jboolean {
    let result = (|| {
        let root = jstring_arg(&mut env, root)?;
        let path = jstring_arg(&mut env, path)?;
        if !valid_relative_path(&path) { return Err("Invalid directory path".into()); }
        let mut storage = storage_root(root)?;
        storage.create_dir_all(&format!("/{path}"), &Credentials::admin("oxide"), Permissions::from_bits(0o755))
            .map_err(|e| e.to_string())
    })();
    if result.is_ok() { 1 } else { 0 }
}

#[no_mangle]
pub extern "system" fn Java_com_eguideskos_app_RustBridge_nativeRename(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>, source: JString<'_>, destination: JString<'_>) -> jboolean {
    let result = (|| {
        let root = jstring_arg(&mut env, root)?;
        let source = jstring_arg(&mut env, source)?;
        let destination = jstring_arg(&mut env, destination)?;
        if !valid_relative_path(&source) || !valid_relative_path(&destination) { return Err("Invalid rename path".into()); }
        let mut storage = storage_root(root)?;
        storage.rename(&format!("/{source}"), &format!("/{destination}"), &Credentials::admin("oxide"))
            .map_err(|e| e.to_string())
    })();
    if result.is_ok() { 1 } else { 0 }
}


#[no_mangle]
pub extern "system" fn Java_com_eguideskos_app_RustBridge_nativeListDirectory(mut env: JNIEnv<'_>, _class: JClass<'_>, root: JString<'_>, path: JString<'_>) -> jstring {
    let result = (|| -> Result<String, String> {
        let root = jstring_arg(&mut env, root)?;
        let path = jstring_arg(&mut env, path)?;
        if !path.is_empty() && !valid_relative_path(&path) { return Err("Invalid directory path".into()); }
        let virtual_path = if path.is_empty() { "/".to_string() } else { format!("/{path}") };
        let storage = storage_root(root)?;
        storage.list_dir(&virtual_path, &Credentials::admin("oxide")).map(|items| {
            items.into_iter().map(|item| {
                let kind = match item.kind { EntryKind::Directory => "DIR", EntryKind::File => "FILE" };
                format!("{}\\t{}\\t{}", kind, item.name, item.size)
            }).collect::<Vec<_>>().join("\\n")
        }).map_err(|e| e.to_string())
    })();
    result_string(&mut env, result.unwrap_or_else(|e| format!("ERROR\\t{e}")))
}
