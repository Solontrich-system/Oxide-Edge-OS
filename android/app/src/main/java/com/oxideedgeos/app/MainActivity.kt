package com.oxideedgeos.app

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val workspace = WorkspaceManager(File(filesDir, "workspace")).initialize()
        OxideNotifications(this).createChannel()
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 4101)
        }
        val prefs = getSharedPreferences("oxide_edge_os", MODE_PRIVATE)
        prefs.edit().putInt("theme", 0).apply()
        val themeSettingsPath = File(filesDir, "oxide-settings.conf").absolutePath
        runCatching { RustBridge.nativeSetTheme(themeSettingsPath, "Rustio") }
        setContent {
            val theme = palettes.first()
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
                    themeIndex = 0,
                    onThemeChange = {
                        prefs.edit().putInt("theme", 0).apply()
                        runCatching { RustBridge.nativeSetTheme(themeSettingsPath, "Rustio") }
                    }
                )
            }
        }
    }
}

private fun Color.toArgbInt(): Int =
    android.graphics.Color.rgb((red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())
