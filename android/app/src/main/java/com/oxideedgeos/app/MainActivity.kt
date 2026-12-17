package com.oxideedgeos.app

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val workspace = File(filesDir, "workspace").apply { mkdirs() }
        OxideNotifications(this).createChannel()
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 4101)
        }
        val prefs = getSharedPreferences("oxide_edge_os", MODE_PRIVATE)
        val legacyPrefs = getSharedPreferences("cogdesk", MODE_PRIVATE)
        setContent {
            var themeIndex by remember { mutableIntStateOf(prefs.getInt("theme", legacyPrefs.getInt("theme", 0)).coerceIn(0, palettes.lastIndex)) }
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
                        OxideRustManagers(this@MainActivity).savePreference("theme.index", it.toString())
                    }
                )
            }
        }
    }
}

private fun Color.toArgbInt(): Int =
    android.graphics.Color.rgb((red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())
