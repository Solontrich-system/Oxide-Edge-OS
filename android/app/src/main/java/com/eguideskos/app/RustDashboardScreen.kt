package com.eguideskos.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

private val RustOrange = Color(0xFFFF6A00)
private val RustDeep = Color(0xFFB94708)
private val RustSurface = Color(0xFF17191B)
private val RustPanel = Color(0xFF202326)
private val RustLine = Color(0xFF493020)
private val RustTextMuted = Color(0xFFB6B9BC)

@Composable
fun RustDashboardScreen(
    theme: OxideTheme,
    workspace: File,
    fileCount: Int,
    notice: String,
    onOpen: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().background(Color(0xFF0B0D0F)),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .background(RustSurface, RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RustGearMark(42)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("OXIDE", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(5.dp))
                    Text("EDGE", color = RustOrange, fontSize = 21.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(5.dp))
                    Text("OS", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
                }
                Text("Build  •  Create  •  Explore", color = RustTextMuted, fontSize = 11.sp)
            }
            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = RustOrange,
                modifier = Modifier.size(25.dp).clickable { onOpen("Settings") })
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RustLaunchTile("Files", Icons.Default.Folder, Modifier.weight(1f)) { onOpen("Files") }
            RustLaunchTile("Apps", Icons.Default.Apps, Modifier.weight(1f)) { onOpen("Apps") }
            RustLaunchTile("Settings", Icons.Default.Settings, Modifier.weight(1f)) { onOpen("Settings") }
            RustLaunchTile("Terminal", Icons.Default.Code, Modifier.weight(1f)) { onOpen("Shell") }
        }

        RustSectionCard(title = "System Information", icon = Icons.Default.Info, onClick = { onOpen("System") }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RustGearMark(76)
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("OXIDE EDGE OS", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    RustInfoLine(Icons.Default.Android, "Device", "Android")
                    RustInfoLine(Icons.Default.Memory, "Architecture", android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown")
                    RustInfoLine(Icons.Default.Storage, "Workspace files", fileCount.toString())
                    RustInfoLine(Icons.Default.Code, "Engine", "Rust + CogFS")
                }
            }
        }

        RustSectionCard(title = "Recent Files", icon = Icons.Default.Folder, onClick = { onOpen("Files") }) {
            if (fileCount == 0) {
                Text("Your workspace is ready for files.", color = RustTextMuted, fontSize = 12.sp)
                Text("Open Files to create your first item.", color = RustTextMuted, fontSize = 11.sp)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Folder, contentDescription = null, tint = RustOrange, modifier = Modifier.size(27.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Oxide Edge OS workspace", color = Color.White, fontSize = 13.sp)
                        Text("$fileCount stored entries", color = RustTextMuted, fontSize = 11.sp)
                    }
                    Text("OPEN", color = RustOrange, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        RustSectionCard(title = "Quick Actions", icon = Icons.Default.Bolt) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                RustQuickAction("New File", Icons.Default.Description, Modifier.weight(1f)) { onOpen("Files") }
                RustQuickAction("New Folder", Icons.Default.Folder, Modifier.weight(1f)) { onOpen("Files") }
                RustQuickAction("Open App", Icons.Default.Apps, Modifier.weight(1f)) { onOpen("Apps") }
                RustQuickAction("Settings", Icons.Default.Settings, Modifier.weight(1f)) { onOpen("Settings") }
            }
        }

        Row(
            Modifier.fillMaxWidth().background(Color(0xFF10251C), RoundedCornerShape(16.dp))
                .then(Modifier),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF22C978),
                modifier = Modifier.padding(start = 14.dp).size(22.dp))
            Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp).weight(1f)) {
                Text("System Ready", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(notice, color = Color(0xFFB8C9BF), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun RustGearMark(size: Int) {
    Box(
        Modifier.size(size.dp).background(
            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                listOf(RustOrange, RustDeep)
            ),
            shape = RoundedCornerShape(50)
        ),
        contentAlignment = Alignment.Center
    ) {
        Text("R", color = Color(0xFF17110D), fontSize = (size * 0.58f).sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun RustLaunchTile(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.height(104.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = RustPanel),
        border = BorderStroke(1.dp, RustLine)
    ) {
        Column(Modifier.fillMaxSize().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = label, tint = RustOrange, modifier = Modifier.size(31.dp))
            Spacer(Modifier.height(8.dp))
            Text(label, color = Color.White, fontSize = 11.sp, maxLines = 1)
        }
    }
}

@Composable
private fun RustSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = RustSurface),
        border = BorderStroke(1.dp, RustLine)
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = RustOrange, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(11.dp))
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (onClick != null) Text("›", color = RustOrange, fontSize = 25.sp)
            }
            HorizontalDivider(color = RustLine)
            Column(Modifier.fillMaxWidth().padding(14.dp), content = content)
        }
    }
}

@Composable
private fun RustInfoLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = RustTextMuted, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(9.dp))
        Text(label, color = RustTextMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun RustQuickAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier.height(76.dp).background(RustPanel, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick).padding(horizontal = 3.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = RustOrange, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(5.dp))
        Text(label, color = Color.White, fontSize = 9.sp, maxLines = 1)
    }
}
