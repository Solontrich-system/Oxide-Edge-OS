//! Rust engine shared by desktop tools and Android.
pub mod rustdeskfs;
#[cfg(target_os = "android")]
mod android_jni;
