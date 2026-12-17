package com.eguideskos.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import java.io.File

@Composable
private fun ThemesScreen(theme: OxideTheme, selected: Int, onSelect: (Int) -> Unit) {
    PageHeading(theme, "PERSONALIZATION / THEMES", "Theme manager", "Choose an Oxide Edge OS appearance.")
    Text("ACTIVE THEME: ${theme.name.uppercase()}", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
    Spacer(Modifier.height(10.dp))
    palettes.forEachIndexed { index, palette ->
        PanelCard(theme, Modifier.clickable { onSelect(index) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(palette.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(when (palette.name) {
                        "Rustio" -> "Graphite, copper and warm amber"
                        "Midnight" -> "Deep navy with electric blue"
                        "Forest" -> "Dark evergreen with mint"
                        else -> "Charcoal with soft violet"
                    }, color = theme.muted, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(palette.bg, palette.panel, palette.accent, palette.muted).forEach { swatch ->
                        Box(Modifier.size(17.dp).background(swatch, RoundedCornerShape(5.dp)))
                    }
                }
                Spacer(Modifier.width(9.dp))
                Text(if (selected == index) "●" else "○", color = palette.accent, fontSize = 18.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
