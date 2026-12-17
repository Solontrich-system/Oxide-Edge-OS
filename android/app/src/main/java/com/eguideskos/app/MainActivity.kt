package com.eguideskos.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

private data class OxideTheme(
    val name: String,
    val bg: Color,
    val panel: Color,
    val panelAlt: Color,
    val accent: Color,
    val muted: Color,
    val selected: Color,
    val border: Color
)

private val palettes = listOf(
    OxideTheme("Rustio", Color(0xFF0C0F13), Color(0xFF191D22), Color(0xFF242A30), Color(0xFFDA7736), Color(0xFF9DA3A9), Color(0xFF4A2D1D), Color(0xFF5C3B27)),
    OxideTheme("Midnight", Color(0xFF0A101C), Color(0xFF141E30), Color(0xFF1D2B40), Color(0xFF4FA6FF), Color(0xFF91A4BE), Color(0xFF1E3E5B), Color(0xFF304156)),
    OxideTheme("Forest", Color(0xFF0C1412), Color(0xFF17241F), Color(0xFF20372D), Color(0xFF5BBE89), Color(0xFF96AEA0), Color(0xFF1F4433), Color(0xFF345B45)),
    OxideTheme("Violet", Color(0xFF120F19), Color(0xFF201A2B), Color(0xFF2D253B), Color(0xFFAE87EB), Color(0xFFA99EBB), Color(0xFF412E57), Color(0xFF53406B))
)

private val sections = listOf("Home", "Files", "Shell", "Storage", "Settings", "Apps", "System", "Themes")
private val sectionMarks = listOf("⌂", "▤", ">_", "▦", "⚙", "◈", "ⓘ", "◐")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val workspace = File(filesDir, "workspace").apply { mkdirs() }
        val prefs = getSharedPreferences("egui_desk_os", MODE_PRIVATE)
        val legacyPrefs = getSharedPreferences("cogdesk", MODE_PRIVATE)
        setContent {
            var themeIndex by remember { mutableIntStateOf(prefs.getInt("theme", legacyPrefs.getInt("theme", 0)).coerceIn(0, palettes.lastIndex)) }
            val theme = palettes[themeIndex]
            SideEffect {
                window.statusBarColor = theme.bg.toArgbInt()
                window.navigationBarColor = theme.bg.toArgbInt()
            }
            MaterialTheme(colorScheme = darkColorScheme(
                background = theme.bg,
                surface = theme.panel,
                primary = theme.accent,
                onPrimary = theme.bg,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                OxideEdgeOsApp(
                    workspace = workspace,
                    engineVersion = runCatching { RustBridge.nativeVersion() }.getOrDefault("Rust engine unavailable"),
                    theme = theme,
                    themeIndex = themeIndex,
                    onThemeChange = {
                        themeIndex = it
                        prefs.edit().putInt("theme", it).apply()
                    }
                )
            }
        }
    }
}

private fun Color.toArgbInt(): Int =
    android.graphics.Color.rgb((red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())

@Composable
private fun OxideEdgeOsApp(
    workspace: File,
    engineVersion: String,
    theme: OxideTheme,
    themeIndex: Int,
    onThemeChange: (Int) -> Unit
) {
    var section by remember { mutableStateOf("Home") }
    var files by remember { mutableStateOf(emptyList<String>()) }
    var newFile by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("Oxide Edge OS workspace ready") }

    fun refreshFiles() {
        val listing = runCatching {
            RustBridge.nativeListFiles(workspace.absolutePath)
        }.getOrElse { "ERROR\t${it.message}" }
        files = listing.lineSequence().filter { it.isNotBlank() }.toList()
        notice = if (listing.startsWith("ERROR")) listing else "Oxide Edge OS workspace refreshed"
    }

    LaunchedEffect(Unit) {
        refreshFiles()
    }

    LaunchedEffect(section) {
        if (section == "Files") refreshFiles()
    }

    Column(Modifier.fillMaxSize().background(theme.bg)) {
        Column(Modifier.fillMaxWidth().background(theme.panel).padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.oxide_edge_logo),
                    contentDescription = "Oxide Edge OS logo",
                    modifier = Modifier.size(40.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text("OXIDE EDGE OS", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                    Text("BUILT BY SOLONTRICH", color = theme.muted, fontSize = 9.sp, letterSpacing = 1.4.sp)
                }
                Surface(color = theme.selected, shape = RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, theme.border)) {
                    Text("ANDROID", Modifier.padding(horizontal = 11.dp, vertical = 7.dp), color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).background(theme.accent, RoundedCornerShape(50)))
                Spacer(Modifier.width(7.dp))
                Text("OXIDE EDGE OS WORKSPACE", color = theme.muted, fontSize = 10.sp, letterSpacing = 1.3.sp)
                Spacer(Modifier.weight(1f))
                Text(sections.getOrElse(sections.indexOf(section)) { "HOME" }.uppercase(), color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            Modifier.fillMaxWidth().background(theme.panel).horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            sections.forEachIndexed { index, item ->
                val active = section == item
                Surface(
                    color = if (active) theme.selected else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    border = if (active) androidx.compose.foundation.BorderStroke(1.dp, theme.border) else null,
                    modifier = Modifier.clickable { section = item }
                ) {
                    Row(Modifier.padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(sectionMarks[index], color = if (active) theme.accent else theme.muted, fontSize = 14.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(item, color = if (active) Color.White else theme.muted, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }

        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            when (section) {
                "Home" -> HomeScreen(theme, workspace, files.size, notice, onOpen = { section = it; if (it == "Files") refreshFiles() })
                "Files" -> FilesScreen(theme, files, newFile, { newFile = it }, {
                    val name = newFile.trim()
                    if (name.isNotEmpty() && runCatching { RustBridge.nativeCreateFile(workspace.absolutePath, name) }.getOrDefault(false)) {
                        newFile = ""
                        refreshFiles()
                    } else notice = "File creation failed. Check the file name."
                }, notice)
                "Shell" -> PlaceholderScreen(theme, "EGUI SHELL", "Internal command workspace", "The Android command interface is not connected yet.", listOf("CogFS command bridge", "Command history", "Directory navigation"))
                "Storage" -> StorageScreen(theme, workspace, files.size)
                "Settings" -> SettingsScreen(theme, engineVersion, workspace)
                "Apps" -> AppsScreen(theme) { target -> if (target == "Files") { section = target; refreshFiles() } else section = target }
                "System" -> SystemScreen(theme, engineVersion)
                "Themes" -> ThemesScreen(theme, themeIndex, onThemeChange)
            }
        }

        Column(Modifier.fillMaxWidth().background(theme.panel).padding(horizontal = 14.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(theme.accent, RoundedCornerShape(50)))
                Spacer(Modifier.width(7.dp))
                Text(notice, color = theme.muted, fontSize = 10.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("RUST ENGINE", color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
private fun PageHeading(theme: OxideTheme, eyebrow: String, title: String, subtitle: String) {
    Text(eyebrow, color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
    Spacer(Modifier.height(5.dp))
    Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(5.dp))
    Text(subtitle, color = theme.muted, fontSize = 12.sp, lineHeight = 18.sp)
    Spacer(Modifier.height(18.dp))
}

@Composable
private fun PanelCard(theme: OxideTheme, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = theme.panel),
        border = androidx.compose.foundation.BorderStroke(1.dp, theme.border.copy(alpha = 0.55f))
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun HomeScreen(theme: OxideTheme, workspace: File, fileCount: Int, notice: String, onOpen: (String) -> Unit) {
    PageHeading(theme, "WORKSPACE / OVERVIEW", "Welcome to Oxide Edge OS", "Your phone workspace, built around CogFS and the Rust engine.")
    PanelCard(theme, Modifier.heightIn(min = 190.dp)) {
        Text("OXIDE EDGE OS", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
        Spacer(Modifier.height(12.dp))
        Text("A focused space for your work.", color = Color.White, fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        Text("Rust-powered storage with a native Android interface.", color = theme.muted, fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(18.dp))
        Button(onClick = { onOpen("Files") }, colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.bg), shape = RoundedCornerShape(10.dp)) {
            Text("Open file manager", fontWeight = FontWeight.Bold)
        }
    }
    Spacer(Modifier.height(15.dp))
    Text("WORKSPACE STATUS", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
    Spacer(Modifier.height(9.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        StatCard(theme, "FILES", fileCount.toString(), Modifier.weight(1f))
        StatCard(theme, "PLATFORM", "Android", Modifier.weight(1f))
    }
    Spacer(Modifier.height(9.dp))
    PanelCard(theme) {
        Text("VIRTUAL PATH", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        Text(workspace.absolutePath, color = Color.White, fontSize = 11.sp)
        Spacer(Modifier.height(10.dp))
        Text(notice, color = theme.muted, fontSize = 11.sp)
    }
    Spacer(Modifier.height(17.dp))
    Text("QUICK ACCESS", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
    Spacer(Modifier.height(9.dp))
    listOf("Files" to "Browse your CogFS workspace", "Shell" to "Open the command workspace", "Storage" to "View storage information", "Themes" to "Change the Rustio appearance").forEach { (name, detail) ->
        AccessRow(theme, name, detail) { onOpen(name) }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StatCard(theme: OxideTheme, label: String, value: String, modifier: Modifier = Modifier) {
    PanelCard(theme, modifier) {
        Text(label, color = theme.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(5.dp))
        Text(value, color = theme.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AccessRow(theme: OxideTheme, title: String, detail: String, onClick: () -> Unit) {
    PanelCard(theme, Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("◈", color = theme.accent, fontSize = 18.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(detail, color = theme.muted, fontSize = 11.sp)
            }
            Text("›", color = theme.accent, fontSize = 23.sp)
        }
    }
}

@Composable
private fun FilesScreen(theme: OxideTheme, files: List<String>, newFile: String, onName: (String) -> Unit, onCreate: () -> Unit, notice: String) {
    PageHeading(theme, "COGFS / FILE MANAGER", "Your files", "Browse and create files in the app workspace.")
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = newFile,
            onValueChange = onName,
            modifier = Modifier.weight(1f).background(theme.panel, RoundedCornerShape(10.dp)).padding(14.dp),
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
            decorationBox = { inner -> if (newFile.isEmpty()) Text("New file name", color = theme.muted, fontSize = 13.sp); inner() }
        )
        Spacer(Modifier.width(8.dp))
        Button(onClick = onCreate, colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.bg), shape = RoundedCornerShape(10.dp)) { Text("Create") }
    }
    Spacer(Modifier.height(12.dp))
    PanelCard(theme) {
        Text("WORKSPACE CONTENTS", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(10.dp))
        if (files.isEmpty()) Text("No files in this folder yet.", color = theme.muted, fontSize = 12.sp)
        files.forEach { line ->
            val parts = line.split("\t")
            val error = parts.firstOrNull() == "ERROR"
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (error) "!" else if (parts.firstOrNull() == "DIR") "▰" else "▤", color = theme.accent, fontSize = 18.sp)
                Spacer(Modifier.width(10.dp))
                Text(parts.getOrElse(1) { line }, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text(parts.getOrNull(2) ?: "", color = theme.muted, fontSize = 10.sp)
            }
            HorizontalDivider(color = theme.border.copy(alpha = 0.5f))
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(notice, color = theme.muted, fontSize = 10.sp)
}

@Composable
private fun PlaceholderScreen(theme: OxideTheme, eyebrow: String, title: String, detail: String, items: List<String>) {
    PageHeading(theme, eyebrow, title, detail)
    PanelCard(theme) {
        Text("IN DEVELOPMENT", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Spacer(Modifier.height(9.dp))
        items.forEach {
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("◈", color = theme.accent)
                Spacer(Modifier.width(10.dp))
                Text(it, color = Color.White, fontSize = 12.sp)
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text("This screen follows the Oxide Edge OS workspace layout. Full service integration remains in development.", color = theme.muted, fontSize = 11.sp, lineHeight = 17.sp)
}

@Composable
private fun StorageScreen(theme: OxideTheme, workspace: File, fileCount: Int) {
    PageHeading(theme, "COGFS / STORAGE", "Storage & health", "A view of the current Android app workspace.")
    StatCard(theme, "VISIBLE ENTRIES", fileCount.toString())
    Spacer(Modifier.height(10.dp))
    PanelCard(theme) {
        Text("WORKSPACE LOCATION", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text(workspace.absolutePath, color = Color.White, fontSize = 11.sp)
        Spacer(Modifier.height(14.dp))
        Text("STORAGE SCOPE", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Files currently use private app storage. Shared Android folders need Storage Access Framework integration.", color = theme.muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
    Spacer(Modifier.height(10.dp))
    PlaceholderScreen(theme, "COGFS / HEALTH", "Integrity checks", "Full CogFS storage diagnostics are not connected to this screen yet.", listOf("Virtual mount overview", "Payload inventory", "Integrity scan"))
}

@Composable
private fun SettingsScreen(theme: OxideTheme, engineVersion: String, workspace: File) {
    PageHeading(theme, "SYSTEM / CONFIGURATION", "Settings", "Oxide Edge OS environment and engine details.")
    PanelCard(theme) {
        InfoLine(theme, "Rust engine", engineVersion)
        InfoLine(theme, "Platform", "Android")
        InfoLine(theme, "Filesystem", "RustDeskFS app workspace")
        InfoLine(theme, "Workspace", workspace.absolutePath)
        InfoLine(theme, "Appearance", "Use Themes to change the active palette")
    }
    Spacer(Modifier.height(10.dp))
    PlaceholderScreen(theme, "ANDROID / PERMISSIONS", "Device access", "Shared storage access is not enabled in this build.", listOf("Android document picker", "Shared folder permissions", "Persistent workspace settings"))
}

@Composable
private fun InfoLine(theme: OxideTheme, label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text(label.uppercase(), color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(3.dp))
        Text(value, color = theme.muted, fontSize = 11.sp)
    }
    HorizontalDivider(color = theme.border.copy(alpha = 0.45f))
}

@Composable
private fun AppsScreen(theme: OxideTheme, onOpen: (String) -> Unit) {
    PageHeading(theme, "OXIDE EDGE OS / APPLICATIONS", "App launcher", "Open a workspace section.")
    listOf(
        Triple("Files", "Browse and create workspace files", "▤"),
        Triple("Shell", "Egui Shell command workspace", ">_"),
        Triple("Storage", "Storage and integrity overview", "▦"),
        Triple("Settings", "System configuration", "⚙"),
        Triple("System", "Operating system information", "ⓘ"),
        Triple("Themes", "Appearance and palette manager", "◐")
    ).forEach { (name, detail, glyph) ->
        PanelCard(theme, Modifier.clickable { onOpen(name) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(glyph, color = theme.accent, fontSize = 22.sp)
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(detail, color = theme.muted, fontSize = 11.sp)
                }
                Text("›", color = theme.accent, fontSize = 22.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SystemScreen(theme: OxideTheme, engineVersion: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var telemetry by remember { mutableStateOf(emptyMap<String, String>()) }
    var telemetryError by remember { mutableStateOf("") }
    var refreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshTick) {
        runCatching {
            RustBridge.nativeSystemInfo(
                "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
                android.os.Build.VERSION.RELEASE ?: "Unknown",
                android.os.Build.VERSION.SDK_INT.toString(),
                android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown",
                context.packageName,
                context.filesDir.absolutePath
            )
        }.onSuccess { raw ->
            telemetry = raw.lineSequence().mapNotNull { line ->
                val pair = line.split("\\t", limit = 2)
                if (pair.size == 2) pair[0] to pair[1] else null
            }.toMap()
            telemetryError = ""
        }.onFailure { telemetryError = it.message ?: "Rust telemetry failed" }
        kotlinx.coroutines.delay(5_000)
        refreshTick++
    }

    fun value(key: String) = telemetry[key] ?: "Reading…"
    fun amount(key: String) = telemetry[key]?.toLongOrNull() ?: 0L
    fun bytes(key: String) = android.text.format.Formatter.formatShortFileSize(context, amount(key))
    fun uptime(): String {
        val s = amount("uptime")
        return "%dd %dh %dm".format(s / 86400, (s % 86400) / 3600, (s % 3600) / 60)
    }
    val ramTotal = amount("ram_total")
    val ramUsed = amount("ram_used")
    val diskTotal = amount("storage_total")
    val diskUsed = amount("storage_used")
    val ramRatio = if (ramTotal > 0) ramUsed.toFloat() / ramTotal else 0f
    val diskRatio = if (diskTotal > 0) diskUsed.toFloat() / diskTotal else 0f

    PageHeading(theme, "OXIDE EDGE OS / RUST TELEMETRY", "System information", "Live device readings collected by the Rust engine.")
    Text(
        if (telemetryError.isEmpty()) "RUST ENGINE · LIVE · REFRESHES EVERY 5 SECONDS" else "RUST TELEMETRY ERROR",
        color = if (telemetryError.isEmpty()) theme.accent else Color(0xFFFF7777),
        fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
    )
    if (telemetryError.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        Text(telemetryError, color = Color(0xFFFF9999), fontSize = 11.sp)
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        StatCard(theme, "RAM USED", bytes("ram_used"), Modifier.weight(1f))
        StatCard(theme, "STORAGE USED", bytes("storage_used"), Modifier.weight(1f))
    }
    Spacer(Modifier.height(9.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        StatCard(theme, "CPU CORES", value("cpu_cores"), Modifier.weight(1f))
        StatCard(theme, "SYSTEM UPTIME", uptime(), Modifier.weight(1f))
    }
    Spacer(Modifier.height(12.dp))
    PanelCard(theme) {
        Text("MEMORY", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { ramRatio.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = theme.accent, trackColor = theme.panelAlt
        )
        Spacer(Modifier.height(7.dp))
        Text("${bytes("ram_used")} used · ${bytes("ram_available")} available · ${bytes("ram_total")} total", color = theme.muted, fontSize = 11.sp)
        Spacer(Modifier.height(15.dp))
        Text("APP STORAGE VOLUME", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { diskRatio.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = theme.accent, trackColor = theme.panelAlt
        )
        Spacer(Modifier.height(7.dp))
        Text("${bytes("storage_used")} used · ${bytes("storage_available")} available · ${bytes("storage_total")} total", color = theme.muted, fontSize = 11.sp)
    }
    Spacer(Modifier.height(12.dp))
    PanelCard(theme) {
        Text("DEVICE & ANDROID", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(8.dp))
        InfoLine(theme, "Device", value("device"))
        InfoLine(theme, "Android release", value("android"))
        InfoLine(theme, "Android SDK", value("sdk"))
        InfoLine(theme, "CPU architecture", value("abi"))
        InfoLine(theme, "CPU model", telemetry["cpu_model"]?.ifBlank { "Not exposed by kernel" } ?: "Reading…")
        InfoLine(theme, "Kernel", telemetry["kernel"]?.ifBlank { "Unavailable" } ?: "Reading…")
    }
    Spacer(Modifier.height(12.dp))
    PanelCard(theme) {
        Text("OXIDE EDGE OS ENGINE", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(8.dp))
        InfoLine(theme, "Native engine", telemetry["engine"] ?: engineVersion)
        InfoLine(theme, "Filesystem", "OxideFS · rust-vfs 0.13")
        InfoLine(theme, "Workspace", value("workspace"))
        InfoLine(theme, "Application package", value("package"))
    }
}
@Composable
private fun ThemesScreen(theme: OxideTheme, selected: Int, onSelect: (Int) -> Unit) {
    PageHeading(theme, "PERSONALIZATION / THEMES", "Theme manager", "Choose an Oxide Edge OS appearance.")
    Text("ACTIVE THEME: ${theme.name.uppercase()}", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
    Spacer(Modifier.height(10.dp))
    palettes.forEachIndexed { index, palette ->
        PanelCard(theme, Modifier.clickable { onSelect(index) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(palette.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(when (palette.name) {
                        "Rustio" -> "Graphite, copper and warm amber"
                        "Midnight" -> "Deep navy with electric blue"
                        "Forest" -> "Dark evergreen with mint"
                        else -> "Charcoal with soft violet"
                    }, color = theme.muted, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(palette.bg, palette.panel, palette.accent, palette.muted).forEach { swatch ->
                        Box(Modifier.size(17.dp).background(swatch, RoundedCornerShape(5.dp)))
                    }
                }
                Spacer(Modifier.width(9.dp))
                Text(if (selected == index) "●" else "○", color = palette.accent, fontSize = 18.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
