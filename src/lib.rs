//! Rust engine shared by desktop tools and Android.
#[path = "oxidefs.rs"]
pub mod oxidefs;
pub mod oxide_core;
pub mod systeminfo;
pub mod theme;
pub mod thememanager;
pub mod filemanager;
pub mod storage;
pub mod apps;
pub mod settings;
pub mod windowmanager;
pub mod notifications;
pub mod wasm_runtime;
pub mod oxide_package;
#[cfg(target_os = "android")]
mod android_jni;
