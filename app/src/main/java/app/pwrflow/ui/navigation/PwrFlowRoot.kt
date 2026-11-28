package app.pwrflow.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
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
import androidx.compose.runtime.CompositionLocalProvider
import app.pwrflow.ui.components.LocalTips
import app.pwrflow.ui.components.Tip
import app.pwrflow.ui.components.TipsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import app.pwrflow.ui.profile.OnboardingScreen
import app.pwrflow.ui.profile.PermissionsSetupRoute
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
import app.pwrflow.ui.plan.PlanRoute
import app.pwrflow.ui.appContainer
import app.pwrflow.ui.components.BatteryOptimizationPrompt
import app.pwrflow.ui.badges.BadgesRoute
import app.pwrflow.ui.devicecheck.DeviceCheckRoute
import app.pwrflow.ui.exams.ExamEditorRoute
import app.pwrflow.ui.exams.ExamsRoute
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
    Exams("exams", R.string.nav_exams, Icons.AutoMirrored.Outlined.Assignment),
    Settings("settings", R.string.nav_settings, Icons.Outlined.Settings),
}

/** Secondary screens (no bottom bar). */
object Routes {
    const val SUBJECTS = "subjects"
    const val HISTORY = "history"
    const val BADGES = "badges"
    const val DEVICE_CHECK = "device_check"
    const val PLAN = "plan"
    const val EXAM_EDIT = "exam_edit/{id}"
    const val NEW_ID = "new"

    fun examEdit(id: String?) = "exam_edit/${id ?: NEW_ID}"
}

@Composable
fun PwrFlowRoot() {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    // null = not decided yet (avoids flashing the onboarding for existing users).
    var step by remember { mutableStateOf<SetupStep?>(null) }
    LaunchedEffect(Unit) { step = if (container.profileManager.needsOnboarding()) SetupStep.LEVEL else SetupStep.DONE }
    when (step) {
        SetupStep.LEVEL -> {
            OnboardingScreen(onDone = { level ->
                scope.launch {
                    container.profileManager.setLevel(level)
                    step = SetupStep.PERMISSIONS
                }
            })
            return
        }
        SetupStep.PERMISSIONS -> {
            PermissionsSetupRoute(onDone = {
                scope.launch {
                    // Battery optimization was covered here; do not ask again with the separate dialog.
                    container.settingsStore.setBatteryPromptShown()
                    step = SetupStep.DONE
                }
            })
            return
        }
        else -> Unit
    }
    MainScaffold(showBatteryPrompt = step == SetupStep.DONE)
}

private enum class SetupStep { LEVEL, PERMISSIONS, DONE }

@Composable
private fun MainScaffold(showBatteryPrompt: Boolean) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentDestination = backStack?.destination
    val showBottomBar = TopLevel.entries.any { it.route == currentDestination?.route }

    val navRequest by appContainer().navigationRequests.collectAsState()
    val requestsContainer = appContainer()
    LaunchedEffect(navRequest) {
        navRequest?.let { route ->
            requestsContainer.navigationRequests.value = null
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    // A start request from the widget or tile always lands on the timer screen, which starts the session.
    val startRequested by appContainer().startRequests.collectAsState()
    LaunchedEffect(startRequested) {
        if (startRequested) {
            navController.navigate(TopLevel.Timer.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    // One-time tips: nothing is shown until the stored state has loaded.
    val tipsContainer = appContainer()
    val tipScope = rememberCoroutineScope()
    val seenTips by tipsContainer.settingsStore.seenTips.collectAsState(initial = null)
    val tips = remember(seenTips) {
        TipsState(
            unseen = seenTips?.let { seen -> Tip.entries.filter { it.name !in seen }.toSet() }.orEmpty(),
            dismiss = { tip -> tipScope.launch { tipsContainer.settingsStore.markTipSeen(tip.name) } },
        )
    }

    // Tablets and phones on their side get a side rail instead of a bottom bar.
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val navigateTop: (TopLevel) -> Unit = { item ->
        navController.navigate(item.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val isSelected: (TopLevel) -> Boolean = { item -> currentDestination?.hierarchy?.any { it.route == item.route } == true }

    CompositionLocalProvider(LocalTips provides tips) {
    Scaffold(
        bottomBar = {
            if (showBottomBar && !wide) {
                NavigationBar {
                    TopLevel.entries.forEach { item ->
                        NavigationBarItem(
                            selected = isSelected(item),
                            onClick = { navigateTop(item) },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(stringResource(item.label), maxLines = 1) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)) {
            if (showBottomBar && wide) {
                NavigationRail(Modifier.fillMaxHeight()) {
                    Spacer(Modifier.weight(1f))
                    TopLevel.entries.forEach { item ->
                        NavigationRailItem(
                            selected = isSelected(item),
                            onClick = { navigateTop(item) },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(stringResource(item.label), maxLines = 1) },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
            // Lists and forms stay readable on big screens; the timer manages its own two-pane layout.
            val onTimer = currentDestination?.route == TopLevel.Timer.route
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                NavHost(
                    navController = navController,
                    startDestination = TopLevel.Timer.route,
                    modifier = if (onTimer) Modifier.fillMaxSize() else Modifier.widthIn(max = 840.dp).fillMaxSize(),
                ) {
                    composable(TopLevel.Timer.route) { TimerRoute(onOpenPlan = { navController.navigate(Routes.PLAN) }) }
                    composable(Routes.PLAN) { PlanRoute(onBack = { navController.popBackStack() }) }
                    composable(TopLevel.Tasks.route) { TasksRoute() }
                    composable(TopLevel.Stats.route) { StatsRoute(onOpen = { route -> navController.navigate(route) }) }
                    composable(Routes.HISTORY) { HistoryRoute(onBack = { navController.popBackStack() }) }
                    composable(Routes.BADGES) { BadgesRoute(onBack = { navController.popBackStack() }) }
                    composable(Routes.DEVICE_CHECK) {
                        DeviceCheckRoute(
                            onBack = { navController.popBackStack() },
                            onTestStarted = {
                                navController.navigate(TopLevel.Timer.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                        )
                    }
                    composable(TopLevel.Exams.route) { ExamsRoute(onEdit = { navController.navigate(Routes.examEdit(it)) }) }
                    composable(Routes.EXAM_EDIT) { entry ->
                        val id = entry.arguments?.getString("id")?.takeIf { it != Routes.NEW_ID }
                        ExamEditorRoute(examId = id, onDone = { navController.popBackStack() })
                    }
                    composable(TopLevel.Settings.route) {
                        SettingsRoute(onOpen = { route -> navController.navigate(route) })
                    }
                    composable(Routes.SUBJECTS) { SubjectsRoute(onBack = { navController.popBackStack() }) }
                }
            }
        }
    }
    }
    if (showBatteryPrompt) BatteryOptimizationPrompt()
}
