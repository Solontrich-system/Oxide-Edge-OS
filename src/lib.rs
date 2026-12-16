//! Rust engine shared by desktop tools and Android.
#[path = "Oxidefs.rs"]
pub mod oxidefs;
#[cfg(target_os = "android")]
mod android_jni;
