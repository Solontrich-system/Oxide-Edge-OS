# Egui Desk OS

Egui Desk OS is a Rust-first bootable operating-environment project.

The primary foundation now targets x86_64 UEFI PCs. The repository also keeps
an earlier eframe desktop prototype while the bootable system grows.

## Bootable Rust foundation

The `kernel/` folder contains the first bootable stage.

Current features:

- Home screen
- File manager that lists the EFI boot volume
- Application launcher
- Basic settings screen
- Keyboard navigation
- UEFI boot support for x86_64 PCs

This first stage is a UEFI application, not yet an independent kernel.
UEFI firmware still supplies display, keyboard, and FAT filesystem services.
The next milestones replace those services with native Rust kernel components.

## Download a bootable image

GitHub Actions builds a FAT image and EFI executable for every bootable
source update. Open the workflow and download the latest
`egui-desk-os-uefi` artifact:

https://github.com/Solontrich-system/egui-desk-os/actions/workflows/bootable.yml

## Build the UEFI application

Install the Rust UEFI target:

```sh
rustup target add x86_64-unknown-uefi
```

Build:

```sh
cargo build --manifest-path kernel/Cargo.toml --target x86_64-unknown-uefi --release
```

The EFI application appears at:

`target/x86_64-unknown-uefi/release/egui-desk-os.efi`

Copy it to a FAT32 USB drive as:

`EFI/BOOT/BOOTX64.EFI`

Boot using UEFI mode. Disable Secure Boot for this unsigned development build.

## Keyboard controls

- 1: Home
- 2: Files
- 3: Launcher
- 4: Settings
- T: Toggle the settings indicator
- H: Return home
- Q: Exit to firmware

## Earlier desktop prototype

The repository also contains an eframe desktop prototype. It includes a
workspace browser, text editor, RustDeskFS host-directory storage, and a
Rust build/run panel. This prototype is separate from the bootable UEFI stage.

## Planned kernel milestones

1. Add graphical output through UEFI GOP.
2. Add mouse and keyboard input services.
3. Add persistent file creation, editing, and deletion.
4. Add memory management and a kernel-owned heap.
5. Add a boot handoff into a standalone Rust kernel.
6. Add native storage drivers and a process model.
7. Add application packages and a richer desktop shell.

## Platform scope

The first bootable target is x86_64 UEFI hardware and QEMU.
Android ARM64 support remains a separate future target.
