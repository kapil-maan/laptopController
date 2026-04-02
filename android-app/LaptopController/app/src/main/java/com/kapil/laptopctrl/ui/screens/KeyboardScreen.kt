// ui/screens/KeyboardScreen.kt
package com.kapil.laptopctrl.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kapil.laptopctrl.viewmodel.MainViewModel

// ── Data model for a macro button ─────────────────────────────────────────
data class MacroButton(
    val label: String,
    val keys: List<String>,   // passed to pressHotkey
    val isSingleKey: Boolean = false  // passed to pressKey if true
)

@Composable
fun KeyboardScreen(viewModel: MainViewModel) {
    var inputText by remember { mutableStateOf("") }

    // Predefined macro list
    val macros = remember {
        listOf(
            MacroButton("Ctrl+C",       listOf("ctrl", "c")),
            MacroButton("Ctrl+V",       listOf("ctrl", "v")),
            MacroButton("Ctrl+X",       listOf("ctrl", "x")),
            MacroButton("Ctrl+Z",       listOf("ctrl", "z")),
            MacroButton("Ctrl+Y",       listOf("ctrl", "y")),
            MacroButton("Ctrl+A",       listOf("ctrl", "a")),
            MacroButton("Ctrl+S",       listOf("ctrl", "s")),
            MacroButton("Ctrl+W",       listOf("ctrl", "w")),
            MacroButton("Alt+F4",       listOf("alt", "f4")),
            MacroButton("Alt+Tab",      listOf("alt", "tab")),
            MacroButton("Win+D",        listOf("win", "d")),
            MacroButton("Win+L",        listOf("win", "l")),
            MacroButton("Ctrl+Alt+Del", listOf("ctrl", "alt", "delete")),
            MacroButton("PrtSc",        listOf("printscreen")),
            MacroButton("Escape",       listOf("escape"), isSingleKey = true),
            MacroButton("Enter",        listOf("enter"),  isSingleKey = true),
            MacroButton("Tab",          listOf("tab"),    isSingleKey = true),
            MacroButton("Backspace",    listOf("backspace"), isSingleKey = true),
            MacroButton("Delete",       listOf("delete"), isSingleKey = true),
            MacroButton("Home",         listOf("home"),   isSingleKey = true),
            MacroButton("End",          listOf("end"),    isSingleKey = true),
            MacroButton("Page Up",      listOf("pageup"), isSingleKey = true),
            MacroButton("Page Down",    listOf("pagedown"), isSingleKey = true),
            MacroButton("F5 Refresh",   listOf("f5"),     isSingleKey = true),
            MacroButton("F11 Fullscr",  listOf("f11"),    isSingleKey = true),
            MacroButton("Win+↑",        listOf("win", "up")),
            MacroButton("Win+↓",        listOf("win", "down")),
            MacroButton("Win+←",        listOf("win", "left")),
            MacroButton("Win+→",        listOf("win", "right")),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {

        // ─── Text Input Row ───────────────────────────────────────────
        Text(
            text = "Type Text",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Enter text to type on laptop...") },
                modifier = Modifier.weight(1f),
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp)
            )
            IconButton(
                onClick = {
                    if (inputText.isNotEmpty()) {
                        viewModel.typeText(inputText)
                        inputText = ""
                    }
                },
                modifier = Modifier
                    .size(56.dp)
                    .padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send text",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ─── Arrow Keys ───────────────────────────────────────────────
        Text(
            text = "Arrow Keys",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            ArrowKey("▲") { viewModel.pressKey("up") }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ArrowKey("◄") { viewModel.pressKey("left") }
                ArrowKey("▼") { viewModel.pressKey("down") }
                ArrowKey("►") { viewModel.pressKey("right") }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ─── Macro Grid ───────────────────────────────────────────────
        Text(
            text = "Shortcuts & Macros",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.heightIn(max = 800.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(macros) { macro ->
                Button(
                    onClick = {
                        if (macro.isSingleKey) {
                            viewModel.pressKey(macro.keys.first())
                        } else {
                            viewModel.pressHotkey(macro.keys)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    contentPadding = PaddingValues(4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(
                        text = macro.label,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ArrowKey(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.size(56.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(text = label, fontSize = 18.sp)
    }
}