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
private fun PageHeading(theme: OxideTheme, eyebrow: String, title: String, subtitle: String) {
    Text(eyebrow, color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
    Spacer(Modifier.height(5.dp))
    Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(5.dp))
    Text(subtitle, color = theme.muted, fontSize = 12.sp, lineHeight = 18.sp)
    Spacer(Modifier.height(18.dp))
}

@Composable
private fun PanelCard(theme: OxideTheme, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = theme.panel),
        border = androidx.compose.foundation.BorderStroke(1.dp, theme.border.copy(alpha = 0.55f))
    ) {
        Column(Modifier.padding(16.dp), content = content)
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
private fun InfoLine(theme: OxideTheme, label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text(label.uppercase(), color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(3.dp))
        Text(value, color = theme.muted, fontSize = 11.sp)
    }
    HorizontalDivider(color = theme.border.copy(alpha = 0.45f))
}
