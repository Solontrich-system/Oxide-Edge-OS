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
