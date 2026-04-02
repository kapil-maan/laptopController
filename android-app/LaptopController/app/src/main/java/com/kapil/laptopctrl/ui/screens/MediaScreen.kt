// ui/screens/MediaScreen.kt
package com.kapil.laptopctrl.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kapil.laptopctrl.viewmodel.MainViewModel

@Composable
fun MediaScreen(viewModel: MainViewModel) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(32.dp)
    ) {

        Spacer(modifier = Modifier.height(8.dp))

        // ─── Media Card ───────────────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Media Controls",
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }

        // ─── Playback Controls ────────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaIconButton(
                    icon = Icons.Default.SkipPrevious,
                    size = 48,
                    onClick = { viewModel.prevTrack() }
                )
                MediaIconButton(
                    icon = Icons.Default.PlayArrow,
                    size = 72,
                    isPrimary = true,
                    onClick = { viewModel.playPause() }
                )
                MediaIconButton(
                    icon = Icons.Default.SkipNext,
                    size = 48,
                    onClick = { viewModel.nextTrack() }
                )
            }
        }

        // ─── Volume Controls ──────────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Volume",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mute
                    FilledTonalIconButton(
                        onClick = { viewModel.mute() }
                    ) {
                        Icon(Icons.Default.VolumeOff, "Mute")
                    }

                    // Volume Down (hold-friendly)
                    FilledTonalIconButton(
                        onClick = { viewModel.volumeDown() }
                    ) {
                        Icon(Icons.Default.VolumeDown, "Volume Down")
                    }

                    // Volume label
                    Text(
                        text = "VOL",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Volume Up
                    FilledTonalIconButton(
                        onClick = { viewModel.volumeUp() }
                    ) {
                        Icon(Icons.Default.VolumeUp, "Volume Up")
                    }
                }

                // Quick volume row: Tap multiple times for bigger jumps
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("-5", "-1", "+1", "+5").forEachIndexed { index, label ->
                        OutlinedButton(
                            onClick = {
                                val times = if (label.contains("5")) 5 else 1
                                val isUp = label.startsWith("+")
                                repeat(times) {
                                    if (isUp) viewModel.volumeUp()
                                    else viewModel.volumeDown()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(4.dp)
                        ) {
                            Text(label, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // ─── Quick System Keys ────────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Presentation / Quick",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmallMacroButton("F5", Modifier.weight(1f)) {
                        viewModel.pressKey("f5")
                    }
                    SmallMacroButton("F11", Modifier.weight(1f)) {
                        viewModel.pressKey("f11")
                    }
                    SmallMacroButton("Esc", Modifier.weight(1f)) {
                        viewModel.pressKey("escape")
                    }
                    SmallMacroButton("🔇 Mic", Modifier.weight(1f)) {
                        // Windows mic mute: Win + Alt + K (Teams/Meet shortcut)
                        viewModel.pressHotkey(listOf("win", "alt", "k"))
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaIconButton(
    icon: ImageVector,
    size: Int,
    isPrimary: Boolean = false,
    onClick: () -> Unit
) {
    if (isPrimary) {
        FloatingActionButton(
            onClick = onClick,
            modifier = Modifier.size(size.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            shape = CircleShape
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size((size * 0.55f).dp),
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
    } else {
        FilledTonalIconButton(
            onClick = onClick,
            modifier = Modifier.size(size.dp),
            shape = CircleShape
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size((size * 0.55f).dp)
            )
        }
    }
}

@Composable
private fun SmallMacroButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        contentPadding = PaddingValues(4.dp),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(label, fontSize = 11.sp)
    }
}