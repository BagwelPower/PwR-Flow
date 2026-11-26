package app.pwrflow.ui.navigation

import androidx.annotation.StringRes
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.pwrflow.R
import app.pwrflow.ui.components.BatteryOptimizationPrompt
import app.pwrflow.ui.history.HistoryRoute
import app.pwrflow.ui.settings.SettingsRoute
import app.pwrflow.ui.subjects.SubjectsRoute
import app.pwrflow.ui.stats.StatsRoute
import app.pwrflow.ui.tasks.TasksRoute
import app.pwrflow.ui.timer.TimerRoute

enum class TopLevel(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    Timer("timer", R.string.nav_timer, Icons.Outlined.Timer),
    Tasks("tasks", R.string.nav_tasks, Icons.Outlined.Checklist),
    Stats("stats", R.string.nav_stats, Icons.Outlined.BarChart),
    Settings("settings", R.string.nav_settings, Icons.Outlined.Settings),
}

/** Secondary screens (no bottom bar). */
object Routes {
    const val SUBJECTS = "subjects"
    const val HISTORY = "history"
}

@Composable
fun PwrFlowRoot() {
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
            composable(TopLevel.Stats.route) { StatsRoute(onOpen = { route -> navController.navigate(route) }) }
            composable(Routes.HISTORY) { HistoryRoute(onBack = { navController.popBackStack() }) }
            composable(TopLevel.Settings.route) {
                SettingsRoute(onOpen = { route -> navController.navigate(route) })
            }
            composable(Routes.SUBJECTS) { SubjectsRoute(onBack = { navController.popBackStack() }) }
        }
    }
    BatteryOptimizationPrompt()
}
