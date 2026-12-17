package com.oxideedgeos.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

private val sections = listOf("Home", "Files", "Shell", "Storage", "Settings", "Apps", "System", "Themes")
private val sectionMarks = listOf("⌂", "▤", ">_", "▦", "⚙", "◈", "ⓘ", "◐")

@Composable
fun OxideEdgeOsApp(
    workspace: File,
    engineVersion: String,
    theme: OxideTheme,
    themeIndex: Int,
    onThemeChange: (Int) -> Unit
) {
    val context = LocalContext.current
    val notificationCenter = remember(context) { OxideNotifications(context) }
    val preferences = remember(context) { OxidePreferences(context) }
    
    var section by remember { mutableStateOf("Home") }
    LaunchedEffect(section) {
        val opened = runCatching { RustBridge.nativeOpenWindow(section, section, 0, 0, 900, 650) }.getOrDefault(false)
        if (!opened) runCatching { RustBridge.nativeWindowAction(section, "focus", 900, 650) }
    }
    var files by remember { mutableStateOf(emptyList<String>()) }
    var newFile by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("Oxide Edge OS workspace ready") }

    fun refreshFiles() {
        val listing = runCatching {
            RustBridge.nativeListFiles(workspace.absolutePath)
        }.getOrElse { "ERROR\t${it.message}" }
        files = listing.lineSequence().filter { it.isNotBlank() }.toList()
        notice = if (listing.startsWith("ERROR")) listing else "Oxide Edge OS workspace refreshed"
    }

    LaunchedEffect(Unit) {
        refreshFiles()
    }

    LaunchedEffect(section) {
        if (section == "Files") refreshFiles()
    }

    Column(Modifier.fillMaxSize().background(theme.bg)) {
        Column(Modifier.fillMaxWidth().background(theme.panel).padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.oxide_edge_logo),
                    contentDescription = "Oxide Edge OS logo",
                    modifier = Modifier.size(40.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text("OXIDE EDGE OS", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                    Text("BUILT BY SOLONTRICH", color = theme.muted, fontSize = 9.sp, letterSpacing = 1.4.sp)
                }
                Surface(color = theme.selected, shape = RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, theme.border)) {
                    Text("ANDROID", Modifier.padding(horizontal = 11.dp, vertical = 7.dp), color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).background(theme.accent, RoundedCornerShape(50)))
                Spacer(Modifier.width(7.dp))
                Text("OXIDE EDGE OS WORKSPACE", color = theme.muted, fontSize = 10.sp, letterSpacing = 1.3.sp)
                Spacer(Modifier.weight(1f))
                Text(sections.getOrElse(sections.indexOf(section)) { "HOME" }.uppercase(), color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            Modifier.fillMaxWidth().background(theme.panel).horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            sections.forEachIndexed { index, item ->
                val active = section == item
                Surface(
                    color = if (active) theme.selected else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    border = if (active) androidx.compose.foundation.BorderStroke(1.dp, theme.border) else null,
                    modifier = Modifier.clickable { section = item }
                ) {
                    Row(Modifier.padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(sectionMarks[index], color = if (active) theme.accent else theme.muted, fontSize = 14.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(item, color = if (active) Color.White else theme.muted, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }

        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            when (section) {
                "Home" -> HomeScreen(theme, workspace, files.size, notice, onOpen = { section = it; if (it == "Files") refreshFiles() })
                "Files" -> FilesScreen(theme, files, newFile, { newFile = it }, {
                    val name = newFile.trim()
                    if (name.isNotEmpty() && runCatching { RustBridge.nativeCreateFile(workspace.absolutePath, name) }.getOrDefault(false)) {
                        newFile = ""
                        refreshFiles()
                        if (preferences.notificationsEnabled) notificationCenter.postFromRust("File created", name)
                    } else notice = "File creation failed. Check the file name."
                }, notice)
                "Shell" -> ShellScreen(theme)
                "Storage" -> StorageScreen(theme, workspace, files.size)
                "Settings" -> SettingsScreen(theme, engineVersion, workspace)
                "Apps" -> AppsScreen(theme) { target -> if (target == "Files") { section = target; refreshFiles() } else section = target }
                "System" -> SystemScreen(theme, engineVersion)
                "Themes" -> ThemesScreen(theme, themeIndex, onThemeChange)
            }
        }

        Column(Modifier.fillMaxWidth().background(theme.panel).padding(horizontal = 14.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(theme.accent, RoundedCornerShape(50)))
                Spacer(Modifier.width(7.dp))
                Text(notice, color = theme.muted, fontSize = 10.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("RUST ENGINE", color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }
    }
}

