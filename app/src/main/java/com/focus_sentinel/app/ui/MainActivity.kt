package com.focus_sentinel.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.focus_sentinel.app.R
import com.focus_sentinel.app.ui.theme.FocusSentinelTheme
import com.focus_sentinel.app.ui.session.SessionViewModel
import com.focus_sentinel.app.ui.settings.SettingsScreen
import com.focus_sentinel.app.ui.history.HistoryScreen
import com.focus_sentinel.app.ui.statistics.StatisticsScreen
import com.focus_sentinel.app.ui.dashboard.DashboardScreen

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FocusSentinelTheme(darkTheme = true) {
                FocusSentinelApp()
            }
        }
    }
}

@Composable
fun FocusSentinelApp() {
    val navController = rememberNavController()
    val sessionVm: SessionViewModel = viewModel()

    Scaffold(
        bottomBar = {
            MainBottomNav(navController, sessionVm)
        }
    ) { padding ->
        NavHost(navController, startDestination = "dashboard", Modifier.padding(padding)) {
            composable("dashboard") { DashboardScreen(navController, sessionVm) }
            composable("focus") { FocusScreen(navController, sessionVm) }
            composable("statistics") { StatisticsScreen(navController, sessionVm) }
            composable("history") { HistoryScreen(navController) }
            composable("settings") { SettingsScreen(navController) }
        }
    }
}

@Composable
fun MainBottomNav(navController: androidx.navigation.NavHostController, sessionVm: SessionViewModel) {
    val items = listOf(
        BottomNavItem("dashboard", "Dashboard", Icons.Default.Dashboard),
        BottomNavItem("focus", "Focus", Icons.Default.Panorama),
        BottomNavItem("statistics", "Statistics", Icons.Default.BarChart),
        BottomNavItem("history", "History", Icons.Default.History),
        BottomNavItem("settings", "Settings", Icons.Default.Settings)
    )
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.route ?: "dashboard"

    BottomNavigation {
        items.forEach { item ->
            val selected = currentRoute == item.route
            BottomNavigationItem(
                icon = { Icon(imageVector = item.icon, contentDescription = null) },
                label = { Text(item.label) },
                selected = selected,
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.startDestination.id) {
                            inclusive = true
                        }
                    }
                },
                colors = BottomNavigationDefaults.colors(
                    unselectedItemColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    selectedItemColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

private data class BottomNavItem(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
