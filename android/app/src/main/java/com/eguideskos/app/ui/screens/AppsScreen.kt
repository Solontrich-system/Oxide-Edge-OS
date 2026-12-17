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
