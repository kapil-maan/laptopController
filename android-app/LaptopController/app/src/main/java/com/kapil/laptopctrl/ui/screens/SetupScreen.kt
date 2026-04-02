// ui/screens/SetupScreen.kt
package com.kapil.laptopctrl.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.kapil.laptopctrl.data.ServerConfig
import com.kapil.laptopctrl.viewmodel.MainViewModel
import com.kapil.laptopctrl.viewmodel.ConnectionState

@Composable
fun SetupScreen(
    viewModel: MainViewModel,
    connectionState: ConnectionState
) {
    var ip by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("8765") }
    var token by remember { mutableStateOf("") }
    var tokenVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Icon(
            imageVector = Icons.Default.Laptop,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Text("Connect to Laptop", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Make sure both devices are on the same WiFi network",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        // ─── IP Input ──────────────────────────────────────────────────
        OutlinedTextField(
            value = ip,
            onValueChange = { ip = it.trim() },
            label = { Text("Laptop IP Address") },
            placeholder = { Text("e.g. 192.168.1.100") },
            leadingIcon = { Icon(Icons.Default.Wifi, null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        // ─── Port Input ────────────────────────────────────────────────
        OutlinedTextField(
            value = port,
            onValueChange = { port = it.trim() },
            label = { Text("Port") },
            placeholder = { Text("8765") },
            leadingIcon = { Icon(Icons.Default.Router, null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        // ─── Token Input ───────────────────────────────────────────────
        OutlinedTextField(
            value = token,
            onValueChange = { token = it.trim() },
            label = { Text("Auth Token") },
            placeholder = { Text("your-secret-token") },
            leadingIcon = { Icon(Icons.Default.Key, null) },
            trailingIcon = {
                IconButton(onClick = { tokenVisible = !tokenVisible }) {
                    Icon(
                        if (tokenVisible) Icons.Default.VisibilityOff
                        else Icons.Default.Visibility,
                        null
                    )
                }
            },
            visualTransformation = if (tokenVisible) VisualTransformation.None
            else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        // ─── Error Message ─────────────────────────────────────────────
        AnimatedVisibility(visible = connectionState.error != null) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Error, null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        connectionState.error ?: "",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // ─── Connect Button ────────────────────────────────────────────
        Button(
            onClick = {
                if (ip.isNotBlank() && token.isNotBlank()) {
                    viewModel.connectToServer(
                        ServerConfig(
                            ip = ip,
                            port = port.toIntOrNull() ?: 8765,
                            token = token
                        )
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            enabled = ip.isNotBlank() && token.isNotBlank()
                    && !connectionState.isConnecting
        ) {
            if (connectionState.isConnecting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text("Connecting...")
            } else {
                Icon(Icons.Default.Link, null,
                    modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Connect", style = MaterialTheme.typography.titleMedium)
            }
        }

        // ─── How to find IP (helper) ───────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "How to find your Laptop IP:",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.height(8.dp))
                listOf(
                    "Windows → Run → cmd → ipconfig",
                    "Mac → System Preferences → Network",
                    "Linux → ip addr show",
                    "Look for 192.168.x.x or 10.x.x.x"
                ).forEach { hint ->
                    Row(modifier = Modifier.padding(vertical = 2.dp)) {
                        Text("• ", color = MaterialTheme.colorScheme.primary)
                        Text(hint, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}