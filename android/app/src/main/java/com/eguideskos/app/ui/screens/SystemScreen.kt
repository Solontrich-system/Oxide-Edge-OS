package com.eguideskos.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import java.io.File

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
                val pair = line.split("\t", limit = 2)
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
