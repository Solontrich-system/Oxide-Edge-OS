#![no_main]
#![no_std]

extern crate alloc;

use alloc::vec;
use alloc::vec::Vec;
use uefi::prelude::*;
use uefi::proto::console::gop::{BltOp, BltPixel, BltRegion, GraphicsOutput};
use uefi::proto::console::text::Key;
use uefi::{boot, fs::FileSystem, system};

#[derive(Clone, Copy, PartialEq, Eq)]
enum Screen { Home, Files, Launcher, Settings }

struct Canvas {
    width: usize,
    height: usize,
    pixels: Vec<BltPixel>,
}

impl Canvas {
    fn new(width: usize, height: usize) -> Self {
        Self { width, height, pixels: vec![BltPixel::new(12, 16, 27); width * height] }
    }

    fn clear(&mut self, color: BltPixel) {
        self.pixels.fill(color);
    }

    fn rect(&mut self, x: usize, y: usize, w: usize, h: usize, color: BltPixel) {
        let x2 = x.saturating_add(w).min(self.width);
        let y2 = y.saturating_add(h).min(self.height);
        for py in y.min(self.height)..y2 {
            let start = py * self.width + x.min(self.width);
            let end = py * self.width + x2;
            self.pixels[start..end].fill(color);
        }
    }

    fn text(&mut self, x: usize, y: usize, value: &str, scale: usize, color: BltPixel) {
        let mut cursor = x;
        for ch in value.chars() {
            let glyph = glyph(ch);
            for (row, bits) in glyph.iter().enumerate() {
                for col in 0..5 {
                    if bits & (1 << (4 - col)) != 0 {
                        self.rect(cursor + col * scale, y + row * scale, scale, scale, color);
                    }
                }
            }
            cursor += 6 * scale;
        }
    }

    fn present(&self, gop: &mut GraphicsOutput) -> uefi::Result {
        gop.blt(BltOp::BufferToVideo {
            buffer: &self.pixels,
            src: BltRegion::Full,
            dest: (0, 0),
            dims: (self.width, self.height),
        })
    }
}

fn rgb(r: u8, g: u8, b: u8) -> BltPixel { BltPixel::new(r, g, b) }

fn glyph(ch: char) -> [u8; 7] {
    match ch.to_ascii_uppercase() {
        'A' => [14,17,17,31,17,17,17], 'B' => [30,17,17,30,17,17,30],
        'C' => [14,17,16,16,16,17,14], 'D' => [30,17,17,17,17,17,30],
        'E' => [31,16,16,30,16,16,31], 'F' => [31,16,16,30,16,16,16],
        'G' => [14,17,16,23,17,17,15], 'H' => [17,17,17,31,17,17,17],
        'I' => [14,4,4,4,4,4,14], 'J' => [7,2,2,2,18,18,12],
        'K' => [17,18,20,24,20,18,17], 'L' => [16,16,16,16,16,16,31],
        'M' => [17,27,21,21,17,17,17], 'N' => [17,25,21,19,17,17,17],
        'O' => [14,17,17,17,17,17,14], 'P' => [30,17,17,30,16,16,16],
        'Q' => [14,17,17,17,21,18,13], 'R' => [30,17,17,30,20,18,17],
        'S' => [15,16,16,14,1,1,30], 'T' => [31,4,4,4,4,4,4],
        'U' => [17,17,17,17,17,17,14], 'V' => [17,17,17,17,17,10,4],
        'W' => [17,17,17,21,21,21,10], 'X' => [17,17,10,4,10,17,17],
        'Y' => [17,17,10,4,4,4,4], 'Z' => [31,1,2,4,8,16,31],
        '0' => [14,17,19,21,25,17,14], '1' => [4,12,4,4,4,4,14],
        '2' => [14,17,1,2,4,8,31], '3' => [30,1,1,14,1,1,30],
        '4' => [2,6,10,18,31,2,2], '5' => [31,16,16,30,1,1,30],
        '6' => [14,16,16,30,17,17,14], '7' => [31,1,2,4,8,8,8],
        '8' => [14,17,17,14,17,17,14], '9' => [14,17,17,15,1,1,14],
        ':' => [0,4,4,0,4,4,0], '.' => [0,0,0,0,0,4,4],
        '-' => [0,0,0,31,0,0,0], '/' => [1,2,2,4,8,8,16],
        ' ' => [0;7], _ => [31,17,5,4,4,0,4],
    }
}

fn draw_ui(canvas: &mut Canvas, screen: Screen, accent: bool) {
    let w = canvas.width;
    let h = canvas.height;
    let s = (w / 120).clamp(1, 3);
    let bg = rgb(12, 16, 27);
    let panel = rgb(23, 30, 46);
    let muted = rgb(150, 165, 187);
    let white = rgb(238, 243, 250);
    let blue = if accent { rgb(65, 145, 255) } else { rgb(95, 105, 120) };

    canvas.clear(bg);
    canvas.rect(0, 0, w, 58 * s, rgb(18, 25, 39));
    canvas.text(20 * s, 16 * s, "OXIDE EDGE OS", 2 * s, white);
    canvas.text(w.saturating_sub(190 * s), 20 * s, "UEFI EDITION", s, muted);

    canvas.rect(0, 58 * s, 150 * s, h.saturating_sub(58 * s), rgb(17, 23, 36));
    let nav = [("1 HOME", Screen::Home), ("2 FILES", Screen::Files),
               ("3 APPS", Screen::Launcher), ("4 SETTINGS", Screen::Settings)];
    for (i, (label, item)) in nav.iter().enumerate() {
        let y = (82 + i * 48) * s;
        if *item == screen { canvas.rect(10 * s, y - 8 * s, 130 * s, 36 * s, panel); }
        canvas.rect(10 * s, y - 8 * s, 3 * s, 36 * s, if *item == screen { blue } else { panel });
        canvas.text(22 * s, y, label, s, if *item == screen { white } else { muted });
    }

    let left = 178 * s;
    let top = 88 * s;
    match screen {
        Screen::Home => {
            canvas.text(left, top, "WELCOME BACK", 2 * s, white);
            canvas.text(left, top + 34 * s, "YOUR RUST DESKTOP IS RUNNING", s, muted);
            let card_w = (w.saturating_sub(left + 40 * s)) / 2;
            let card_h = 104 * s;
            let cards = [("FILES", "BROWSE EFI VOLUME"), ("APP LAUNCHER", "OPEN SYSTEM TOOLS"),
                         ("SETTINGS", "CONFIGURE DISPLAY"), ("SYSTEM", "UEFI BOOT SESSION")];
            for (i, (title, detail)) in cards.iter().enumerate() {
                let x = left + (i % 2) * (card_w + 12 * s);
                let y = top + 76 * s + (i / 2) * (card_h + 12 * s);
                canvas.rect(x, y, card_w, card_h, panel);
                canvas.rect(x, y, 4 * s, card_h, blue);
                canvas.text(x + 16 * s, y + 18 * s, title, s, white);
                canvas.text(x + 16 * s, y + 48 * s, detail, s, muted);
            }
        }
        Screen::Files => {
            canvas.text(left, top, "FILE MANAGER", 2 * s, white);
            canvas.text(left, top + 38 * s, "BOOT VOLUME", s, blue);
            canvas.rect(left, top + 64 * s, w.saturating_sub(left + 30 * s), 76 * s, panel);
            canvas.text(left + 18 * s, top + 82 * s, "EFI SYSTEM PARTITION", s, white);
            canvas.text(left + 18 * s, top + 112 * s, "READ ONLY  |  FAT FILESYSTEM", s, muted);
            canvas.text(left, top + 170 * s, "DIRECTORY LISTING REMAINS AVAILABLE", s, muted);
            canvas.text(left, top + 198 * s, "FILE WRITE TOOLS ARE UNDER DEVELOPMENT", s, muted);
        }
        Screen::Launcher => {
            canvas.text(left, top, "APPLICATION LAUNCHER", 2 * s, white);
            for (i, label) in ["FILE MANAGER", "SYSTEM SETTINGS", "UEFI INFORMATION"].iter().enumerate() {
                let y = top + (70 + i * 62) * s;
                canvas.rect(left, y, w.saturating_sub(left + 30 * s), 48 * s, panel);
                canvas.rect(left + 14 * s, y + 14 * s, 18 * s, 18 * s, blue);
                canvas.text(left + 48 * s, y + 18 * s, label, s, white);
            }
        }
        Screen::Settings => {
            canvas.text(left, top, "SYSTEM SETTINGS", 2 * s, white);
            canvas.text(left, top + 66 * s, "GRAPHICS OUTPUT", s, muted);
            canvas.text(left, top + 96 * s, "UEFI GOP FRAMEBUFFER", s, white);
            canvas.text(left, top + 148 * s, "ACCENT INDICATOR", s, muted);
            canvas.text(left, top + 178 * s, if accent { "ENABLED" } else { "DISABLED" }, s, blue);
            canvas.text(left, top + 230 * s, "PRESS T TO TOGGLE ACCENT", s, muted);
        }
    }

    canvas.rect(150 * s, h.saturating_sub(34 * s), w.saturating_sub(150 * s), 34 * s, rgb(18, 25, 39));
    canvas.text(170 * s, h.saturating_sub(23 * s), "1-4 NAVIGATE     H HOME     T TOGGLE     Q EXIT", s, muted);
}

fn read_key() -> Option<Key> {
    system::with_stdin(|input| input.read_key().ok().flatten())
}

#[entry]
fn main() -> Status {
    if uefi::helpers::init().is_err() { return Status::ABORTED; }

    let handle = match boot::get_handle_for_protocol::<GraphicsOutput>() {
        Ok(handle) => handle,
        Err(_) => return Status::UNSUPPORTED,
    };
    let mut gop = match boot::open_protocol_exclusive::<GraphicsOutput>(handle) {
        Ok(protocol) => protocol,
        Err(_) => return Status::ABORTED,
    };

    let (width, height) = gop.current_mode_info().resolution();
    let mut canvas = Canvas::new(width, height);
    let mut screen = Screen::Home;
    let mut accent = true;

    loop {
        draw_ui(&mut canvas, screen, accent);
        if canvas.present(&mut gop).is_err() { return Status::DEVICE_ERROR; }

        if let Some(key) = read_key() {
            match key {
                Key::Printable(ch) if ch == '1' => screen = Screen::Home,
                Key::Printable(ch) if ch == '2' => screen = Screen::Files,
                Key::Printable(ch) if ch == '3' => screen = Screen::Launcher,
                Key::Printable(ch) if ch == '4' => screen = Screen::Settings,
                Key::Printable(ch) if ch == 't' || ch == 'T' => { accent = !accent; screen = Screen::Settings; }
                Key::Printable(ch) if ch == 'h' || ch == 'H' => screen = Screen::Home,
                Key::Printable(ch) if ch == 'q' || ch == 'Q' => return Status::SUCCESS,
                _ => {}
            }
        }
        core::hint::spin_loop();
    }
}
