# Oxide Edge OS bootable foundation

This folder contains the first bootable Rust build.

## Current stage

The first target is x86_64 UEFI firmware. The program builds as a native
UEFI executable and boots from the standard removable-media path:

`EFI/BOOT/BOOTX64.EFI`

The first shell includes:

- Home screen
- File manager listing the EFI boot volume
- Application launcher
- Basic settings screen
- Keyboard navigation

This is an early UEFI shell, not yet a standalone kernel. UEFI still provides
the display, keyboard, and FAT filesystem services. The next stages replace
those firmware services with Oxide Edge OS drivers and kernel services.

## Build

Install the Rust target, then build:

```sh
rustup target add x86_64-unknown-uefi
cargo build --manifest-path kernel/Cargo.toml --target x86_64-unknown-uefi --release
```

The EFI executable appears at:

`target/x86_64-unknown-uefi/release/egui-desk-os.efi`

## Boot

Copy the executable to a FAT32 USB drive:

`EFI/BOOT/BOOTX64.EFI`

Boot the computer using UEFI mode. Disable Secure Boot for this unsigned
development build.

## Keys

- 1: Home
- 2: Files
- 3: Launcher
- 4: Settings
- T: Toggle the settings indicator
- H: Return home
- Q: Exit to firmware

## Current limits

The file manager reads the boot volume only. It does not yet write files.
The interface uses UEFI text output. Graphical GOP rendering comes next.
This build targets x86_64 UEFI PCs, not Android ARM64 devices.
