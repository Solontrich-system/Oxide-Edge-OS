#[path = "oxidefs.rs"]
mod oxidefs;
use eframe::egui;
use oxidefs::OxideFs;
use std::{
    fs,
    path::{Path, PathBuf},
    process::Command,
    time::SystemTime,
};

struct DeskApp {
    root: PathBuf,
    storage: OxideFs,
    current_dir: PathBuf,
    selected: Option<PathBuf>,
    editor_path: Option<PathBuf>,
    editor_text: String,
    new_name: String,
    output: String,
    status: String,
    last_saved: Option<SystemTime>,
}

impl DeskApp {
    fn new() -> Self {
        let root = std::env::current_dir()
            .unwrap_or_else(|_| PathBuf::from("."))
            .join("workspace");
        let storage = OxideFs::open(&root).expect("workspace storage must open");
        let sample = root.join("hello-rust");
        let _ = fs::create_dir_all(sample.join("src"));
        let cargo = sample.join("Cargo.toml");
        if !cargo.exists() {
            let _ = fs::write(&cargo, "[package]\nname = \"hello-rust\"\nversion = \"0.1.0\"\nedition = \"2021\"\n");
        }
        let main = sample.join("src/main.rs");
        if !main.exists() {
            let _ = fs::write(&main, "fn main() {\n    println!(\"Hello from Oxide Edge OS!\");\n}\n");
        }
        Self {
            current_dir: root.clone(),
            root,
            storage,
            selected: None,
            editor_path: None,
            editor_text: String::new(),
            new_name: String::new(),
            output: "Welcome to Oxide Edge OS. Open a Rust file or create a project.\n".into(),
            status: "Ready".into(),
            last_saved: None,
        }
    }

    fn relative(&self, absolute: &Path) -> PathBuf {
        absolute.strip_prefix(&self.root).unwrap_or(absolute).to_path_buf()
    }

    fn open_file(&mut self, path: PathBuf) {
        match self.storage.read_text(self.relative(&path)) {
            Ok(text) => {
                self.editor_text = text;
                self.editor_path = Some(path.clone());
                self.selected = Some(path);
                self.status = "File opened".into();
            }
            Err(e) => self.status = format!("Could not open file: {e}"),
        }
    }

    fn save_file(&mut self) {
        let Some(path) = self.editor_path.clone() else {
            self.status = "Select or create a file first".into();
            return;
        };
        match self.storage.write_text(self.relative(&path), &self.editor_text) {
            Ok(()) => {
                self.status = format!("Saved {}", self.relative(&path).display());
                self.last_saved = Some(SystemTime::now());
            }
            Err(e) => self.status = format!("Save failed: {e}"),
        }
    }

    fn create_item(&mut self, folder: bool) {
        let name = self.new_name.trim();
        if name.is_empty() || name.contains('/') || name.contains('\\') || name == "." || name == ".." {
            self.status = "Enter a simple file or folder name".into();
            return;
        }
        let path = self.current_dir.join(name);
        let result = if folder { self.storage.create_dir(self.relative(&path)) } else {
            self.storage.create_file(self.relative(&path))
        };
        match result {
            Ok(()) => {
                self.new_name.clear();
                self.status = if folder { "Folder created" } else { "File created" }.into();
                if !folder { self.open_file(path); }
            }
            Err(e) => self.status = format!("Create failed: {e}"),
        }
    }

    fn delete_selected(&mut self) {
        let Some(path) = self.selected.clone() else { return };
        if path == self.root {
            self.status = "Cannot delete workspace root".into();
            return;
        }
        let result = if path.is_dir() { self.storage.remove_empty_dir(self.relative(&path)) } else { self.storage.remove_file(self.relative(&path)) };
        match result {
            Ok(()) => {
                if self.editor_path.as_ref() == Some(&path) {
                    self.editor_path = None;
                    self.editor_text.clear();
                }
                self.selected = None;
                self.status = "Deleted".into();
            }
            Err(e) => self.status = format!("Delete failed: {e}. Folders must be empty."),
        }
    }

    fn run_rust(&mut self) {
        self.save_file();
        let project = self.current_project_dir();
        let cargo_toml = project.join("Cargo.toml");
        let (program, args, label) = if cargo_toml.exists() {
            ("cargo", vec!["run".to_string(), "--manifest-path".into(), cargo_toml.display().to_string()], "cargo run")
        } else {
            let source = self.editor_path.clone().filter(|p| p.extension().is_some_and(|e| e == "rs"));
            let Some(source) = source else {
                self.output = "Open a .rs file or a Cargo project before running.".into();
                return;
            };
            let out_dir = self.root.join(".build");
            if let Err(e) = fs::create_dir_all(&out_dir) {
                self.output = format!("Build directory error: {e}");
                return;
            }
            let binary = out_dir.join(if cfg!(windows) { "desk_program.exe" } else { "desk_program" });
            ("rustc", vec![source.display().to_string(), "-o".into(), binary.display().to_string()], "rustc")
        };

        self.output = format!("$ {label}\n");
        match Command::new(program).args(&args).current_dir(&project).output() {
            Ok(result) => {
                self.output.push_str(&String::from_utf8_lossy(&result.stdout));
                self.output.push_str(&String::from_utf8_lossy(&result.stderr));
                if result.status.success() && label == "rustc" {
                    let source = self.editor_path.clone().unwrap();
                    let binary = self.root.join(".build").join(if cfg!(windows) { "desk_program.exe" } else { "desk_program" });
                    match Command::new(binary).current_dir(source.parent().unwrap_or(&self.root)).output() {
                        Ok(run) => {
                            self.output.push_str("\n--- program output ---\n");
                            self.output.push_str(&String::from_utf8_lossy(&run.stdout));
                            self.output.push_str(&String::from_utf8_lossy(&run.stderr));
                        }
                        Err(e) => self.output.push_str(&format!("\nCould not launch program: {e}")),
                    }
                }
                if !result.status.success() {
                    self.output.push_str("\nBuild failed. Check the Rust compiler output above.");
                }
            }
            Err(e) => {
                self.output.push_str(&format!("Could not start {label}: {e}\nInstall Rust stable with rustup, then ensure cargo and rustc are on PATH."));
            }
        }
    }

    fn current_project_dir(&self) -> PathBuf {
        let mut p = self.current_dir.clone();
        loop {
            if p.join("Cargo.toml").exists() { return p; }
            if p == self.root || !p.pop() { return self.current_dir.clone(); }
        }
    }

    fn entries(&self) -> Vec<PathBuf> {
        self.storage.list(self.relative(&self.current_dir))
            .map(|items| items.into_iter().map(|item| item.path).collect())
            .unwrap_or_default()
    }
}

impl eframe::App for DeskApp {
    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        egui::TopBottomPanel::top("top").show(ctx, |ui| {
            ui.horizontal(|ui| {
                ui.heading("Oxide Edge OS");
                ui.separator();
                ui.label("Rust workspace");
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    if ui.button("Run Rust ▶").clicked() { self.run_rust(); }
                    if ui.button("Save").clicked() { self.save_file(); }
                });
            });
        });

        egui::SidePanel::left("files").resizable(true).default_width(250.0).show(ctx, |ui| {
            ui.heading("Filesystem");
            ui.label(format!("Workspace: {}", self.relative(&self.current_dir).display()));
            ui.horizontal(|ui| {
                if ui.button("Up").clicked() && self.current_dir != self.root {
                    self.current_dir.pop();
                    self.selected = None;
                }
                if ui.button("Refresh").clicked() { ctx.request_repaint(); }
            });
            ui.separator();
            ui.horizontal(|ui| {
                ui.add(egui::TextEdit::singleline(&mut self.new_name).hint_text("new name"));
            });
            ui.horizontal(|ui| {
                if ui.button("+ File").clicked() { self.create_item(false); }
                if ui.button("+ Folder").clicked() { self.create_item(true); }
                if ui.button("Delete").clicked() { self.delete_selected(); }
            });
            ui.separator();
            egui::ScrollArea::vertical().show(ui, |ui| {
                for path in self.entries() {
                    let name = path.file_name().unwrap_or_default().to_string_lossy();
                    let is_dir = path.is_dir();
                    let icon = if is_dir { "📁" } else { "📄" };
                    let selected = self.selected.as_ref() == Some(&path);
                    if ui.selectable_label(selected, format!("{icon} {name}")).clicked() {
                        self.selected = Some(path.clone());
                        if is_dir {
                            self.current_dir = path;
                        } else {
                            self.open_file(path);
                        }
                    }
                }
            });
        });

        egui::CentralPanel::default().show(ctx, |ui| {
            ui.vertical(|ui| {
                ui.horizontal(|ui| {
                    ui.heading(self.editor_path.as_ref().map(|p| self.relative(p).display().to_string()).unwrap_or_else(|| "Editor".into()));
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.button("Clear output").clicked() { self.output.clear(); }
                    });
                });
                ui.add(egui::TextEdit::multiline(&mut self.editor_text)
                    .font(egui::TextStyle::Monospace)
                    .desired_width(f32::INFINITY)
                    .desired_rows(20)
                    .code_editor());
                ui.separator();
                ui.heading("Build and run output");
                egui::ScrollArea::vertical().max_height(180.0).stick_to_bottom(true).show(ui, |ui| {
                    ui.monospace(&self.output);
                });
            });
        });

        egui::TopBottomPanel::bottom("status").show(ctx, |ui| {
            ui.horizontal(|ui| {
                ui.label(&self.status);
                ui.separator();
                ui.label(format!("Root: {}", self.root.display()));
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    ui.label("Rust + egui");
                });
            });
        });
    }
}

fn main() -> eframe::Result<()> {
    let options = eframe::NativeOptions {
        viewport: egui::ViewportBuilder::default()
            .with_inner_size([1100.0, 720.0])
            .with_min_inner_size([720.0, 480.0])
            .with_title("Oxide Edge OS"),
        ..Default::default()
    };
    eframe::run_native("Oxide Edge OS", options, Box::new(|_cc| Ok(Box::new(DeskApp::new()))))
}
