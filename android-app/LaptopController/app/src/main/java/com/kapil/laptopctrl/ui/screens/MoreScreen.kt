// ui/screens/MoreScreen.kt
package com.kapil.laptopctrl.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kapil.laptopctrl.viewmodel.MainViewModel
import com.kapil.laptopctrl.viewmodel.SystemInfoState

@Composable
fun MoreScreen(
    viewModel: MainViewModel,
    systemInfo: SystemInfoState
) {
    var commandText by remember { mutableStateOf("") }
    // Fix: observe commandResult from ViewModel instead of local state
    val commandResult by viewModel.commandResult.collectAsStateWithLifecycle()
    var showShutdownDialog by remember { mutableStateOf(false) }
    var shutdownAction by remember { mutableStateOf("") }

    // Confirmation Dialog
    if (showShutdownDialog) {
        AlertDialog(
            onDismissRequest = { showShutdownDialog = false },
            title = { Text("Confirm: $shutdownAction") },
            text = { Text("Are you sure you want to $shutdownAction the laptop?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (shutdownAction) {
                            "Shutdown" -> viewModel.shutdown()
                            "Restart"  -> viewModel.restart()
                            "Sleep"    -> viewModel.sleep()
                            "Lock"     -> viewModel.lock()
                        }
                        showShutdownDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text("Yes") }
            },
            dismissButton = {
                TextButton(onClick = { showShutdownDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // ─── System Stats Card ────────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("System Stats", style = MaterialTheme.typography.titleMedium)

                StatRow(
                    label = "CPU",
                    percent = systemInfo.cpuPercent.toFloat(),
                    color = when {
                        systemInfo.cpuPercent > 80 -> Color(0xFFE53935)
                        systemInfo.cpuPercent > 60 -> Color(0xFFFB8C00)
                        else -> Color(0xFF43A047)
                    }
                )
                StatRow(
                    label = "RAM",
                    percent = systemInfo.ramPercent.toFloat(),
                    subtitle = "${systemInfo.ramUsedGb}/${systemInfo.ramTotalGb} GB",
                    color = MaterialTheme.colorScheme.primary
                )
                StatRow(
                    label = "Disk",
                    percent = systemInfo.diskPercent.toFloat(),
                    color = MaterialTheme.colorScheme.secondary
                )

                systemInfo.batteryPercent?.let { bat ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Battery", style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (systemInfo.batteryPlugged == true)
                                    Icons.Default.BatteryChargingFull
                                else Icons.Default.Battery5Bar,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${bat.toInt()}%")
                        }
                    }
                }
            }
        }

        // ─── Power Actions ────────────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Power", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("Shutdown", Icons.Default.PowerOff, Color(0xFFE53935)),
                        Triple("Restart",  Icons.Default.Refresh,  Color(0xFFFB8C00)),
                        Triple("Sleep",    Icons.Default.Bedtime,  Color(0xFF5E35B1)),
                        Triple("Lock",     Icons.Default.Lock,     Color(0xFF1E88E5))
                    ).forEach { (label, icon, color) ->
                        PowerButton(
                            label = label,
                            icon = icon,
                            color = color,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                shutdownAction = label
                                showShutdownDialog = true
                            }
                        )
                    }
                }
            }
        }

        // ─── Quick Launch ─────────────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Quick Launch", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 12.dp))

                val quickApps = listOf(
                    Pair("Explorer",   "explorer.exe"),
                    Pair("Notepad",    "notepad.exe"),
                    Pair("Calculator", "calc.exe"),
                    Pair("Task Mgr",   "taskmgr.exe"),
                    Pair("CMD",        "cmd.exe"),
                    Pair("Settings",   "start ms-settings:")
                )

                LazyVerticalGrid3Col(quickApps) { cmd ->
                    viewModel.runCommand(cmd)
                }
            }
        }

        // ─── Terminal ─────────────────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Terminal", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = commandText,
                        onValueChange = { commandText = it },
                        placeholder = { Text("Enter shell command...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            if (commandText.isNotBlank()) {
                                viewModel.runCommand(commandText)
                                commandText = ""
                            }
                        }
                    ) { Text("Run") }
                }

                // Fix: show terminal output from ViewModel StateFlow
                if (commandResult.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Output",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { viewModel.clearCommandResult() },
                            contentPadding = PaddingValues(4.dp)
                        ) {
                            Text("Clear", fontSize = 11.sp)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp, max = 200.dp),
                        color = Color(0xFF1E1E1E),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = commandResult,
                            color = Color(0xFF00FF00),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatRow(
    label: String,
    percent: Float,
    subtitle: String = "",
    color: Color
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                if (subtitle.isNotEmpty()) "${percent.toInt()}% ($subtitle)"
                else "${percent.toInt()}%",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = (percent / 100f).coerceIn(0f, 1f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = color,
            trackColor = color.copy(alpha = 0.2f)
        )
    }
}

@Composable
private fun PowerButton(
    label: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        contentPadding = PaddingValues(4.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label,
                modifier = Modifier.size(20.dp))
            Text(label, fontSize = 10.sp)
        }
    }
}

@Composable
private fun LazyVerticalGrid3Col(
    items: List<Pair<String, String>>,
    onItemClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { (label, cmd) ->
                    OutlinedButton(
                        onClick = { onItemClick(cmd) },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(4.dp)
                    ) {
                        Text(label, fontSize = 11.sp)
                    }
                }
                // Fill empty slots
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
