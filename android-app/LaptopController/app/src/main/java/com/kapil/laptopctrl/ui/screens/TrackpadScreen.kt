// ui/screens/TrackpadScreen.kt
package com.kapil.laptopctrl.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.unit.dp
import com.kapil.laptopctrl.network.MouseWebSocketManager
import kotlinx.coroutines.launch

@Composable
fun TrackpadScreen(mouseManager: MouseWebSocketManager) {
    val coroutineScope = rememberCoroutineScope()
    var sensitivity by remember { mutableFloatStateOf(2.5f) }
    var lastX by remember { mutableFloatStateOf(0f) }
    var lastY by remember { mutableFloatStateOf(0f) }
    var isFirstTouch by remember { mutableStateOf(true) }
    var fingerCount by remember { mutableIntStateOf(0) }
    var scrollAccum by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // ─── Trackpad Area ─────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF1E1E1E))
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pointers = event.changes.filter { it.pressed }
                            fingerCount = pointers.size

                            when {
                                // ── Single finger: Move mouse ──────
                                fingerCount == 1 -> {
                                    val pointer = pointers[0]
                                    if (!isFirstTouch &&
                                        pointer.positionChange() != androidx.compose.ui.geometry.Offset.Zero) {
                                        val dx = (pointer.position.x - lastX) * sensitivity
                                        val dy = (pointer.position.y - lastY) * sensitivity
                                        mouseManager.sendMove(dx.toInt(), dy.toInt())
                                    }
                                    lastX = pointer.position.x
                                    lastY = pointer.position.y
                                    isFirstTouch = false
                                }

                                // ── Two fingers: Scroll ────────────
                                fingerCount == 2 -> {
                                    val avgY = pointers.map { it.position.y }.average().toFloat()
                                    if (!isFirstTouch) {
                                        scrollAccum += (avgY - lastY)
                                        if (Math.abs(scrollAccum) > 5) {
                                            mouseManager.sendScroll(
                                                -(scrollAccum / 5).toInt()
                                            )
                                            scrollAccum = 0f
                                        }
                                    }
                                    lastY = avgY
                                    lastX = pointers.map { it.position.x }.average().toFloat()
                                    isFirstTouch = false
                                }
                            }

                            // Reset on finger lift
                            if (event.changes.all { !it.pressed }) {
                                isFirstTouch = true
                                scrollAccum = 0f
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { mouseManager.sendClick("left") },
                        onDoubleTap = { mouseManager.sendDoubleClick() },
                        onLongPress = { mouseManager.sendRightClick() }
                    )
                }
        ) {
            Text(
                text = when (fingerCount) {
                    0 -> "Touch to control mouse"
                    1 -> "Moving cursor..."
                    2 -> "Scrolling..."
                    else -> "Gesture not supported"
                },
                color = Color(0xFF666666),
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ─── Mouse Buttons ─────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Button(
                onClick = { mouseManager.sendClick("left") },
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
            ) { Text("LEFT") }

            Spacer(modifier = Modifier.width(2.dp))

            Button(
                onClick = { mouseManager.sendClick("middle") },
                modifier = Modifier.weight(0.6f).height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                ),
                shape = RoundedCornerShape(0.dp)
            ) { Text("MID") }

            Spacer(modifier = Modifier.width(2.dp))

            Button(
                onClick = { mouseManager.sendClick("right") },
                modifier = Modifier.weight(1f).height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary
                ),
                shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
            ) { Text("RIGHT") }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ─── Sensitivity Slider ────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sensitivity",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.width(90.dp)
            )
            Slider(
                value = sensitivity,
                onValueChange = { sensitivity = it },
                valueRange = 0.5f..5f,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = String.format("%.1f", sensitivity),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.width(36.dp)
            )
        }
    }
}