// MainActivity.kt
package com.kapil.laptopctrl

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.kapil.laptopctrl.ui.screens.*
import com.kapil.laptopctrl.ui.theme.LaptopControllerTheme
import com.kapil.laptopctrl.viewmodel.MainViewModel
import dagger.hilt.android.AndroidEntryPoint

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Home",    Icons.Default.Home)
    object Trackpad  : Screen("trackpad",  "Trackpad",Icons.Default.Mouse)
    object Keyboard  : Screen("keyboard",  "Keys",    Icons.Default.Keyboard)
    object Media     : Screen("media",     "Media",   Icons.Default.MusicNote)
    object More      : Screen("more",      "More",    Icons.Default.MoreHoriz)
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LaptopControllerTheme(darkTheme = true) {
                LaptopControllerApp(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaptopControllerApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val systemInfo     by viewModel.systemInfo.collectAsStateWithLifecycle()

    val bottomScreens = listOf(
        Screen.Dashboard, Screen.Trackpad,
        Screen.Keyboard,  Screen.Media, Screen.More
    )

    // If not connected → show Setup
    if (!connectionState.isConnected) {
        SetupScreen(viewModel = viewModel, connectionState = connectionState)
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("LaptopController") },
                actions = {
                    Icon(
                        imageVector = Icons.Default.Circle,
                        contentDescription = "Connected",
                        tint = androidx.compose.ui.graphics.Color(0xFF4CAF50)
                    )
                    IconButton(onClick = { viewModel.disconnect() }) {
                        Icon(Icons.Default.LinkOff, "Disconnect")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                bottomScreens.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, screen.label) },
                        label = { Text(screen.label) },
                        selected = currentDestination
                            ?.hierarchy
                            ?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    systemInfo = systemInfo,
                    onNavigate = { route -> navController.navigate(route) }
                )
            }
            composable(Screen.Trackpad.route) {
                TrackpadScreen(mouseManager = viewModel.mouseWsManager)
            }
            composable(Screen.Keyboard.route) {
                KeyboardScreen(viewModel = viewModel)
            }
            composable(Screen.Media.route) {
                MediaScreen(viewModel = viewModel)
            }
            composable(Screen.More.route) {
                MoreScreen(viewModel = viewModel, systemInfo = systemInfo)
            }
        }
    }
}