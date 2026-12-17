package com.oxideedgeos.app

import java.io.File

/**
 * Owns Oxide's private on-device workspace.
 *
 * The root lives below Context.filesDir. Android keeps it between launches,
 * and removes it when the application is uninstalled.
 */
class WorkspaceManager(private val root: File) {
    val appsDirectory = File(root, "apps")
    val sandboxesDirectory = File(root, "sandboxes")
    val publishersDirectory = File(root, "trust/publishers")
    val logsDirectory = File(root, "logs")

    fun initialize(): File {
        listOf(appsDirectory, sandboxesDirectory, publishersDirectory, logsDirectory)
            .forEach { directory ->
                check(directory.isDirectory || directory.mkdirs()) {
                    "Unable to create Oxide workspace directory: ${directory.absolutePath}"
                }
            }
        return root
    }

    fun ensureSandbox(appId: String): File {
        require(isSafeId(appId)) { "Invalid application identifier" }
        val sandbox = File(sandboxesDirectory, appId)
        listOf(File(sandbox, "files"), File(sandbox, "cache"), File(sandbox, "config"))
            .forEach { directory ->
                check(directory.isDirectory || directory.mkdirs()) {
                    "Unable to create sandbox directory"
                }
            }
        return sandbox
    }

    fun installedApplications(): List<InstalledOxideApp> {
        return appsDirectory.listFiles()
            .orEmpty()
            .filter { it.isDirectory && isSafeId(it.name) }
            .mapNotNull { directory ->
                val wasm = File(directory, "app.wasm")
                val manifest = File(directory, "manifest.toml")
                if (wasm.isFile && manifest.isFile) {
                    InstalledOxideApp(directory.name, wasm.length(), manifest)
                } else null
            }
            .sortedBy { it.id.lowercase() }
    }

    fun sandboxDirectories(): List<File> =
        sandboxesDirectory.listFiles().orEmpty().filter { it.isDirectory }.sortedBy { it.name.lowercase() }

    fun directoryBytes(directory: File): Long {
        return directory.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun isSafeId(value: String): Boolean =
        value.isNotBlank() && value != "." && value != ".." &&
            value.all { it.isLetterOrDigit() || it == '-' || it == '_' || it == '.' }
}

data class InstalledOxideApp(
    val id: String,
    val wasmBytes: Long,
    val manifest: File
)
