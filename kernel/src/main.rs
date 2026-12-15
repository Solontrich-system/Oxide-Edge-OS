#![no_main]
#![no_std]

use uefi::prelude::*;
use uefi::proto::console::text::Key;
use uefi::{boot, fs::FileSystem, system};

#[derive(Clone, Copy, PartialEq, Eq)]
enum Screen {
    Home,
    Files,
    Launcher,
    Settings,
}

#[entry]
fn main() -> Status {
    if uefi::helpers::init().is_err() {
        return Status::ABORTED;
    }

    let mut screen = Screen::Home;
    let mut accent_enabled = true;

    loop {
        draw(screen, accent_enabled);

        if let Some(key) = read_key() {
            match key {
                Key::Printable(ch) if ch == '1' => screen = Screen::Home,
                Key::Printable(ch) if ch == '2' => screen = Screen::Files,
                Key::Printable(ch) if ch == '3' => screen = Screen::Launcher,
                Key::Printable(ch) if ch == '4' => screen = Screen::Settings,
                Key::Printable(ch) if ch == 't' || ch == 'T' => {
                    accent_enabled = !accent_enabled;
                    screen = Screen::Settings;
                }
                Key::Printable(ch) if ch == 'h' || ch == 'H' => screen = Screen::Home,
                Key::Printable(ch) if ch == 'q' || ch == 'Q' => return Status::SUCCESS,
                _ => {}
            }
        }

        core::hint::spin_loop();
    }
}

fn read_key() -> Option<Key> {
    system::with_stdin(|input| input.read_key().ok().flatten())
}

fn draw(screen: Screen, accent_enabled: bool) {
    system::with_stdout(|stdout| {
        let _ = stdout.clear();

        let _ = stdout.output_string(cstr16!("+----------------------------------------------------------+\r\n"));
        let _ = stdout.output_string(cstr16!("|                    EGUI DESK OS                          |\r\n"));
        let _ = stdout.output_string(cstr16!("|             Rust-first bootable environment              |\r\n"));
        let _ = stdout.output_string(cstr16!("+----------------------------------------------------------+\r\n"));
        let _ = stdout.output_string(cstr16!("|  1 Home     2 Files     3 Launcher     4 Settings        |\r\n"));
        let _ = stdout.output_string(cstr16!("+----------------------------------------------------------+\r\n\r\n"));

        match screen {
            Screen::Home => {
                let _ = stdout.output_string(cstr16!("  Welcome to Egui Desk OS.\r\n\r\n"));
                let _ = stdout.output_string(cstr16!("  Your Rust-based system has started from UEFI.\r\n\r\n"));
                let _ = stdout.output_string(cstr16!("  [1] Home screen\r\n"));
                let _ = stdout.output_string(cstr16!("  [2] Browse the boot volume\r\n"));
                let _ = stdout.output_string(cstr16!("  [3] Application launcher\r\n"));
                let _ = stdout.output_string(cstr16!("  [4] System settings\r\n\r\n"));
                let _ = stdout.output_string(cstr16!("  Press a number to open a section.\r\n"));
            }
            Screen::Files => {
                let _ = stdout.output_string(cstr16!("  FILE MANAGER  /\r\n\r\n"));
                show_boot_volume(stdout);
                let _ = stdout.output_string(cstr16!("\r\n  This first build lists the EFI boot volume.\r\n"));
                let _ = stdout.output_string(cstr16!("  Read/write tools and additional disks come next.\r\n"));
            }
            Screen::Launcher => {
                let _ = stdout.output_string(cstr16!("  APPLICATION LAUNCHER\r\n\r\n"));
                let _ = stdout.output_string(cstr16!("  [1] Home screen\r\n"));
                let _ = stdout.output_string(cstr16!("  [2] File manager\r\n"));
                let _ = stdout.output_string(cstr16!("  [3] Launcher\r\n"));
                let _ = stdout.output_string(cstr16!("  [4] Settings\r\n\r\n"));
                let _ = stdout.output_string(cstr16!("  Built-in tools run inside the system shell.\r\n"));
            }
            Screen::Settings => {
                let _ = stdout.output_string(cstr16!("  SYSTEM SETTINGS\r\n\r\n"));
                let _ = stdout.output_string(cstr16!("  Display mode: UEFI text console\r\n"));
                let _ = stdout.output_string(cstr16!("  Accent indicator: "));
                let _ = stdout.output_string(if accent_enabled {
                    cstr16!("ON\r\n")
                } else {
                    cstr16!("OFF\r\n")
                });
                let _ = stdout.output_string(cstr16!("\r\n  Press T to toggle the accent indicator.\r\n"));
                let _ = stdout.output_string(cstr16!("  Graphics, time, and persistent settings follow later.\r\n"));
            }
        }

        let _ = stdout.output_string(cstr16!("\r\n+----------------------------------------------------------+\r\n"));
        let _ = stdout.output_string(cstr16!("  H: Home    T: Toggle setting    Q: Exit to firmware\r\n"));
    });
}

fn show_boot_volume(stdout: &mut uefi::proto::console::text::Output) {
    let volume = match boot::get_image_file_system(boot::image_handle()) {
        Ok(volume) => volume,
        Err(_) => {
            let _ = stdout.output_string(cstr16!("  Boot volume unavailable.\r\n"));
            return;
        }
    };

    let mut filesystem = FileSystem::new(volume);
    match filesystem.read_dir(cstr16!("/")) {
        Ok(entries) => {
            let mut shown = 0usize;
            for entry in entries {
                match entry {
                    Ok(info) => {
                        let _ = stdout.output_string(cstr16!("  "));
                        let _ = stdout.output_string(info.file_name());
                        if info.is_directory() {
                            let _ = stdout.output_string(cstr16!("/"));
                        }
                        let _ = stdout.output_string(cstr16!("\r\n"));
                        shown += 1;
                        if shown >= 20 {
                            let _ = stdout.output_string(cstr16!("  ... more entries not shown\r\n"));
                            break;
                        }
                    }
                    Err(_) => {
                        let _ = stdout.output_string(cstr16!("  [entry read error]\r\n"));
                    }
                }
            }
            if shown == 0 {
                let _ = stdout.output_string(cstr16!("  The boot volume is empty.\r\n"));
            }
        }
        Err(_) => {
            let _ = stdout.output_string(cstr16!("  Could not read the boot volume.\r\n"));
        }
    }
}
