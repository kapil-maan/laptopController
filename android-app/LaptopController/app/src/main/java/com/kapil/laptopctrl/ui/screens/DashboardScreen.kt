// ui/screens/DashboardScreen.kt
package com.kapil.laptopctrl.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kapil.laptopctrl.viewmodel.SystemInfoState

data class DashboardTile(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val route: String
)

@Composable
fun DashboardScreen(
    systemInfo: SystemInfoState,
    onNavigate: (String) -> Unit
) {
    val tiles = listOf(
        DashboardTile("Trackpad",  Icons.Default.Mouse,       Color(0xFF1565C0), "trackpad"),
        DashboardTile("Keyboard",  Icons.Default.Keyboard,    Color(0xFF2E7D32), "keyboard"),
        DashboardTile("Media",     Icons.Default.MusicNote,   Color(0xFF6A1B9A), "media"),
        DashboardTile("Screen",    Icons.Default.Tv,          Color(0xFFBF360C), "screen"),
        DashboardTile("Terminal",  Icons.Default.Terminal,    Color(0xFF004D40), "more"),
        DashboardTile("System",    Icons.Default.Settings,    Color(0xFF37474F), "more")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Status bar
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                StatusChip("CPU", "${systemInfo.cpuPercent.toInt()}%")
                StatusChip("RAM", "${systemInfo.ramPercent.toInt()}%")
                StatusChip(
                    "Battery",
                    systemInfo.batteryPercent?.let { "${it.toInt()}%" } ?: "N/A"
                )
            }
        }

        // Grid tiles
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(tiles) { tile ->
                DashboardCard(tile = tile, onClick = { onNavigate(tile.route) })
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DashboardCard(tile: DashboardTile, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = tile.color.copy(alpha = 0.12f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = tile.icon,
                contentDescription = tile.label,
                tint = tile.color,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = tile.label,
                style = MaterialTheme.typography.titleSmall,
                color = tile.color,
                fontSize = 15.sp
            )
        }
    }
}