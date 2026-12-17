//! Rust engine shared by desktop tools and Android.
#[path = "oxidefs.rs"]
pub mod oxidefs;
pub mod systeminfo;
pub mod theme;
pub mod filemanager;
pub mod storage;
#[cfg(target_os = "android")]
mod android_jni;
