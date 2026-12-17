package com.oxideedgeos.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

@Composable
fun SettingsScreen(theme: OxideTheme, engineVersion: String, workspace: File) {
    val context = LocalContext.current
    val preferences = remember(context) { OxidePreferences(context) }
    val rustManagers = remember(context) { OxideRustManagers(context) }
    var notificationsEnabled by remember { mutableStateOf(preferences.notificationsEnabled) }
    var launchOnStartup by remember { mutableStateOf(preferences.launchOnStartup) }

    PageHeading(theme, "SYSTEM / CONFIGURATION", "Settings", "Manage local Oxide Edge OS preferences.")
    PanelCard(theme) {
        InfoLine(theme, "Rust engine", engineVersion)
        InfoLine(theme, "Platform", "Android")
        InfoLine(theme, "Filesystem", "Rust workspace")
        InfoLine(theme, "Workspace", workspace.absolutePath)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("Notifications", color = Color.White)
                Text("Allow workspace event alerts", color = theme.muted, fontSize = 11.sp)
            }
            Switch(checked = notificationsEnabled, onCheckedChange = {
                notificationsEnabled = it
                preferences.notificationsEnabled = it
                rustManagers.savePreference("notifications.enabled", it.toString())
            })
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("Launch on startup", color = Color.White)
                Text("Save your startup preference", color = theme.muted, fontSize = 11.sp)
            }
            Switch(checked = launchOnStartup, onCheckedChange = {
                launchOnStartup = it
                preferences.launchOnStartup = it
                rustManagers.savePreference("startup.enabled", it.toString())
            })
        }
        Spacer(Modifier.height(8.dp))
        Text("Theme selection lives in the Themes section.", color = theme.muted, fontSize = 11.sp)
    }
    Spacer(Modifier.height(10.dp))
    PlaceholderScreen(theme, "ANDROID / PERMISSIONS", "Device access", "Shared storage access still needs setup.", listOf("Android document picker", "Shared folder permissions", "Persistent workspace settings"))
}
