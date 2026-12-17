//! Rust engine shared by desktop tools and Android.
#[path = "oxidefs.rs"]
pub mod oxidefs;
pub mod systeminfo;
#[cfg(target_os = "android")]
mod android_jni;
