package com.oxideedgeos.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

@Composable
fun ThemesScreen(theme: OxideTheme, selected: Int, onSelect: (Int) -> Unit) {
    PageHeading(theme, "PERSONALIZATION / THEME MANAGER", "Rustio theme", "Your unified Oxide Edge OS appearance.")
    Text("ACTIVE THEME", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
    Spacer(Modifier.height(9.dp))
    PanelCard(theme) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("RUSTIO", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text("Graphite, copper and warm amber", color = theme.muted, fontSize = 11.sp)
            }
            Surface(color = theme.selected, shape = RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, theme.border)) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    OxideIcon("check", theme, size = 14.dp)
                    Spacer(Modifier.width(5.dp))
                    Text("DEFAULT", color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(theme.bg, theme.panel, theme.panelAlt, theme.accent, theme.muted).forEach { color ->
                Box(Modifier.weight(1f).height(27.dp).background(color, RoundedCornerShape(7.dp)))
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Text("LIVE PREVIEW", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
    Spacer(Modifier.height(8.dp))
    PanelCard(theme) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).background(theme.selected, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                OxideIcon("home", theme)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Oxide Edge OS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Rust-powered workspace", color = theme.muted, fontSize = 10.sp)
            }
            Text("ONLINE", color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Home" to "home", "Files" to "files", "Apps" to "apps").forEach { (label, icon) ->
                Surface(Modifier.weight(1f), color = theme.selected, shape = RoundedCornerShape(10.dp)) {
                    Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        OxideIcon(icon, theme)
                        Spacer(Modifier.height(4.dp))
                        Text(label, color = Color.White, fontSize = 10.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("COPPER ACCENT", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(
            progress = { 0.72f },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = theme.accent,
            trackColor = theme.panelAlt
        )
    }
    Spacer(Modifier.height(10.dp))
    Text("Rustio is the only supported theme. All screens use this palette.", color = theme.muted, fontSize = 11.sp)
}
