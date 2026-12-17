package com.oxideedgeos.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class OxideAppEntry(
    val name: String,
    val description: String,
    val icon: String,
    val destination: String
)

@Composable
fun AppsScreen(theme: OxideTheme, onOpen: (String) -> Unit) {
    val apps = listOf(
        OxideAppEntry("Shell", "Native Rust command workspace", "shell", "Shell"),
        OxideAppEntry("Files", "Browse your Oxide workspace", "files", "Files"),
        OxideAppEntry("Storage", "Inspect workspace storage", "storage", "Storage"),
        OxideAppEntry("System", "View engine and device status", "system", "System"),
        OxideAppEntry("Settings", "Configure your Oxide environment", "settings", "Settings"),
        OxideAppEntry("Themes", "Customize the Rustio appearance", "themes", "Themes")
    )

    PageHeading(theme, "OXIDE EDGE OS / APPLICATIONS", "Oxide applications", "Your system tools and apps live here.")

    RustioPanel(theme) {
        Column(Modifier.fillMaxWidth().padding(15.dp)) {
            Text("NATIVE WORKSPACE", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Spacer(Modifier.height(5.dp))
            Text("Only Oxide applications appear in this space.", color = theme.muted, fontSize = 12.sp)
        }
    }
    Spacer(Modifier.height(12.dp))
    apps.forEach { app ->
        RustioPanel(theme, Modifier.clickable { onOpen(app.destination) }) {
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp).background(theme.selected, androidx.compose.foundation.shape.RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    OxideIcon(app.icon, theme, size = 26.dp)
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.name, color = Color(0xFFF1F4FA), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(app.description, color = theme.muted, fontSize = 11.sp)
                }
                OxideIcon("launch", theme, size = 20.dp)
            }
        }
        Spacer(Modifier.height(9.dp))
    }
}
