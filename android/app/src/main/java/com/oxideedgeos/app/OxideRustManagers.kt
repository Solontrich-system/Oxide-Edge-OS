package com.oxideedgeos.app

import android.content.Context
import java.io.File

class OxideRustManagers(context: Context) {
    private val settingsFile = File(context.filesDir, "oxide-settings.conf").absolutePath

    fun registerInstalledApps(apps: List<LaunchableApp>): Int =
        apps.count { RustBridge.nativeRegisterApp(it.packageName, it.label, it.packageName, true, false) }

    fun appCatalog(): List<String> = RustBridge.nativeListApps().lineSequence().filter { it.isNotBlank() }.toList()

    fun savePreference(key: String, value: String): Boolean =
        RustBridge.nativeSetSetting(settingsFile, key, value)

    fun loadPreferences(): Map<String, String> =
        RustBridge.nativeLoadSettings(settingsFile).lineSequence().mapNotNull { row ->
            val split = row.split('\t', limit = 2)
            if (split.size == 2) split[0] to split[1] else null
        }.toMap()

    fun openWindow(id: String, title: String): Boolean =
        RustBridge.nativeOpenWindow(id, title, 0, 0, 900, 650)

    fun windowAction(id: String, action: String, width: Int = 900, height: Int = 650): Boolean =
        RustBridge.nativeWindowAction(id, action, width, height)

    fun pushNotification(title: String, message: String, level: String = "info"): Long =
        RustBridge.nativePushNotification(title, message, level)

    fun notifications(): List<String> =
        RustBridge.nativeListNotifications().lineSequence().filter { it.isNotBlank() }.toList()
}
