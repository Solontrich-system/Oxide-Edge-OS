package com.oxideedgeos.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private data class OxidePackagePreview(
    val id: String,
    val name: String,
    val version: String,
    val permissions: List<String>,
    val stagedDirectory: File
)

@Composable
fun PackageImportPanel(
    theme: OxideTheme,
    workspace: WorkspaceManager,
    trustStorePath: String,
    onInstalled: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf<OxidePackagePreview?>(null) }
    var approved by remember { mutableStateOf(setOf<String>()) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            busy = true
            message = "Copying package into private storage…"
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val staged = copyPackageTree(context, uri)
                        val response = RustBridge.nativeInspectOxidePackage(staged.absolutePath)
                        if (!response.startsWith("OK\t")) {
                            staged.deleteRecursively()
                            error(response.substringAfter('\t', "Package inspection failed"))
                        }
                        val fields = response.split('\t')
                        check(fields.size >= 5) { "Invalid package inspection response" }
                        OxidePackagePreview(
                            fields[1], fields[2], fields[3],
                            fields[4].split(',').filter { it.isNotBlank() },
                            staged
                        )
                    }
                }
                result.onSuccess {
                    preview = it
                    approved = emptySet()
                    message = "Review every requested permission before installation."
                }.onFailure {
                    message = it.message ?: "Package import failed"
                }
                busy = false
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = theme.panel)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text("IMPORT .OXIDE PACKAGE", color = theme.accent, fontSize = 10.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                "Choose an unpacked package folder. Oxide copies it into private storage.",
                color = theme.muted,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(9.dp))
            OutlinedButton(onClick = { picker.launch(null) }, enabled = !busy) {
                Text("Choose package folder")
            }
            if (message.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(message, color = if (message.contains("failed", true) || message.startsWith("ERROR")) Color(0xFFFF7777) else theme.muted, fontSize = 10.sp)
            }
        }
    }

    val selected = preview
    if (selected != null) {
        AlertDialog(
            onDismissRequest = {
                if (!busy) {
                    selected.stagedDirectory.deleteRecursively()
                    preview = null
                }
            },
            title = { Text("Review package permissions") },
            text = {
                Column {
                    Text(selected.name, color = Color.White)
                    Text("ID: ${selected.id}", color = theme.muted, fontSize = 11.sp)
                    Text("Version: ${selected.version}", color = theme.muted, fontSize = 11.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("Requested permissions", color = theme.accent, fontSize = 12.sp)
                    if (selected.permissions.isEmpty()) {
                        Text("No permissions requested.", color = theme.muted, fontSize = 11.sp)
                    } else {
                        selected.permissions.forEach { permission ->
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Checkbox(
                                    checked = permission in approved,
                                    onCheckedChange = { checked ->
                                        approved = if (checked) approved + permission else approved - permission
                                    }
                                )
                                Text(permission, color = Color.White, fontSize = 11.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Only trusted publishers install. Approval grants no host APIs yet.",
                        color = theme.muted,
                        fontSize = 10.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy && selected.permissions.all { it in approved },
                    onClick = {
                        busy = true
                        scope.launch {
                            val response = withContext(Dispatchers.IO) {
                                RustBridge.nativeInstallOxidePackage(
                                    selected.stagedDirectory.absolutePath,
                                    workspace.appsDirectory.absolutePath,
                                    trustStorePath,
                                    approved.joinToString(",")
                                )
                            }
                            busy = false
                            if (response.startsWith("OK\t")) {
                                val sandboxReady = runCatching {
                                    withContext(Dispatchers.IO) { workspace.ensureSandbox(selected.id) }
                                }.isSuccess
                                selected.stagedDirectory.deleteRecursively()
                                preview = null
                                message = if (sandboxReady) {
                                    "Package installed: ${selected.id}"
                                } else {
                                    "Package installed, but sandbox folders need repair."
                                }
                                onInstalled()
                            } else {
                                message = response.substringAfter('\t', "Installation failed")
                            }
                        }
                    }
                ) { Text(if (busy) "Working…" else "Approve and install") }
            },
            dismissButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        selected.stagedDirectory.deleteRecursively()
                        preview = null
                    }
                ) { Text("Cancel") }
            }
        )
    }
}

private fun copyPackageTree(
    context: android.content.Context,
    uri: Uri
): File {
    val folder = DocumentFile.fromTreeUri(context, uri)
        ?: error("Unable to open selected folder")
    require(folder.isDirectory) { "Select a package folder" }
    val entries = folder.listFiles()
    val expected = setOf("manifest.toml", "app.wasm", "signature.sig")
    require(entries.size == expected.size) { "Package folder must contain exactly three files" }
    require(entries.mapNotNull { it.name }.toSet() == expected) { "Package folder must contain each required file once" }
    require(entries.all { it.isFile && it.name != null && it.name in expected }) {
        "Package folder contains an unexpected item or subfolder"
    }

    val staged = File(context.cacheDir, "oxide-import-pending")
    if (staged.exists()) staged.deleteRecursively()
    check(staged.mkdirs()) { "Unable to create private import folder" }

    try {
        entries.forEach { document ->
            val name = document.name ?: error("Package file has no name")
            val limit = when (name) {
                "manifest.toml" -> 64L * 1024
                "app.wasm" -> 32L * 1024 * 1024
                "signature.sig" -> 64L
                else -> error("Unexpected package file")
            }
            context.contentResolver.openInputStream(document.uri).use { input ->
                requireNotNull(input) { "Unable to read $name" }
                FileOutputStream(File(staged, name)).use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= limit) { "$name exceeds its size limit" }
                        output.write(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            }
        }
        return staged
    } catch (error: Throwable) {
        staged.deleteRecursively()
        throw error
    }
}
