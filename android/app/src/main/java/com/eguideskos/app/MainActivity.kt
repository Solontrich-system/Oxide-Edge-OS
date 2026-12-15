package com.eguideskos.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

private val Ink = Color(0xFF101820)
private val Panel = Color(0xFF1B2935)
private val Panel2 = Color(0xFF243746)
private val Mint = Color(0xFF83E0C1)
private val Muted = Color(0xFF9EB1BE)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(16, 24, 32)
        window.navigationBarColor = android.graphics.Color.rgb(16, 24, 32)
        val workspace = File(filesDir, "workspace").apply { mkdirs() }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Ink, surface = Panel, primary = Mint, onBackground = Color.White, onSurface = Color.White)) {
                DeskHome(workspace, runCatching { RustBridge.nativeVersion() }.getOrDefault("Rust engine unavailable"))
            }
        }
    }
}

@Composable
private fun DeskHome(workspace: File, engineVersion: String) {
    var section by remember { mutableStateOf("Home") }
    var files by remember { mutableStateOf(emptyList<String>()) }
    var newFile by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Engine ready") }

    fun refresh() {
        val listing = runCatching { RustBridge.nativeListFiles(workspace.absolutePath) }.getOrElse { "ERROR\t${it.message}" }
        files = listing.lineSequence().filter { it.isNotBlank() }.toList()
        status = if (listing.startsWith("ERROR")) listing else "Workspace synced by RustDeskFS"
    }
    LaunchedEffect(section) { if (section == "Files") refresh() }

    Column(Modifier.fillMaxSize().background(Ink).padding(horizontal = 18.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("EGUI / DESK", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Egui Desk OS", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
            Surface(color = Panel2, shape = RoundedCornerShape(50)) {
                Text("ANDROID", Modifier.padding(horizontal = 14.dp, vertical = 8.dp), color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Home", "Files", "Apps", "Settings").forEach { item ->
                Surface(color = if (section == item) Mint else Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).clickable { section = item }) {
                    Text(item, Modifier.padding(vertical = 13.dp), color = if (section == item) Ink else Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        when (section) {
            "Home" -> {
                Surface(color = Panel, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp)) {
                        Text("YOUR POCKET DESKTOP", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                        Spacer(Modifier.height(10.dp))
                        Text("A workspace built for touch.", fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Rust runs the core. Compose draws the Android interface.", color = Muted, fontSize = 14.sp)
                        Spacer(Modifier.height(18.dp))
                        Button(onClick = { section = "Files" }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("Open file manager") }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("WORKSPACE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(10.dp))
                listOf("Files" to "Browse your RustDeskFS workspace", "Apps" to "Your desktop app launcher", "Settings" to "Engine and device details").forEach { (title, detail) ->
                    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp).clickable { section = title }) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(title, color = Mint, fontWeight = FontWeight.Bold, modifier = Modifier.width(82.dp))
                            Text(detail, color = Muted, fontSize = 13.sp)
                        }
                    }
                }
            }
            "Files" -> {
                Text("RUSTDESKFS", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Private app workspace", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(value = newFile, onValueChange = { newFile = it }, modifier = Modifier.weight(1f).background(Panel, RoundedCornerShape(12.dp)).padding(15.dp), singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp), decorationBox = { inner -> if (newFile.isEmpty()) Text("New file name", color = Muted); inner() })
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        if (newFile.isNotBlank() && runCatching { RustBridge.nativeCreateFile(workspace.absolutePath, newFile) }.getOrDefault(false)) { newFile = ""; refresh() }
                        else status = "File creation failed. Use a simple file name."
                    }) { Text("Create") }
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(Modifier.weight(1f)) {
                    items(files) { line ->
                        val parts = line.split("\t")
                        val error = parts.firstOrNull() == "ERROR"
                        Surface(color = Panel, shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp)) {
                            Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (error) "!" else if (parts.firstOrNull() == "DIR") "▰" else "▤", color = Mint, fontSize = 18.sp)
                                Spacer(Modifier.width(12.dp))
                                Text(parts.getOrElse(1) { line }, modifier = Modifier.weight(1f), fontSize = 14.sp)
                                Text(parts.getOrNull(2) ?: "", color = Muted, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Text(status, color = Muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 10.dp))
            }
            "Apps" -> {
                Text("APP LAUNCHER", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(12.dp))
                listOf("Files" to "RustDeskFS file manager", "Terminal" to "Rust command console · planned", "Editor" to "Touch text editor · planned", "Settings" to "Device and workspace settings").forEach { (name, detail) ->
                    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp).clickable { if (name == "Files") section = "Files" }) {
                        Column(Modifier.padding(17.dp)) { Text(name, color = Color.White, fontWeight = FontWeight.Bold); Text(detail, color = Muted, fontSize = 12.sp) }
                    }
                }
            }
            else -> {
                Text("SYSTEM", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(12.dp))
                Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(17.dp)) {
                        Text("Rust engine", fontWeight = FontWeight.Bold)
                        Text(engineVersion, color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(14.dp))
                        Text("Storage", fontWeight = FontWeight.Bold)
                        Text(workspace.absolutePath, color = Muted, fontSize = 11.sp)
                        Spacer(Modifier.height(14.dp))
                        Text("Android access", fontWeight = FontWeight.Bold)
                        Text("Files stay inside app storage. Shared folders need Android's document picker integration.", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("●  $status", color = Muted, fontSize = 10.sp, modifier = Modifier.padding(bottom = 10.dp))
    }
}
