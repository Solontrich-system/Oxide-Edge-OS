package com.eguideskos.app

import android.os.Bundle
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
    OxideTheme("Rustio", Color(0xFF0C0F13), Color(0xFF191D22), Color(0xFF242A30), Color(0xFFDA7736), Color(0xFF9DA3A9), Color(0xFF4A2D1D), Color(0xFF5C3B27)),
    OxideTheme("Midnight", Color(0xFF0A101C), Color(0xFF141E30), Color(0xFF1D2B40), Color(0xFF4FA6FF), Color(0xFF91A4BE), Color(0xFF1E3E5B), Color(0xFF304156)),
    OxideTheme("Forest", Color(0xFF0C1412), Color(0xFF17241F), Color(0xFF20372D), Color(0xFF5BBE89), Color(0xFF96AEA0), Color(0xFF1F4433), Color(0xFF345B45)),
    OxideTheme("Violet", Color(0xFF120F19), Color(0xFF201A2B), Color(0xFF2D253B), Color(0xFFAE87EB), Color(0xFFA99EBB), Color(0xFF412E57), Color(0xFF53406B))
)

private val sections = listOf("Home", "Files", "Shell", "Storage", "Settings", "Apps", "System", "Themes")
private val sectionMarks = listOf("⌂", "▤", ">_", "▦", "⚙", "◈", "ⓘ", "◐")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val workspace = File(filesDir, "workspace").apply { mkdirs() }
        val prefs = getSharedPreferences("egui_desk_os", MODE_PRIVATE)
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
                    }
                )
            }
        }
    }
}

private fun Color.toArgbInt(): Int =
    android.graphics.Color.rgb((red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())
