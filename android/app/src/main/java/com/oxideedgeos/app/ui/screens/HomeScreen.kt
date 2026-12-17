package com.oxideedgeos.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import java.io.File

@Composable
fun HomeScreen(theme: OxideTheme, workspace: File, fileCount: Int, notice: String, onOpen: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column {
            Text("Welcome back", color = Color(0xFFF1F4FA), fontSize = 29.sp, fontWeight = FontWeight.Bold)
            Text("Your workspace, your way.", color = theme.muted, fontSize = 15.sp)
        }

        Box(
            Modifier.fillMaxWidth().height(190.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF24170F), Color(0xFF111519), Color(0xFF0C1115))))
                .border(1.dp, theme.accent.copy(alpha = 0.9f), RoundedCornerShape(20.dp))
        ) {
            CircuitArtwork(Modifier.fillMaxSize())
            Column(Modifier.fillMaxSize().padding(19.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).background(theme.selected, RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
                        OxideIcon("shell", theme, size = 29.dp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("WorkSpace", color = theme.accent, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("Files  •  Apps  •  Tools  •  More", color = theme.muted, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("Build, create, explore.", color = Color(0xFFB9C8D5), fontSize = 14.sp)
                Text("Your system is ready.", color = Color(0xFFB9C8D5), fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    FilledIconButton(onClick = { onOpen("Apps") }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = theme.selected, contentColor = theme.accent)) {
                        OxideIcon("arrow", theme, size = 22.dp)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardMetric(theme, "files", "Files", "Internal Storage", "$fileCount items", Modifier.weight(1f))
            DashboardMetric(theme, "storage", "Storage", "Total Capacity", "Workspace", Modifier.weight(1f))
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(5.dp).height(26.dp).background(theme.accent, RoundedCornerShape(4.dp)))
                Spacer(Modifier.width(10.dp))
                Text("Quick Launch", color = Color(0xFFF1F4FA), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { onOpen("Apps") }) {
                    Text("View all", color = theme.muted, fontSize = 12.sp)
                    OxideIcon("launch", theme, size = 18.dp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Files", "Apps", "Shell", "Storage", "Settings").forEach { item ->
                    Column(Modifier.weight(1f).clickable { onOpen(item) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(1f)
                                .background(theme.panel, RoundedCornerShape(17.dp))
                                .border(1.dp, theme.border, RoundedCornerShape(17.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.size(48.dp).background(theme.selected, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                                OxideIcon(item, theme, size = 27.dp)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(item, color = theme.muted, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }

        PanelCard(theme) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).background(Color(0xFF18B65A), RoundedCornerShape(50)))
                Spacer(Modifier.width(10.dp))
                Text("System Status", color = Color(0xFFF1F4FA), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(17.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Android, contentDescription = "Android", tint = Color(0xFFE4EAF1), modifier = Modifier.size(34.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Android", color = Color.White, fontSize = 14.sp)
                    Text("● Online", color = Color(0xFF20B45A), fontSize = 11.sp)
                }
                Box(Modifier.width(1.dp).height(48.dp).background(theme.border))
                Spacer(Modifier.width(16.dp))
                Icon(Icons.Outlined.Memory, contentDescription = "Rust Engine", tint = Color(0xFFE4EAF1), modifier = Modifier.size(34.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Rust Engine", color = Color.White, fontSize = 14.sp)
                    Text("● Online", color = Color(0xFF20B45A), fontSize = 11.sp)
                }
                OxideIcon("launch", theme)
            }
        }
        Text(notice, color = theme.muted, fontSize = 10.sp, maxLines = 2)
    }
}

@Composable
private fun DashboardMetric(theme: OxideTheme, icon: String, title: String, subtitle: String, value: String, modifier: Modifier = Modifier) {
    PanelCard(theme, modifier.height(166.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OxideIcon(icon, theme, size = 29.dp)
            Spacer(Modifier.weight(1f))
            OxideIcon("launch", theme, size = 17.dp)
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = Color(0xFFF1F4FA), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = theme.muted, fontSize = 11.sp)
        Spacer(Modifier.height(11.dp))
        LinearProgressIndicator(
            progress = { 0.42f },
            modifier = Modifier.fillMaxWidth().height(7.dp),
            color = theme.accent,
            trackColor = theme.panelAlt
        )
        Spacer(Modifier.height(7.dp))
        Text(value, color = theme.muted, fontSize = 10.sp)
    }
}

@Composable
private fun CircuitArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val copper = Color(0xFFE36F2E).copy(alpha = 0.55f)
        val paths = listOf(
            listOf(0.57f to 0.02f, 0.67f to 0.17f, 0.67f to 0.42f, 0.82f to 0.58f),
            listOf(0.68f to 0.00f, 0.78f to 0.19f, 0.92f to 0.19f, 1.00f to 0.31f),
            listOf(0.73f to 0.32f, 0.84f to 0.46f, 0.98f to 0.46f),
            listOf(0.56f to 1.00f, 0.69f to 0.78f, 0.82f to 0.78f, 0.94f to 0.62f, 1.00f to 0.62f),
            listOf(0.76f to 0.98f, 0.88f to 0.84f, 1.00f to 0.84f)
        )
        paths.forEach { points ->
            val path = Path()
            points.forEachIndexed { index, point ->
                val x = size.width * point.first
                val y = size.height * point.second
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, copper, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx()))
            points.drop(1).forEach { point ->
                drawCircle(copper, radius = 2.dp.toPx(), center = androidx.compose.ui.geometry.Offset(size.width * point.first, size.height * point.second))
            }
        }
    }
}
