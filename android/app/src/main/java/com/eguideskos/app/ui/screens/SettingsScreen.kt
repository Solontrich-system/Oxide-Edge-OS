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
