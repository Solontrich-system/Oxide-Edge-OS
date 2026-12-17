package com.oxideedgeos.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AppsScreen(theme: OxideTheme, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val manager = remember(context) { AndroidAppManager(context) }
    val rustManagers = remember(context) { OxideRustManagers(context) }
    var apps by remember { mutableStateOf(manager.listLaunchableApps()) }
    var message by remember { mutableStateOf("Apps installed on this device") }

    LaunchedEffect(apps) { rustManagers.registerInstalledApps(apps) }

    PageHeading(theme, "OXIDE EDGE OS / APPLICATIONS", "App launcher", "Launch apps installed on your Android device.")

    Text(message, color = theme.muted, fontSize = 11.sp)
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { apps = manager.listLaunchableApps(); message = "App list refreshed" }) {
            OxideIcon("refresh", theme, size = 17.dp)
            Spacer(Modifier.width(5.dp))
            Text("Refresh")
        }
        OutlinedButton(onClick = { onOpen("Files") }) {
            OxideIcon("files", theme, size = 17.dp)
            Spacer(Modifier.width(5.dp))
            Text("Open Files")
        }
    }
    Spacer(Modifier.height(10.dp))

    if (apps.isEmpty()) {
        Text("No launchable apps were found.", color = Color.White)
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(apps, key = { it.packageName }) { app ->
                Surface(color = theme.panel, shape = MaterialTheme.shapes.medium, border = androidx.compose.foundation.BorderStroke(1.dp, theme.border.copy(alpha = 0.55f))) {
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            val registered = RustBridge.nativeRegisterApp(app.packageName, app.label, app.packageName, true, false)
                            val launched = registered && manager.launch(app.packageName)
                            if (launched) RustBridge.nativeRequestAppOperation(app.packageName, "launch")
                            message = if (launched) "Opened " + app.label else "Unable to open " + app.label
                        }.padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OxideIcon("apps", theme, size = 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.label, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(app.packageName, color = theme.muted, fontSize = 10.sp)
                        }
                        OxideIcon("launch", theme, size = 18.dp)
                    }
                }
            }
        }
    }
}
