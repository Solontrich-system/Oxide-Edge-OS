package com.eguideskos.app

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.documentfile.provider.DocumentFile
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

private data class OxideTheme(
    val name: String,
    val bg: Color,
    val panel: Color,
    val panelAlt: Color,
    val accent: Color,
    val muted: Color,
    val selected: Color,
    val border: Color
)

private val palettes = listOf(
    OxideTheme("Rust Dark", Color(0xFF080B0F), Color(0xFF111820), Color(0xFF1A252E), Color(0xFFFF6A00), Color(0xFFAAB6C2), Color(0xFF382013), Color(0xFF55331F))
)

private val sections = listOf("Home", "Desktop", "Files", "Shared", "Shell", "Storage", "Settings", "Apps", "System", "Themes")
private val sectionMarks = listOf("⌂", "▦", "▤", "▣", ">_", "▦", "⚙", "◈", "ⓘ", "◐")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val legacyWorkspace = File(filesDir, "workspace")
        val workspace = File(filesDir, "oxide-edge-os")
        if (!workspace.exists() && legacyWorkspace.exists()) {
            legacyWorkspace.renameTo(workspace)
        }
        workspace.mkdirs()
        val prefs = getSharedPreferences("egui_desk_os", MODE_PRIVATE)
        val legacyPrefs = getSharedPreferences("cogdesk", MODE_PRIVATE)
        setContent {
            var themeIndex by remember { mutableIntStateOf(0) }
            val theme = palettes[themeIndex]
            SideEffect {
                window.statusBarColor = theme.bg.toArgbInt()
                window.navigationBarColor = theme.bg.toArgbInt()
            }
            MaterialTheme(colorScheme = darkColorScheme(
                background = theme.bg,
                surface = theme.panel,
                primary = theme.accent,
                onPrimary = theme.bg,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                OxideEdgeOsApp(
                    workspace = workspace,
                    engineVersion = runCatching { RustBridge.nativeVersion() }.getOrDefault("Rust engine unavailable"),
                    theme = theme,
                    themeIndex = themeIndex,
                    onThemeChange = {
                        themeIndex = it
                        prefs.edit().putInt("theme", it).apply()
                    }
                )
            }
        }
    }
}

private fun Color.toArgbInt(): Int =
    android.graphics.Color.rgb((red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())

@Composable
private fun OxideEdgeOsApp(
    workspace: File,
    engineVersion: String,
    theme: OxideTheme,
    themeIndex: Int,
    onThemeChange: (Int) -> Unit
) {
    var section by remember { mutableStateOf("Home") }
    var files by remember { mutableStateOf(emptyList<String>()) }
    var currentDirectory by remember { mutableStateOf("") }
    var sharedTreeUri by remember { mutableStateOf("") }
    val context = LocalContext.current
    val sharedPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
            sharedTreeUri = uri.toString()
            context.getSharedPreferences("oxide_storage", android.content.Context.MODE_PRIVATE).edit().putString("tree_uri", sharedTreeUri).apply()
        }
    }
    LaunchedEffect(Unit) { sharedTreeUri = context.getSharedPreferences("oxide_storage", android.content.Context.MODE_PRIVATE).getString("tree_uri", "") ?: "" }
    var newFile by remember { mutableStateOf("") }
    var selectedFile by remember { mutableStateOf("") }
    var editorText by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("Oxide Edge OS workspace ready") }

    fun refreshFiles() {
        val listing = runCatching {
            RustBridge.nativeListDirectory(workspace.absolutePath, currentDirectory)
        }.getOrElse { "ERROR\t${it.message}" }
        files = listing.lineSequence().filter { it.isNotBlank() }.toList()
        notice = if (listing.startsWith("ERROR")) listing else "Oxide Edge OS workspace refreshed"
    }

    LaunchedEffect(section) {
        if (section == "Files") refreshFiles()
    }

    Column(Modifier.fillMaxSize().background(theme.bg)) {
        Column(Modifier.fillMaxWidth().background(theme.panel).padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("◈", color = theme.accent, fontSize = 25.sp, fontWeight = FontWeight.Bold)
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

        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            when (section) {
                "Desktop" -> OxideDesktop(
                    background = theme.bg,
                    panel = theme.panel,
                    accent = theme.accent,
                    muted = theme.muted,
                    border = theme.border,
                    onOpenFiles = { section = "Files"; refreshFiles() },
                    onOpenSettings = { section = "Settings" }
                )
                "Home" -> RustDashboardScreen(workspace, files.size, notice, onOpen = { section = it; if (it == "Files") refreshFiles() })
                "Files" -> FilesScreen(
                    theme, files, currentDirectory, { target -> currentDirectory = target; selectedFile = "" }, newFile, { newFile = it }, {
                        val name = newFile.trim()
                        if (name.isNotEmpty() && runCatching { RustBridge.nativeCreateFile(workspace.absolutePath, listOf(currentDirectory, name).filter { it.isNotEmpty() }.joinToString("/")) }.getOrDefault(false)) {
                            newFile = ""
                            refreshFiles()
                            notice = "File created in CogFS"
                        } else notice = "File creation failed. Check the file name."
                    }, notice, selectedFile, editorText,
                    { name ->
                        val result = runCatching { RustBridge.nativeReadFile(workspace.absolutePath, listOf(currentDirectory, name).filter { it.isNotEmpty() }.joinToString("/")) }.getOrElse { "ERROR: ${it.message}" }
                        if (result.startsWith("ERROR")) notice = result else {
                            selectedFile = name
                            editorText = result
                            notice = "Editing $name"
                        }
                    },
                    { editorText = it },
                    {
                        val saved = runCatching { RustBridge.nativeWriteFile(workspace.absolutePath, listOf(currentDirectory, selectedFile).filter { it.isNotEmpty() }.joinToString("/"), editorText) }.getOrDefault(false)
                        notice = if (saved) "Saved $selectedFile through CogFS" else "Could not save $selectedFile"
                        if (saved) refreshFiles()
                    },
                    {
                        val deleted = runCatching { RustBridge.nativeDeleteFile(workspace.absolutePath, listOf(currentDirectory, selectedFile).filter { it.isNotEmpty() }.joinToString("/")) }.getOrDefault(false)
                        notice = if (deleted) "Deleted $selectedFile" else "Could not delete $selectedFile"
                        if (deleted) { selectedFile = ""; editorText = ""; refreshFiles() }
                    },
                    { oldName, newName ->
                        val oldPath = listOf(currentDirectory, oldName).filter { it.isNotEmpty() }.joinToString("/")
                        val newPath = listOf(currentDirectory, newName).filter { it.isNotEmpty() }.joinToString("/")
                        val renamed = newName.isNotBlank() && runCatching { RustBridge.nativeRename(workspace.absolutePath, oldPath, newPath) }.getOrDefault(false)
                        notice = if (renamed) "Renamed $oldName" else "Rename failed"
                        if (renamed) refreshFiles()
                    }
                )
                "Shared" -> SharedStorageScreen(theme, sharedTreeUri, { sharedPicker.launch(null) })
                "Shell" -> PlaceholderScreen(theme, "EGUI SHELL", "Internal command workspace", "The Android command interface is not connected yet.", listOf("CogFS command bridge", "Command history", "Directory navigation"))
                "Storage" -> StorageScreen(theme, workspace, files.size)
                "Settings" -> SettingsScreen(theme, engineVersion, workspace)
                "Apps" -> AppsScreen(theme) { target -> if (target == "Files") { section = target; refreshFiles() } else section = target }
                "System" -> SystemScreen(theme, engineVersion)
                "Themes" -> ThemesScreen(theme, themeIndex, onThemeChange)
            }
        }


    Row(
        Modifier.fillMaxWidth().background(theme.panel).padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf("Home", "Files", "Apps", "Settings").forEach { item ->
            Column(
                Modifier.weight(1f).clickable {
                    section = item
                    if (item == "Files") refreshFiles()
                }.padding(vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    when (item) {
                        "Home" -> "⌂"
                        "Files" -> "▤"
                        "Apps" -> "▦"
                        else -> "⚙"
                    },
                    color = if (section == item) theme.accent else theme.muted,
                    fontSize = 19.sp
                )
                Text(item, color = if (section == item) theme.accent else theme.muted, fontSize = 10.sp)
            }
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

@Composable
private fun PageHeading(theme: OxideTheme, eyebrow: String, title: String, subtitle: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = theme.panel,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, theme.border.copy(alpha = 0.75f))
    ) {
        Column(Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).background(theme.accent, RoundedCornerShape(50)))
                Spacer(Modifier.width(8.dp))
                Text(eyebrow.uppercase(), color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
            }
            Spacer(Modifier.height(10.dp))
            Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.4).sp)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = theme.muted, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun PanelCard(theme: OxideTheme, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = theme.panel),
        border = androidx.compose.foundation.BorderStroke(1.dp, theme.border.copy(alpha = 0.8f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(2.dp).background(theme.accent.copy(alpha = 0.72f)))
            Column(Modifier.padding(16.dp), content = content)
        }
    }
}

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

@Composable
private fun StatCard(theme: OxideTheme, label: String, value: String, modifier: Modifier = Modifier) {
    PanelCard(theme, modifier) {
        Text(label, color = theme.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(5.dp))
        Text(value, color = theme.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AccessRow(theme: OxideTheme, title: String, detail: String, onClick: () -> Unit) {
    PanelCard(theme, Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("◈", color = theme.accent, fontSize = 18.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(detail, color = theme.muted, fontSize = 11.sp)
            }
            Text("›", color = theme.accent, fontSize = 23.sp)
        }
    }
}

@Composable
private fun FilesScreen(
    theme: OxideTheme, files: List<String>, currentDirectory: String, onNavigate: (String) -> Unit, newFile: String, onName: (String) -> Unit,
    onCreate: () -> Unit, notice: String, selectedFile: String, editorText: String,
    onOpenFile: (String) -> Unit, onEditorText: (String) -> Unit, onSave: () -> Unit, onDelete: () -> Unit, onRename: (String, String) -> Unit
) {
    var renameTarget by remember { mutableStateOf("") }
    var renameValue by remember { mutableStateOf("") }
    PageHeading(theme, "COGFS / FILE MANAGER", "Your files", "Browse folders, rename entries, and edit workspace files.")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("PATH  /" + currentDirectory, color = theme.accent, fontSize = 11.sp, modifier = Modifier.weight(1f))
        TextButton(onClick = { onNavigate(currentDirectory.substringBeforeLast("/", "")) }, enabled = currentDirectory.isNotEmpty()) { Text("Up") }
        TextButton(onClick = { onNavigate("") }, enabled = currentDirectory.isNotEmpty()) { Text("Root") }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(value = newFile, onValueChange = onName,
            modifier = Modifier.weight(1f).background(theme.panel, RoundedCornerShape(10.dp)).padding(14.dp),
            singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
            decorationBox = { inner -> if (newFile.isEmpty()) Text("New file name", color = theme.muted, fontSize = 13.sp); inner() })
        Spacer(Modifier.width(8.dp))
        Button(onClick = onCreate, colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.bg), shape = RoundedCornerShape(10.dp)) { Text("Create") }
    }
    Spacer(Modifier.height(12.dp))
    PanelCard(theme) {
        Text("WORKSPACE CONTENTS", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(10.dp))
        if (files.isEmpty()) Text("No files in this folder yet.", color = theme.muted, fontSize = 12.sp)
        files.forEach { line ->
            val parts = line.split("\t")
            val error = parts.firstOrNull() == "ERROR"
            val isFile = parts.firstOrNull() == "FILE"
            val isDirectory = parts.firstOrNull() == "DIR"
            val name = parts.getOrElse(1) { line }
            Row(Modifier.fillMaxWidth().clickable { if (isDirectory) onNavigate(listOf(currentDirectory, name).filter { it.isNotEmpty() }.joinToString("/")) else if (isFile) onOpenFile(name) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (error) "!" else if (parts.firstOrNull() == "DIR") "▰" else "▤", color = theme.accent, fontSize = 18.sp)
                Spacer(Modifier.width(10.dp))
                Text(name, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text(parts.getOrNull(2) ?: "", color = theme.muted, fontSize = 10.sp)
                TextButton(onClick = { renameTarget = name; renameValue = name }) { Text("Rename", color = theme.accent, fontSize = 10.sp) }
            }
            if (renameTarget == name) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(value = renameValue, onValueChange = { renameValue = it }, modifier = Modifier.weight(1f).background(theme.bg, RoundedCornerShape(8.dp)).padding(9.dp), singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 12.sp))
                    TextButton(onClick = { onRename(name, renameValue.trim()); renameTarget = "" }) { Text("Save") }
                    TextButton(onClick = { renameTarget = "" }) { Text("Cancel") }
                }
            }
            HorizontalDivider(color = theme.border.copy(alpha = 0.5f))
        }
    }
    if (selectedFile.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        PanelCard(theme) {
            Text("TEXT EDITOR / $selectedFile", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(9.dp))
            BasicTextField(value = editorText, onValueChange = onEditorText,
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 360.dp).background(theme.bg, RoundedCornerShape(9.dp)).padding(12.dp),
                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 12.sp, lineHeight = 18.sp),
                decorationBox = { inner -> if (editorText.isEmpty()) Text("Write file contents...", color = theme.muted); inner() })
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSave, colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.bg)) { Text("Save") }
                OutlinedButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(notice, color = theme.muted, fontSize = 10.sp)
}

@Composable
private fun SharedStorageScreen(theme: OxideTheme, treeUri: String, onPick: () -> Unit) {
    val context = LocalContext.current
    var folderPath by remember(treeUri) { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var renameItem by remember { mutableStateOf<DocumentFile?>(null) }
    var renameText by remember { mutableStateOf("") }
    var editorUri by remember { mutableStateOf<Uri?>(null) }
    var editorName by remember { mutableStateOf("") }
    var editorText by remember { mutableStateOf("") }
    val root = remember(treeUri) { if (treeUri.isBlank()) null else DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) }
    val folder = remember(root, folderPath, refresh) {
        folderPath.split("/").filter { it.isNotBlank() }.fold(root) { parent, name -> parent?.findFile(name) }
    }
    PageHeading(theme, "ANDROID / SHARED STORAGE", "Shared files", "Browse a folder approved through Android's storage picker.")
    if (root == null) {
        PanelCard(theme) {
            Text("Choose a shared folder to begin.", color = theme.muted, fontSize = 12.sp)
            Button(onClick = onPick) { Text("Choose folder") }
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("PATH  /" + folderPath, color = theme.accent, fontSize = 11.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = { folderPath = folderPath.substringBeforeLast("/", "") }, enabled = folderPath.isNotEmpty()) { Text("Up") }
            TextButton(onClick = { folderPath = ""; refresh++ }) { Text("Root") }
            TextButton(onClick = onPick) { Text("Change") }
        }
        PanelCard(theme) {
            val children = folder?.listFiles()?.sortedWith(compareByDescending<DocumentFile> { it.isDirectory }.thenBy { it.name?.lowercase() }) ?: emptyList()
            if (children.isEmpty()) Text("Folder empty or permission unavailable.", color = theme.muted, fontSize = 12.sp)
            children.forEach { item ->
                Row(Modifier.fillMaxWidth().clickable {
                    if (item.isDirectory) folderPath = listOf(folderPath, item.name ?: "").filter { it.isNotEmpty() }.joinToString("/")
                    else if (item.name?.substringAfterLast(".", "") in listOf("txt", "md", "json", "xml", "csv", "log")) {
                        editorUri = item.uri; editorName = item.name ?: "Text file"
                        editorText = runCatching { context.contentResolver.openInputStream(item.uri)?.bufferedReader()?.use { it.readText() } ?: "" }.getOrDefault("")
                    }
                }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (item.isDirectory) "▰" else "▤", color = theme.accent)
                    Spacer(Modifier.width(8.dp))
                    Text(item.name ?: "Unnamed", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { renameItem = item; renameText = item.name ?: "" }) { Text("Rename", fontSize = 10.sp) }
                }
                HorizontalDivider(color = theme.border.copy(alpha = 0.5f))
            }
        }
    }
    if (renameItem != null) AlertDialog(onDismissRequest = { renameItem = null }, title = { Text("Rename item") }, text = {
        BasicTextField(value = renameText, onValueChange = { renameText = it }, modifier = Modifier.fillMaxWidth().padding(8.dp), textStyle = androidx.compose.ui.text.TextStyle(color = Color.White))
    }, confirmButton = { TextButton(onClick = { if (renameText.isNotBlank()) renameItem?.renameTo(renameText); renameItem = null; refresh++ }) { Text("Save") } }, dismissButton = { TextButton(onClick = { renameItem = null }) { Text("Cancel") } })
    if (editorUri != null) AlertDialog(onDismissRequest = { editorUri = null }, title = { Text(editorName) }, text = {
        BasicTextField(value = editorText, onValueChange = { editorText = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 340.dp), textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 12.sp))
    }, confirmButton = { TextButton(onClick = { runCatching { context.contentResolver.openOutputStream(editorUri!!, "wt")?.bufferedWriter()?.use { it.write(editorText) } }; editorUri = null }) { Text("Save") } }, dismissButton = { TextButton(onClick = { editorUri = null }) { Text("Close") } })
}

@Composable
private fun PlaceholderScreen(theme: OxideTheme, eyebrow: String, title: String, detail: String, items: List<String>) {
    PageHeading(theme, eyebrow, title, detail)
    PanelCard(theme) {
        Text("IN DEVELOPMENT", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Spacer(Modifier.height(9.dp))
        items.forEach {
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("◈", color = theme.accent)
                Spacer(Modifier.width(10.dp))
                Text(it, color = Color.White, fontSize = 12.sp)
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text("This screen follows the Oxide Edge OS workspace layout. Full service integration remains in development.", color = theme.muted, fontSize = 11.sp, lineHeight = 17.sp)
}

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

@Composable
private fun SettingsScreen(theme: OxideTheme, engineVersion: String, workspace: File) {
    PageHeading(theme, "SYSTEM / CONFIGURATION", "Settings", "Oxide Edge OS environment and engine details.")
    PanelCard(theme) {
        InfoLine(theme, "Rust engine", engineVersion)
        InfoLine(theme, "Platform", "Android")
        InfoLine(theme, "Filesystem", "CogFS · Oxide Edge OS")
        InfoLine(theme, "Workspace", "Oxide Edge OS private workspace")
        InfoLine(theme, "Workspace path", workspace.absolutePath)
        InfoLine(theme, "Appearance", "Use Themes to change the active palette")
    }
    Spacer(Modifier.height(10.dp))
    PlaceholderScreen(theme, "ANDROID / PERMISSIONS", "Device access", "Shared storage access is not enabled in this build.", listOf("Android document picker", "Shared folder permissions", "Persistent workspace settings"))
}

@Composable
private fun InfoLine(theme: OxideTheme, label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text(label.uppercase(), color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(3.dp))
        Text(value, color = theme.muted, fontSize = 11.sp)
    }
    HorizontalDivider(color = theme.border.copy(alpha = 0.45f))
}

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

@Composable
private fun SystemScreen(theme: OxideTheme, engineVersion: String) {
    PageHeading(theme, "OXIDE EDGE OS / SYSTEM INFO", "System information", "Oxide Edge OS identity and runtime status.")
    PanelCard(theme) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.oxide_edge_os_logo),
                contentDescription = "Oxide Edge OS Rust logo",
                modifier = Modifier.size(58.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.width(13.dp))
            Column {
                Text("OXIDE EDGE OS", color = theme.accent, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text("Built by Solontrich", color = theme.muted, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        InfoLine(theme, "Operating environment", "Android")
        InfoLine(theme, "Architecture", android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown")
        InfoLine(theme, "Android release", android.os.Build.VERSION.RELEASE ?: "Unknown")
        InfoLine(theme, "Rust engine", engineVersion)
    }
}

@Composable
private fun ThemesScreen(theme: OxideTheme, selected: Int, onSelect: (Int) -> Unit) {
    var tab by remember { mutableStateOf("Themes") }
    var accent by remember { mutableStateOf("Rust Orange") }
    var wallpaper by remember { mutableStateOf("Rust Mountains") }
    var font by remember { mutableStateOf("Modern") }
    val tabs = listOf("Themes", "Customise", "Wallpaper", "Fonts")
    PageHeading(theme, "PERSONALIZATION / APPEARANCE", "Theme Manager", "Make Oxide Edge OS feel like your own.")
    Row(Modifier.fillMaxWidth().background(theme.panel, RoundedCornerShape(14.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        tabs.forEach { item ->
            val active = tab == item
            Box(Modifier.weight(1f).background(if (active) theme.selected else Color.Transparent, RoundedCornerShape(10.dp)).clickable { tab = item }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text(item, color = if (active) theme.accent else theme.muted, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    when (tab) {
        "Themes" -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("INSTALLED THEMES", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                Spacer(Modifier.weight(1f))
                Text("1 ACTIVE", color = theme.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            PanelCard(theme) {
                Box(Modifier.fillMaxWidth().height(150.dp).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF54260F), Color(0xFF171D24), Color(0xFF080B0F))), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("⚙ R", color = theme.accent, fontSize = 48.sp, fontWeight = FontWeight.Black)
                        Text("OXIDE EDGE OS", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        Text("RUST DARK EDITION", color = theme.muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
                    }
                }
                Spacer(Modifier.height(13.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Rust Dark", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Graphite • Copper • Industrial", color = theme.muted, fontSize = 11.sp)
                    }
                    Surface(color = theme.selected, shape = RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, theme.border)) {
                        Text("ACTIVE", Modifier.padding(horizontal = 12.dp, vertical = 7.dp), color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
                Spacer(Modifier.height(13.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(theme.bg, theme.panel, theme.panelAlt, theme.accent).forEach { color -> Box(Modifier.weight(1f).height(9.dp).background(color, RoundedCornerShape(8.dp))) }
                }
            }
            Spacer(Modifier.height(13.dp))
            PanelCard(theme) {
                Text("THEME DETAILS", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                Spacer(Modifier.height(8.dp))
                InfoLine(theme, "Style", "Dark")
                InfoLine(theme, "Accent colour", accent)
                InfoLine(theme, "Wallpaper", wallpaper)
                InfoLine(theme, "Icons", "Rust Custom")
                InfoLine(theme, "Interface", "Oxide Material")
            }
        }
        "Customise" -> PanelCard(theme) {
            Text("ACCENT COLOUR", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Black)
            listOf("Rust Orange", "Copper", "Amber").forEach { name ->
                Row(Modifier.fillMaxWidth().clickable { accent = name }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(24.dp).background(when (name) { "Copper" -> Color(0xFFC8753D); "Amber" -> Color(0xFFFFA726); else -> Color(0xFFFF6A00) }, RoundedCornerShape(50)))
                    Spacer(Modifier.width(12.dp))
                    Text(name, color = Color.White, modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Text(if (accent == name) "✓" else "○", color = theme.accent, fontSize = 18.sp)
                }
            }
            HorizontalDivider(color = theme.border)
            InfoLine(theme, "Panel style", "Layered graphite")
            InfoLine(theme, "Navigation", "Bottom taskbar")
            InfoLine(theme, "Corners", "Rounded")
        }
        "Wallpaper" -> PanelCard(theme) {
            Text("RUST WALLPAPERS", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Black)
            listOf("Rust Mountains", "Dark Forge", "Copper Horizon").forEachIndexed { index, name ->
                Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(88.dp).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(if (index == 1) Color(0xFF44210F) else Color(0xFF8A431C), Color(0xFF151A20), Color(0xFF080B0F))), RoundedCornerShape(12.dp)).clickable { wallpaper = name }.padding(12.dp), contentAlignment = Alignment.BottomStart) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (wallpaper == name) Text("SELECTED ✓", color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Wallpaper previews are shown here. Device wallpaper control needs Android integration.", color = theme.muted, fontSize = 10.sp, lineHeight = 15.sp)
        }
        "Fonts" -> PanelCard(theme) {
            Text("FONT STYLE", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Black)
            listOf("Modern", "Compact", "Classic").forEach { name ->
                Row(Modifier.fillMaxWidth().clickable { font = name }.padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold); Text("Oxide Edge OS • Aa 123", color = theme.muted, fontSize = 11.sp) }
                    Text(if (font == name) "✓" else "○", color = theme.accent, fontSize = 18.sp)
                }
                HorizontalDivider(color = theme.border.copy(alpha = 0.5f))
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Text("One Rust theme controls every page and the bottom taskbar.", color = theme.muted, fontSize = 10.sp)
}
