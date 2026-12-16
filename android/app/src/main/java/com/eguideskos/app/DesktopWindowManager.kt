package com.eguideskos.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private data class DesktopWindow(
    val id: String,
    val title: String,
    val icon: String,
    val x: Float,
    val y: Float,
    val minimized: Boolean = false
)

@Composable
fun OxideDesktop(
    background: Color,
    panel: Color,
    accent: Color,
    muted: Color,
    border: Color,
    onOpenFiles: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var windows by remember {
        mutableStateOf(
            listOf(
                DesktopWindow("welcome", "Welcome", "◈", 18f, 22f)
            )
        )
    }
    var activeId by remember { mutableStateOf("welcome") }

    fun openWindow(id: String, title: String, icon: String) {
        val existing = windows.any { it.id == id }
        windows = if (existing) windows.map {
            if (it.id == id) it.copy(minimized = false) else it
        } else windows + DesktopWindow(id, title, icon, 24f + windows.size * 16f, 28f + windows.size * 14f)
        activeId = id
    }

    Column(Modifier.fillMaxSize().background(background)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.align(Alignment.TopStart).padding(14.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                DesktopShortcut("▤", "Files", accent, muted) { openWindow("files", "File Manager", "▤") }
                DesktopShortcut("⚙", "Settings", accent, muted) { openWindow("settings", "Settings", "⚙") }
                DesktopShortcut(">_", "Terminal", accent, muted) { openWindow("terminal", "Oxide Shell", ">_") }
                DesktopShortcut("ⓘ", "System", accent, muted) { openWindow("system", "System Information", "ⓘ") }
            }

            windows.filter { !it.minimized }.forEach { window ->
                key(window.id) {
                    var offsetX by remember(window.id) { mutableFloatStateOf(window.x) }
                    var offsetY by remember(window.id) { mutableFloatStateOf(window.y) }
                    val isActive = activeId == window.id
                    Column(
                        Modifier
                            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                            .widthIn(min = 230.dp, max = 330.dp)
                            .fillMaxWidth(0.82f)
                            .background(panel, RoundedCornerShape(13.dp))
                            .then(if (isActive) Modifier else Modifier)
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(if (isActive) accent.copy(alpha = 0.18f) else panel, RoundedCornerShape(topStart = 13.dp, topEnd = 13.dp))
                                .pointerInput(window.id) {
                                    detectDragGestures(
                                        onDragStart = { activeId = window.id },
                                        onDrag = { change, drag ->
                                            change.consume()
                                            offsetX += drag.x
                                            offsetY += drag.y
                                        }
                                    )
                                }
                                .clickable { activeId = window.id }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(window.icon, color = accent, fontSize = 16.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(window.title, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Text("−", color = muted, modifier = Modifier.clickable {
                                windows = windows.map { if (it.id == window.id) it.copy(minimized = true) else it }
                            }.padding(horizontal = 8.dp))
                            Text("×", color = accent, modifier = Modifier.clickable {
                                windows = windows.filterNot { it.id == window.id }
                                activeId = windows.lastOrNull()?.id ?: ""
                            }.padding(start = 8.dp))
                        }
                        Column(Modifier.fillMaxWidth().padding(15.dp)) {
                            when (window.id) {
                                "welcome" -> {
                                    Text("OXIDE EDGE OS", color = accent, fontSize = 10.sp)
                                    Spacer(Modifier.height(7.dp))
                                    Text("Your Android desktop", color = Color.White, fontSize = 20.sp)
                                    Spacer(Modifier.height(6.dp))
                                    Text("Open tools from the desktop or taskbar.", color = muted, fontSize = 12.sp)
                                }
                                "files" -> {
                                    Text("CogFS file manager", color = Color.White, fontSize = 15.sp)
                                    Text("Open the full file manager screen.", color = muted, fontSize = 11.sp)
                                    TextButton(onClick = onOpenFiles) { Text("Open Files") }
                                }
                                "settings" -> {
                                    Text("Oxide Edge OS settings", color = Color.White, fontSize = 15.sp)
                                    Text("Themes, workspace and device settings.", color = muted, fontSize = 11.sp)
                                    TextButton(onClick = onOpenSettings) { Text("Open Settings") }
                                }
                                "terminal" -> {
                                    Text("Shell service is not connected yet.", color = muted, fontSize = 12.sp)
                                    Text("The terminal window is a desktop placeholder.", color = muted, fontSize = 10.sp)
                                }
                                else -> {
                                    Text("Oxide Edge OS", color = Color.White, fontSize = 15.sp)
                                    Text("Android system information", color = muted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().background(panel).padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text("◈", color = accent, fontSize = 20.sp, modifier = Modifier.clickable {
                openWindow("welcome", "Welcome", "◈")
            }.padding(horizontal = 5.dp))
            listOf(
                Triple("files", "Files", "▤"),
                Triple("settings", "Settings", "⚙"),
                Triple("terminal", "Shell", ">_"),
                Triple("system", "System", "ⓘ")
            ).forEach { item ->
                Surface(
                    color = if (windows.any { it.id == item.first && !it.minimized }) accent.copy(alpha = 0.16f) else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.clickable { openWindow(item.first, item.second, item.third) }
                ) {
                    Text(item.third, color = accent, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            Text("OXIDE", color = muted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun DesktopShortcut(icon: String, title: String, accent: Color, muted: Color, onClick: () -> Unit) {
    Column(
        Modifier.width(62.dp).clickable(onClick = onClick).padding(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, color = accent, fontSize = 25.sp)
        Text(title, color = muted, fontSize = 10.sp)
    }
}
