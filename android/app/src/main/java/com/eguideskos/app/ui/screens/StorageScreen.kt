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
