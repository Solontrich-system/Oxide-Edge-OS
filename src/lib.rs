//! Rust engine shared by desktop tools and Android.
#[path = "Oxidefs.rs"]
pub mod oxidefs;
pub mod system_info;
#[cfg(target_os = "android")]
mod android_jni;
