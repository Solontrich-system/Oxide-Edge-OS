package com.oxideedgeos.app

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

@Composable
fun OxideIcon(name: String, theme: OxideTheme, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    val image: ImageVector = when (name.lowercase()) {
        "home" -> Icons.Outlined.Home
        "files", "folder" -> Icons.Outlined.FolderOpen
        "shell" -> Icons.Outlined.Terminal
        "storage" -> Icons.Outlined.Storage
        "settings" -> Icons.Outlined.Settings
        "apps" -> Icons.Outlined.Apps
        "system" -> Icons.Outlined.Memory
        "themes", "palette" -> Icons.Outlined.Palette
        "refresh" -> Icons.Outlined.Refresh
        "launch" -> Icons.Outlined.ChevronRight
        "add" -> Icons.Outlined.Add
        "error" -> Icons.Outlined.ErrorOutline
        "check" -> Icons.Outlined.CheckCircle
        "device" -> Icons.Outlined.Devices
        "notifications" -> Icons.Outlined.Notifications
        "info" -> Icons.Outlined.Info
        "more" -> Icons.Outlined.MoreHoriz
        "arrow" -> Icons.Outlined.ArrowForward
        else -> Icons.Outlined.Circle
    }
    Icon(imageVector = image, contentDescription = name, tint = theme.accent, modifier = modifier.size(size))
}

@Composable
fun PageHeading(theme: OxideTheme, eyebrow: String, title: String, subtitle: String) {
    val iconName = when {
        title.contains("file", true) -> "files"
        title.contains("shell", true) || title.contains("command", true) -> "shell"
        title.contains("storage", true) -> "storage"
        title.contains("setting", true) -> "settings"
        title.contains("app", true) -> "apps"
        title.contains("system", true) -> "system"
        title.contains("theme", true) -> "themes"
        else -> "home"
    }
    Column(Modifier.fillMaxWidth()) {
        Text(eyebrow.uppercase(), color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
        Spacer(Modifier.height(5.dp))
        Text(title, color = Color(0xFFF1F4FA), fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(subtitle, color = theme.muted, fontSize = 13.sp, lineHeight = 19.sp)
    }
    Spacer(Modifier.height(18.dp))
}

@Composable
fun PanelCard(theme: OxideTheme, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val transition = rememberInfiniteTransition(label = "rustio-copper-glow")
    val glow by transition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.48f,
        animationSpec = infiniteRepeatable(tween(2200), repeatMode = RepeatMode.Reverse),
        label = "copper-border-alpha"
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = theme.panel),
        border = BorderStroke(1.dp, theme.border.copy(alpha = 0.92f))
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun StatCard(theme: OxideTheme, label: String, value: String, modifier: Modifier = Modifier) {
    PanelCard(theme, modifier) {
        Text(label, color = theme.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        Spacer(Modifier.height(5.dp))
        Text(value, color = Color(0xFFF1F4FA), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { 0.42f },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = theme.accent,
            trackColor = theme.panelAlt
        )
    }
}

@Composable
fun AccessRow(theme: OxideTheme, title: String, detail: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = theme.panel,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, theme.border)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(theme.selected, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                OxideIcon(title, theme, size = 22.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(detail, color = theme.muted, fontSize = 11.sp)
            }
            OxideIcon("launch", theme, size = 20.dp)
        }
    }
}

@Composable
fun PlaceholderScreen(theme: OxideTheme, eyebrow: String, title: String, detail: String, items: List<String>) {
    PageHeading(theme, eyebrow, title, detail)
    PanelCard(theme) {
        Text("WORKSPACE", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Spacer(Modifier.height(9.dp))
        items.forEach {
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                OxideIcon("check", theme, size = 17.dp)
                Spacer(Modifier.width(10.dp))
                Text(it, color = Color.White, fontSize = 12.sp)
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text("This screen uses the unified Rustio workspace design.", color = theme.muted, fontSize = 11.sp, lineHeight = 17.sp)
}

@Composable
fun InfoLine(theme: OxideTheme, label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text(label.uppercase(), color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(3.dp))
        Text(value, color = theme.muted, fontSize = 11.sp)
    }
    HorizontalDivider(color = theme.border.copy(alpha = 0.7f))
}
