use eframe::egui;
use std::{fs, time::Duration};

struct SystemInfoApp {
    refreshed: std::time::Instant,
    memory: MemoryInfo,
}

#[derive(Default)]
struct MemoryInfo {
    total_mb: u64,
    available_mb: u64,
}

impl SystemInfoApp {
    fn new() -> Self {
        Self {
            refreshed: std::time::Instant::now(),
            memory: read_memory(),
        }
    }

    fn refresh(&mut self) {
        self.memory = read_memory();
        self.refreshed = std::time::Instant::now();
    }
}

fn read_memory() -> MemoryInfo {
    let mut info = MemoryInfo::default();
    let Ok(contents) = fs::read_to_string("/proc/meminfo") else {
        return info;
    };

    for line in contents.lines() {
        let mut parts = line.split_whitespace();
        let Some(key) = parts.next() else { continue };
        let Some(value) = parts.next().and_then(|v| v.parse::<u64>().ok()) else {
            continue;
        };

        match key {
            "MemTotal:" => info.total_mb = value / 1024,
            "MemAvailable:" => info.available_mb = value / 1024,
            _ => {}
        }
    }
    info
}

fn read_uptime() -> String {
    let Ok(raw) = fs::read_to_string("/proc/uptime") else {
        return "Unavailable on this platform".into();
    };
    let seconds = raw
        .split_whitespace()
        .next()
        .and_then(|v| v.parse::<f64>().ok())
        .unwrap_or(0.0) as u64;
    let days = seconds / 86_400;
    let hours = (seconds % 86_400) / 3_600;
    let minutes = (seconds % 3_600) / 60;
    format!("{days}d {hours}h {minutes}m")
}

fn panel_frame() -> egui::Frame {
    egui::Frame::group(&egui::Style::default())
        .fill(egui::Color32::from_rgb(23, 32, 45))
        .stroke(egui::Stroke::new(1.0, egui::Color32::from_rgb(48, 65, 82)))
        .corner_radius(egui::CornerRadius::same(12))
        .inner_margin(egui::Margin::same(16))
}

fn metric(ui: &mut egui::Ui, label: &str, value: &str, detail: &str) {
    panel_frame().show(ui, |ui| {
        ui.set_min_width(150.0);
        ui.label(egui::RichText::new(label.to_uppercase())
            .size(11.0)
            .color(egui::Color32::from_rgb(135, 158, 178)));
        ui.add_space(8.0);
        ui.label(egui::RichText::new(value)
            .size(23.0)
            .strong()
            .color(egui::Color32::from_rgb(238, 246, 252)));
        ui.add_space(4.0);
        ui.label(egui::RichText::new(detail)
            .size(11.0)
            .color(egui::Color32::from_rgb(95, 205, 185)));
    });
}

fn section_title(ui: &mut egui::Ui, title: &str, subtitle: &str) {
    ui.horizontal(|ui| {
        ui.vertical(|ui| {
            ui.label(egui::RichText::new(title).size(17.0).strong());
            ui.label(egui::RichText::new(subtitle)
                .size(11.0)
                .color(egui::Color32::from_rgb(135, 158, 178)));
        });
    });
    ui.add_space(10.0);
}

impl eframe::App for SystemInfoApp {
    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        ctx.set_visuals(egui::Visuals::dark());
        ctx.style_mut(|style| {
            style.visuals.panel_fill = egui::Color32::from_rgb(13, 20, 30);
            style.visuals.window_fill = egui::Color32::from_rgb(18, 27, 39);
            style.spacing.item_spacing = egui::vec2(12.0, 10.0);
        });

        if self.refreshed.elapsed() >= Duration::from_secs(5) {
            self.refresh();
        }

        egui::TopBottomPanel::top("header")
            .frame(egui::Frame::NONE.fill(egui::Color32::from_rgb(17, 27, 39))
                .inner_margin(egui::Margin::symmetric(22, 16)))
            .show(ctx, |ui| {
                ui.horizontal(|ui| {
                    ui.label(egui::RichText::new("◈").size(28.0)
                        .color(egui::Color32::from_rgb(71, 220, 190)));
                    ui.vertical(|ui| {
                        ui.label(egui::RichText::new("OXIDE EDGE OS")
                            .size(16.0).strong());
                        ui.label(egui::RichText::new("SYSTEM CONTROL CENTER")
                            .size(9.0)
                            .color(egui::Color32::from_rgb(130, 153, 174)));
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.button("↻ Refresh").clicked() {
                            self.refresh();
                        }
                        ui.label(egui::RichText::new("● SYSTEM ONLINE")
                            .size(10.0)
                            .color(egui::Color32::from_rgb(91, 220, 166)));
                    });
                });
            });

        egui::CentralPanel::default()
            .frame(egui::Frame::NONE.inner_margin(egui::Margin::same(22)))
            .show(ctx, |ui| {
                egui::ScrollArea::vertical().show(ui, |ui| {
                    ui.label(egui::RichText::new("System information")
                        .size(27.0).strong());
                    ui.label(egui::RichText::new(
                        "Live host readings with Oxide Edge OS component status.")
                        .size(12.0)
                        .color(egui::Color32::from_rgb(145, 164, 183)));
                    ui.add_space(20.0);

                    let memory_used = self.memory.total_mb.saturating_sub(self.memory.available_mb);
                    let memory_percent = if self.memory.total_mb > 0 {
                        memory_used as f32 / self.memory.total_mb as f32
                    } else { 0.0 };

                    egui::Grid::new("metrics").num_columns(4)
                        .spacing([12.0, 12.0]).show(ui, |ui| {
                            metric(ui, "Platform", std::env::consts::OS, "Host operating system");
                            metric(ui, "Architecture", std::env::consts::ARCH, "CPU target");
                            metric(ui, "Memory used", &format!("{memory_used} MB"),
                                &format!("{:.0}% of detected RAM", memory_percent * 100.0));
                            metric(ui, "Uptime", &read_uptime(), "Since last boot");
                        });

                    ui.add_space(22.0);
                    section_title(ui, "Hardware and runtime", "Detected values from the current host");
                    panel_frame().show(ui, |ui| {
                        egui::Grid::new("hardware")
                            .num_columns(2)
                            .spacing([28.0, 12.0])
                            .show(ui, |ui| {
                                row(ui, "Operating system", std::env::consts::OS);
                                row(ui, "CPU architecture", std::env::consts::ARCH);
                                row(ui, "Available parallelism", &std::thread::available_parallelism()
                                    .map(|n| n.get().to_string()).unwrap_or_else(|_| "Unknown".into()));
                                row(ui, "Total memory", &format_memory(self.memory.total_mb));
                                row(ui, "Available memory", &format_memory(self.memory.available_mb));
                                row(ui, "System uptime", &read_uptime());
                                row(ui, "Rust engine", "Oxide Edge OS native engine");
                                row(ui, "Filesystem", "OxideFS · rust-vfs 0.13");
                            });
                    });

                    ui.add_space(22.0);
                    section_title(ui, "Oxide platform services", "Project component overview");
                    egui::Grid::new("services")
                        .num_columns(2)
                        .spacing([12.0, 12.0])
                        .show(ui, |ui| {
                            service(ui, "Rust engine", "INTEGRATED", "Native engine and JNI bridge");
                            service(ui, "OxideFS", "INTEGRATED", "Confined app workspace storage");
                            ui.end_row();
                            service(ui, "File manager", "INTEGRATED", "List and create workspace files");
                            service(ui, "Android shell", "INTEGRATED", "Kotlin and Jetpack Compose");
                            ui.end_row();
                            service(ui, "Desktop windows", "PLANNED", "Draggable windows and taskbar");
                            service(ui, "GPU renderer", "PLANNED", "wgpu with Vulkan and GLES fallback");
                            ui.end_row();
                            service(ui, "Terminal", "PLANNED", "Touch-first command interface");
                            service(ui, "Shared folders", "PLANNED", "Android Storage Access Framework");
                        });

                    ui.add_space(22.0);
                    section_title(ui, "Storage and security", "Workspace boundaries");
                    panel_frame().show(ui, |ui| {
                        bullet(ui, "Workspace storage stays inside the app-private directory.");
                        bullet(ui, "OxideFS exposes confined virtual filesystem paths.");
                        bullet(ui, "Android permissions control access to shared device storage.");
                        bullet(ui, "The app runs as an Android application, not a replacement OS.");
                    });

                    ui.add_space(18.0);
                    ui.horizontal(|ui| {
                        ui.label(egui::RichText::new("OXIDE EDGE OS")
                            .strong().color(egui::Color32::from_rgb(85, 210, 187)));
                        ui.label(egui::RichText::new("SYSTEM PANEL · RUST + EGUI")
                            .size(10.0)
                            .color(egui::Color32::from_rgb(120, 143, 164)));
                    });
                    ui.label(egui::RichText::new(
                        "Hardware readings depend on host permissions and platform support.")
                        .size(10.0)
                        .color(egui::Color32::from_rgb(120, 143, 164)));
                });
            });

        ctx.request_repaint_after(Duration::from_secs(1));
    }
}

fn row(ui: &mut egui::Ui, label: &str, value: &str) {
    ui.label(egui::RichText::new(label)
        .color(egui::Color32::from_rgb(139, 160, 180)));
    ui.label(egui::RichText::new(value).strong());
    ui.end_row();
}

fn service(ui: &mut egui::Ui, name: &str, state: &str, detail: &str) {
    panel_frame().show(ui, |ui| {
        ui.set_min_width(250.0);
        ui.horizontal(|ui| {
            ui.label(egui::RichText::new(name).strong());
            let color = if state == "PLANNED" {
                egui::Color32::from_rgb(230, 177, 92)
            } else {
                egui::Color32::from_rgb(91, 220, 166)
            };
            ui.label(egui::RichText::new(format!("● {state}")).size(9.0).color(color));
        });
        ui.label(egui::RichText::new(detail).size(11.0)
            .color(egui::Color32::from_rgb(139, 160, 180)));
    });
}

fn bullet(ui: &mut egui::Ui, text: &str) {
    ui.horizontal(|ui| {
        ui.label(egui::RichText::new("•").color(egui::Color32::from_rgb(91, 220, 190)));
        ui.label(text);
    });
}

fn format_memory(mb: u64) -> String {
    if mb == 0 { "Unavailable".into() }
    else if mb >= 1024 { format!("{:.1} GB", mb as f64 / 1024.0) }
    else { format!("{mb} MB") }
}

fn main() -> eframe::Result<()> {
    let options = eframe::NativeOptions {
        viewport: egui::ViewportBuilder::default()
            .with_inner_size([1180.0, 820.0])
            .with_min_inner_size([720.0, 600.0])
            .with_title("Oxide Edge OS · System Information"),
        ..Default::default()
    };
    eframe::run_native(
        "Oxide Edge OS · System Information",
        options,
        Box::new(|_cc| Ok(Box::new(SystemInfoApp::new()))),
    )
}
