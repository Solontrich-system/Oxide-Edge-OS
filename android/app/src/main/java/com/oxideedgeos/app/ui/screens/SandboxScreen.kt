package com.oxideedgeos.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SandboxScreen(theme: OxideTheme, workspace: File) {
    val manager = remember(workspace) { WorkspaceManager(workspace).also { it.initialize() } }
    val scope = rememberCoroutineScope()
    var refresh by remember { mutableIntStateOf(0) }
    var validation by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val installedApps = remember(refresh, manager) { manager.installedApplications() }
    val sandboxes = remember(refresh, manager) { manager.sandboxDirectories() }
    val totalBytes = remember(refresh, manager) { manager.directoryBytes(manager.sandboxesDirectory) }

    PageHeading(
        theme,
        "OXIDE EDGE OS / SECURITY",
        "Oxide Sandbox",
        "Manage isolated application storage and runtime data."
    )

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard(theme, "INSTALLED WASM APPS", installedApps.size.toString(), Modifier.weight(1f))
        StatCard(theme, "SANDBOXES", sandboxes.size.toString(), Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    PanelCard(theme) {
        Text("SANDBOX MANAGER", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(8.dp))
        Text("Storage used: ${formatBytes(totalBytes)}", color = Color.White, fontSize = 13.sp)
        Text("Workspace: ${workspace.absolutePath}", color = theme.muted, fontSize = 10.sp)
        Spacer(Modifier.height(10.dp))
        Text(
            "Each application receives separate files, cache, and configuration folders.",
            color = theme.muted,
            fontSize = 11.sp,
            lineHeight = 17.sp
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = { refresh++ }) {
            OxideIcon("refresh", theme, size = 16.dp)
            Spacer(Modifier.width(6.dp))
            Text("Refresh")
        }
    }

    Spacer(Modifier.height(12.dp))
    PanelCard(theme) {
        Text("INSTALLED WASM APPLICATIONS", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        Spacer(Modifier.height(8.dp))
        if (installedApps.isEmpty()) {
            Text("No WASM applications installed yet.", color = theme.muted, fontSize = 12.sp)
            Text("Import a signed app package into workspace/apps.", color = theme.muted, fontSize = 10.sp)
        } else {
            installedApps.forEach { app ->
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    OxideIcon("apps", theme)
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(app.id, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("app.wasm · ${formatBytes(app.wasmBytes)}", color = theme.muted, fontSize = 10.sp)
                        validation[app.id]?.let { result ->
                            Text(result, color = if (result.startsWith("OK")) theme.accent else Color(0xFFFF7777), fontSize = 10.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val wasm = File(app.manifest.parentFile, "app.wasm")
                            validation = validation + (app.id to "Checking module…")
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching { RustBridge.nativeValidateWasm(wasm.absolutePath) }
                                        .getOrElse { "ERROR\\t${it.message ?: "Validation failed"}" }
                                }
                                validation = validation + (app.id to result.substringAfter('\\t'))
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Validate", fontSize = 10.sp)
                    }
                }
                HorizontalDivider(color = theme.border.copy(alpha = 0.5f))
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    PanelCard(theme) {
        Text("ISOLATED APP STORAGE", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        Spacer(Modifier.height(8.dp))
        if (sandboxes.isEmpty()) {
            Text("Sandbox folders appear when applications are installed.", color = theme.muted, fontSize = 12.sp)
        } else {
            sandboxes.forEach { sandbox ->
                val bytes = remember(refresh, sandbox) { manager.directoryBytes(sandbox) }
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    OxideIcon("shield", theme)
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(sandbox.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("files · cache · config", color = theme.muted, fontSize = 10.sp)
                    }
                    Text(formatBytes(bytes), color = theme.muted, fontSize = 10.sp)
                }
                HorizontalDivider(color = theme.border.copy(alpha = 0.5f))
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    PanelCard(theme) {
        Text("SECURITY STATUS", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        Spacer(Modifier.height(8.dp))
        SecurityLine(theme, "Workspace isolation", "App-private Android storage")
        SecurityLine(theme, "App data", "Separate directory per app")
        SecurityLine(theme, "External access", "No broad storage permission")
        SecurityLine(theme, "WASM engine", "Wasmi validation and execution core added")
        SecurityLine(theme, "App launch", "Publisher signature checks still required")
    }
}

@Composable
private fun SecurityLine(theme: OxideTheme, title: String, detail: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        OxideIcon("check", theme, size = 16.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = theme.muted, fontSize = 10.sp)
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> String.format("%.1f MB", bytes / (1024f * 1024f))
}
