package app.fokuskutusu.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.fokuskutusu.R
import app.fokuskutusu.ui.components.BatteryOptimizationPrompt
import app.fokuskutusu.ui.stats.StatsRoute
import app.fokuskutusu.ui.tasks.TasksRoute
import app.fokuskutusu.ui.timer.TimerRoute

enum class TopLevel(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    Timer("timer", R.string.nav_timer, Icons.Outlined.Timer),
    Tasks("tasks", R.string.nav_tasks, Icons.Outlined.Checklist),
    Stats("stats", R.string.nav_stats, Icons.Outlined.BarChart),
    Settings("settings", R.string.nav_settings, Icons.Outlined.Settings),
}

@Composable
fun FokusRoot() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentDestination = backStack?.destination
    val showBottomBar = TopLevel.entries.any { it.route == currentDestination?.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevel.entries.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(stringResource(item.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = TopLevel.Timer.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(TopLevel.Timer.route) { TimerRoute() }
            composable(TopLevel.Tasks.route) { TasksRoute() }
            composable(TopLevel.Stats.route) { StatsRoute(onShare = {}) }
            composable(TopLevel.Settings.route) { Placeholder(stringResource(TopLevel.Settings.label)) }
        }
    }
    BatteryOptimizationPrompt()
}

@Composable
private fun Placeholder(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(title)
    }
}
