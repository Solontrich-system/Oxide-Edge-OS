package com.oxideedgeos.app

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

@Composable
fun FilesScreen(theme: OxideTheme, files: List<String>, newFile: String, onName: (String) -> Unit, onCreate: () -> Unit, notice: String) {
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
        Button(onClick = onCreate, colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.bg), shape = RoundedCornerShape(10.dp)) {
            OxideIcon("add", theme, size = 17.dp)
            Spacer(Modifier.width(5.dp))
            Text("Create")
        }
    }
    Spacer(Modifier.height(12.dp))
    PanelCard(theme) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OxideIcon("files", theme, size = 17.dp)
            Spacer(Modifier.width(8.dp))
            Text("WORKSPACE CONTENTS", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        }
        Spacer(Modifier.height(10.dp))
        if (files.isEmpty()) Text("No files in this folder yet.", color = theme.muted, fontSize = 12.sp)
        files.forEach { line ->
            val parts = line.split("\t")
            val error = parts.firstOrNull() == "ERROR"
            val directory = parts.firstOrNull() == "DIR"
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                OxideIcon(if (error) "error" else if (directory) "folder" else "files", theme, size = 19.dp)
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
