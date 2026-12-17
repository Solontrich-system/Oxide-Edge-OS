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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

private val bottomSections = listOf("Home", "Files", "Apps", "More")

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
    var moreExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(section) {
        val opened = runCatching { RustBridge.nativeOpenWindow(section, section, 0, 0, 900, 650) }.getOrDefault(false)
        if (!opened) runCatching { RustBridge.nativeWindowAction(section, "focus", 900, 650) }
    }
    var files by remember { mutableStateOf(emptyList<String>()) }
    var newFile by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("Oxide Edge OS workspace ready") }

    fun refreshFiles() {
        val listing = runCatching { RustBridge.nativeListFiles(workspace.absolutePath) }
            .getOrElse { "ERROR\t${it.message}" }
        files = listing.lineSequence().filter { it.isNotBlank() }.toList()
        notice = if (listing.startsWith("ERROR")) listing else "Oxide Edge OS workspace refreshed"
    }

    LaunchedEffect(Unit) { refreshFiles() }
    LaunchedEffect(section) { if (section == "Files") refreshFiles() }

    Column(Modifier.fillMaxSize().background(theme.bg)) {
        Column(Modifier.fillMaxWidth().background(theme.bg).padding(start = 22.dp, end = 18.dp, top = 12.dp, bottom = 13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.oxide_edge_logo),
                    contentDescription = "Oxide Edge OS logo",
                    modifier = Modifier.size(58.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(buildAnnotatedString {
                        append("Oxide ")
                        withStyle(SpanStyle(color = theme.accent)) { append("Edge") }
                        append(" OS")
                    }, color = Color(0xFFF1F4FA), fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    val slogan = remember { runCatching { RustBridge.nativeSlogan() }.getOrDefault("Beyond Limits. Built in Rust.") }
                    Text(slogan, color = theme.muted, fontSize = 9.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.35.sp)
                }
                IconButton(onClick = { section = "Settings" }) {
                    OxideIcon("settings", theme, size = 25.dp)
                }
            }
        }

        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 7.dp)) {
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
                "Sandbox" -> SandboxScreen(theme, workspace)
                "Storage" -> StorageScreen(theme, workspace, files.size)
                "Settings" -> SettingsScreen(theme, engineVersion, workspace)
                "Apps" -> AppsScreen(theme) { target -> section = target }
                "System" -> SystemScreen(theme, engineVersion)
                "Themes" -> ThemesScreen(theme, themeIndex, onThemeChange)
            }
        }

        Column(Modifier.fillMaxWidth().background(Color(0xFF0C1217)).border(BorderStroke(0.7.dp, theme.border)).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                bottomSections.forEach { item ->
                    val destination = if (item == "More") "Storage" else item
                    val active = section == destination || (item == "More" && section in listOf("Storage", "Settings", "System", "Themes"))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Column(
                            Modifier.clickable {
                                if (item == "More") moreExpanded = true else section = destination
                            },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(Modifier.width(42.dp).height(3.dp).background(if (active) theme.accent else Color.Transparent, RoundedCornerShape(50)))
                            Spacer(Modifier.height(6.dp))
                            OxideIcon(item, theme, size = 23.dp)
                            Spacer(Modifier.height(3.dp))
                            Text(item, color = if (active) Color.White else theme.muted, fontSize = 10.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                        }
                        if (item == "More") {
                            DropdownMenu(expanded = moreExpanded, onDismissRequest = { moreExpanded = false }) {
                                listOf("Storage", "Settings", "System", "Themes").forEach { target ->
                                    DropdownMenuItem(
                                        text = { Text(target) },
                                        leadingIcon = { OxideIcon(target, theme) },
                                        onClick = { section = target; moreExpanded = false }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
