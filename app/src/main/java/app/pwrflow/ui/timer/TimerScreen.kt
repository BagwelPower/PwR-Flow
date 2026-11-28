package app.pwrflow.ui.timer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import app.pwrflow.domain.sound.FocusSound
import app.pwrflow.ui.plan.TodayPlanCard
import app.pwrflow.ui.components.Tip
import app.pwrflow.ui.components.TipCard
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.pwrflow.R
import app.pwrflow.domain.timer.Phase
import app.pwrflow.ui.appContainer
import app.pwrflow.ui.formatClock
import app.pwrflow.domain.goal.goalProgress
import app.pwrflow.ui.stats.formatDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TimerRoute(onOpenPlan: () -> Unit = {}) {
    val container = appContainer()
    val vm: TimerViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                TimerViewModel(
                    container.timerController, container.settingsStore, container.taskRepository, container.subjectRepository,
                    container.sessionRepository, container.streakStore.state, studyPlan = container.studyPlanRepository.observePlan(),
                )
            }
        },
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val dnd = container.dndController

    var showDndDialog by rememberSaveable { mutableStateOf(false) }
    var showStopDialog by rememberSaveable { mutableStateOf(false) }
    var showHardStopDialog by rememberSaveable { mutableStateOf(false) }

    // Start flow: notification permission (Android 13+) -> DND access -> start.
    fun continueWithDndCheck() {
        if (dnd.hasAccess()) vm.startFocus() else showDndDialog = true
    }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { continueWithDndCheck() }

    val haptics = LocalHapticFeedback.current

    fun onStartClicked() {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        val needsNotificationPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsNotificationPermission) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            continueWithDndCheck()
        }
    }

    // Start request from the widget / Quick Settings tile.
    val startRequested by container.startRequests.collectAsStateWithLifecycle()
    LaunchedEffect(startRequested) {
        if (startRequested) {
            container.startRequests.value = false
            if (vm.uiState.value.mode == TimerMode.IDLE) onStartClicked()
        }
    }

    // Celebrate a freshly completed focus session once.
    val celebrated by container.timerStore.celebratedSession.collectAsStateWithLifecycle(initialValue = "")
    val celebration = state.game.celebration
    val scope = rememberCoroutineScope()
    val fresh = celebration != null && System.currentTimeMillis() - celebration.endedAt < CELEBRATION_WINDOW_MS
    if (state.mode == TimerMode.BREAK_READY && celebration != null && fresh && celebrated != "" && celebration.sessionId != celebrated) {
        CelebrationDialog(celebration, onDismiss = { scope.launch { container.timerStore.setCelebrated(celebration.sessionId) } })
    }

    val reachedZero = state.mode == TimerMode.RUNNING && state.remainingMs <= 0
    LaunchedEffect(reachedZero) {
        if (reachedZero) {
            delay(1_500) // give the foreground service the first chance
            vm.completeIfDue()
        }
    }

    TimerScreen(
        state = state,
        onStart = ::onStartClicked,
        onPause = vm::pause,
        onResume = vm::resume,
        onStop = {
            when {
                state.phase != Phase.FOCUS -> vm.stop()
                state.hardMode -> showHardStopDialog = true
                else -> showStopDialog = true
            }
        },
        onStartBreak = vm::startBreak,
        onSkipBreak = vm::skipBreak,
        onFocusMinutes = vm::changeFocusMinutes,
        onBreakMinutes = vm::changeBreakMinutes,
        onSelectTask = vm::selectTask,
        onHardMode = vm::setHardMode,
        onSelectSubject = vm::selectSubject,
        onPreset = vm::applyPreset,
        onSound = vm::setFocusSound,
        onOpenPlan = onOpenPlan,
    )

    if (showHardStopDialog) {
        HardModeStopDialog(
            onSolved = {
                showHardStopDialog = false
                vm.stop()
            },
            onDismiss = { showHardStopDialog = false },
        )
    }

    if (showDndDialog) {
        AlertDialog(
            onDismissRequest = { showDndDialog = false },
            title = { Text(stringResource(R.string.dnd_dialog_title)) },
            text = { Text(stringResource(R.string.dnd_dialog_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showDndDialog = false
                    runCatching { context.startActivity(dnd.accessSettingsIntent()) }
                }) { Text(stringResource(R.string.dnd_dialog_grant)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDndDialog = false
                    vm.startFocus()
                }) { Text(stringResource(R.string.dnd_dialog_without)) }
            },
        )
    }

    if (showStopDialog) {
        AlertDialog(
            onDismissRequest = { showStopDialog = false },
            title = { Text(stringResource(R.string.stop_dialog_title)) },
            text = { Text(stringResource(R.string.stop_dialog_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showStopDialog = false
                    vm.stop()
                }) { Text(stringResource(R.string.stop_dialog_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showStopDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
fun TimerScreen(
    state: TimerUiState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onStartBreak: () -> Unit,
    onSkipBreak: () -> Unit,
    onFocusMinutes: (Int) -> Unit,
    onBreakMinutes: (Int) -> Unit,
    onSelectTask: (String?) -> Unit,
    onHardMode: (Boolean) -> Unit = {},
    onSelectSubject: (String?) -> Unit = {},
    onPreset: (Int, Int) -> Unit = { _, _ -> },
    onSound: (FocusSound) -> Unit = {},
    onOpenPlan: () -> Unit = {},
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Wide landscape (tablet, phone on its side): ring on the left, controls on the right.
        val twoPane = maxWidth >= 600.dp && maxWidth > maxHeight
        val wideRing = (maxHeight - 200.dp).coerceIn(160.dp, 280.dp)
        val controls: @Composable ColumnScope.() -> Unit = {
            TimerControls(
                state = state,
                onStart = onStart,
                onPause = onPause,
                onResume = onResume,
                onStop = onStop,
                onStartBreak = onStartBreak,
                onSkipBreak = onSkipBreak,
                onFocusMinutes = onFocusMinutes,
                onBreakMinutes = onBreakMinutes,
                onSelectTask = onSelectTask,
                onHardMode = onHardMode,
                onSelectSubject = onSelectSubject,
                onPreset = onPreset,
                onSound = onSound,
                onOpenPlan = onOpenPlan,
            )
        }
        if (twoPane) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { TimerHeader(state, ringSize = wideRing) }
                Column(
                    Modifier.weight(1f).widthIn(max = 480.dp).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { controls() }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TimerHeader(state)
                Spacer(Modifier.height(20.dp))
                controls()
            }
        }
    }
}

/** Status, exam countdown, the ring and today's progress. */
@Composable
private fun ColumnScope.TimerHeader(state: TimerUiState, ringSize: Dp = 280.dp) {
    val label = when {
        state.mode == TimerMode.BREAK_READY -> stringResource(R.string.timer_label_break_ready)
        state.mode == TimerMode.PAUSED -> stringResource(R.string.timer_label_paused)
        state.phase == Phase.FOCUS -> stringResource(R.string.timer_label_focus)
        state.phase == Phase.BREAK && state.isLongBreak -> stringResource(R.string.timer_label_long_break)
        state.phase == Phase.BREAK -> stringResource(R.string.timer_label_break)
        else -> stringResource(R.string.timer_label_ready)
    }
    if (state.mode == TimerMode.IDLE || state.mode == TimerMode.BREAK_READY) {
        StreakLevelBar(state.game)
        Spacer(Modifier.height(10.dp))
    }
    state.examDaysLeft?.let { days ->
        ExamCountdownChip(state.examName, days)
        Spacer(Modifier.height(12.dp))
    }
    Text(label, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    Box(Modifier.height(36.dp), contentAlignment = Alignment.Center) {
        if (state.dndActive) {
            AssistChip(
                onClick = {},
                label = { Text(stringResource(R.string.timer_dnd_active)) },
                leadingIcon = {
                    Icon(Icons.Outlined.DoNotDisturbOn, null, Modifier.size(AssistChipDefaults.IconSize))
                },
            )
        }
    }
    Spacer(Modifier.height(12.dp))

    TimerRing(
        ringSize = ringSize,
        progress = if (state.mode == TimerMode.IDLE || state.mode == TimerMode.BREAK_READY) 0f else state.progress,
        isBreak = state.phase == Phase.BREAK || state.mode == TimerMode.BREAK_READY,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                formatClock(state.remainingMs),
                fontSize = (64 * ringSize.value / 280).sp,
                fontWeight = FontWeight.Light,
                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
            )
            listOfNotNull(state.activeSubjectName, state.activeTaskTitle).joinToString(" · ").ifEmpty { null }?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.width(200.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    TodayProgress(state.todaySec, state.dailyGoalMinutes)
    if (state.longBreakEnabled && state.mode == TimerMode.IDLE) {
        Spacer(Modifier.height(10.dp))
        CycleDots(done = state.completedInCycle.coerceAtMost(state.longBreakEvery), total = state.longBreakEvery)
    }
}

/** Everything the user taps: presets, pickers and the start/pause/stop buttons. */
@Composable
private fun ColumnScope.TimerControls(
    state: TimerUiState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onStartBreak: () -> Unit,
    onSkipBreak: () -> Unit,
    onFocusMinutes: (Int) -> Unit,
    onBreakMinutes: (Int) -> Unit,
    onSelectTask: (String?) -> Unit,
    onHardMode: (Boolean) -> Unit,
    onSelectSubject: (String?) -> Unit,
    onPreset: (Int, Int) -> Unit,
    onSound: (FocusSound) -> Unit,
    onOpenPlan: () -> Unit,
) {
    when (state.mode) {
        TimerMode.IDLE -> {
            TipCard(Tip.TIMER, Modifier.padding(bottom = 12.dp))
            PresetRow(state.focusMinutes, state.breakMinutes, onPreset)
            DurationStepper(
                label = stringResource(R.string.timer_focus_duration),
                minutes = state.focusMinutes,
                onChange = onFocusMinutes,
            )
            DurationStepper(
                label = stringResource(R.string.timer_break_duration),
                minutes = state.breakMinutes,
                onChange = onBreakMinutes,
            )
            HardModeRow(enabled = state.hardMode, onChange = onHardMode)
            SoundPicker(state.focusSound, onSound)
            if (state.subjects.isNotEmpty()) {
                SubjectPicker(state.subjects.map { it.id to it.name }, state.selectedSubjectId, onSelectSubject)
            }
            if (state.tasks.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                TaskPicker(state.tasks.map { it.id to it.title }, state.selectedTaskId, onSelectTask)
            }
            Spacer(Modifier.height(20.dp))
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(stringResource(R.string.timer_start), style = MaterialTheme.typography.titleMedium)
            }
        }
        TimerMode.BREAK_READY -> {
            Text(
                if (state.longBreakDue) {
                    stringResource(R.string.timer_long_break_due, state.completedInCycle)
                } else {
                    stringResource(R.string.timer_session_done)
                },
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Button(onClick = onStartBreak, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(
                    stringResource(
                        if (state.longBreakDue) R.string.timer_start_long_break else R.string.timer_start_break,
                        state.offeredBreakMinutes,
                    ),
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onSkipBreak, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.timer_skip_break))
            }
        }
        TimerMode.RUNNING, TimerMode.PAUSED -> {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                if (state.mode == TimerMode.RUNNING) {
                    val left = state.pausesLeft
                    Button(onClick = onPause, enabled = left == null || left > 0, modifier = Modifier.weight(1f).height(56.dp)) {
                        Text(
                            if (left == null) stringResource(R.string.action_pause) else stringResource(R.string.action_pause_left, left),
                            maxLines = 1,
                        )
                    }
                } else {
                    Button(onClick = onResume, modifier = Modifier.weight(1f).height(56.dp)) {
                        Text(stringResource(R.string.action_resume))
                    }
                }
                OutlinedButton(onClick = onStop, modifier = Modifier.weight(1f).height(56.dp)) {
                    Text(
                        stringResource(
                            if (state.phase == Phase.BREAK) R.string.timer_end_break else R.string.timer_stop,
                        ),
                    )
                }
            }
            if (state.phase == Phase.FOCUS) {
                Spacer(Modifier.height(12.dp))
                SoundPicker(state.focusSound, onSound)
            }
        }
    }
    if (state.mode == TimerMode.IDLE || state.mode == TimerMode.BREAK_READY) {
        Spacer(Modifier.height(24.dp))
        if (state.todayPlan.isNotEmpty()) {
            TodayPlanCard(
                rows = state.todayPlan,
                names = state.subjects.associate { it.id to it.name },
                onSelectSubject = { onSelectSubject(it) },
                onEdit = onOpenPlan,
            )
            Spacer(Modifier.height(16.dp))
        } else if (!state.hasPlan && state.subjects.isNotEmpty()) {
            OutlinedButton(onClick = onOpenPlan, modifier = Modifier.fillMaxWidth()) {
                Text("📅  " + stringResource(R.string.plan_create))
            }
            Spacer(Modifier.height(16.dp))
        }
        WeekStrip(state.game.week)
        Spacer(Modifier.height(16.dp))
        QuestsCard(state.game.quests, state.game.todayXp)
        Spacer(Modifier.height(16.dp))
        WeeklyQuestsCard(state.game.weekQuests, state.game.weekDaysLeft)
    }
}

@Composable
private fun TimerRing(progress: Float, isBreak: Boolean, ringSize: Dp = 280.dp, content: @Composable () -> Unit) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val color = if (isBreak) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    Box(Modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val inset = strokeWidth / 2
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(strokeWidth))
            if (progress > 0f) {
                drawArc(
                    color, -90f, 360f * progress.coerceIn(0f, 1f), false, Offset(inset, inset), arcSize,
                    style = Stroke(strokeWidth, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/** Pomodoro cycle progress: one dot per focus session until the long break. */
@Composable
private fun CycleDots(done: Int, total: Int) {
    val filled = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceContainerHigh
    val description = pluralStringResource(R.plurals.cycle_until_long_break, total - done, total - done)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        repeat(total) { i ->
            Box(Modifier.size(8.dp).background(if (i < done) filled else empty, CircleShape))
        }
        Spacer(Modifier.width(4.dp))
        Text(description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ExamCountdownChip(name: String, daysLeft: Long) {
    val text = if (daysLeft == 0L) {
        stringResource(R.string.exam_today, name)
    } else {
        pluralStringResource(R.plurals.exam_countdown, daysLeft.toInt(), name, daysLeft.toInt())
    }
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun TodayProgress(todaySec: Long, goalMinutes: Int) {
    val res = LocalContext.current.resources
    val today = formatDuration(res, todaySec)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(260.dp)) {
        if (goalMinutes > 0) {
            val progress = goalProgress(todaySec, goalMinutes)
            Text(
                if (progress >= 1f) {
                    stringResource(R.string.goal_reached, today)
                } else {
                    stringResource(R.string.goal_progress, today, formatDuration(res, goalMinutes * 60L))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress.coerceAtMost(1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        } else {
            Text(
                stringResource(R.string.goal_today_only, today),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SubjectPicker(subjects: List<Pair<String, String>>, selectedId: String?, onSelect: (String?) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(stringResource(R.string.subject_label), style = MaterialTheme.typography.bodyLarge)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            items(subjects, key = { it.first }) { (id, name) ->
                FilterChip(
                    selected = id == selectedId,
                    onClick = { onSelect(if (id == selectedId) null else id) },
                    label = { Text(name) },
                )
            }
        }
    }
}

/** Background sound choice; changes apply immediately, even mid-session. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SoundPicker(selected: FocusSound, onSelect: (FocusSound) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            stringResource(R.string.focus_sound_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FocusSound.entries.forEach { sound ->
                FilterChip(
                    selected = sound == selected,
                    onClick = { onSelect(sound) },
                    label = { Text(stringResource(sound.labelRes()), maxLines = 1) },
                )
            }
        }
    }
}

private fun FocusSound.labelRes() = when (this) {
    FocusSound.NONE -> R.string.focus_sound_none
    FocusSound.WHITE -> R.string.focus_sound_white
    FocusSound.PINK -> R.string.focus_sound_pink
    FocusSound.BROWN -> R.string.focus_sound_brown
}

private val PRESETS = listOf(25 to 5, 50 to 10, 90 to 15)

/** One-tap focus/break presets; the matching one is highlighted. */
@Composable
private fun PresetRow(focus: Int, breakMinutes: Int, onPreset: (Int, Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PRESETS.forEach { (f, b) ->
            FilterChip(
                selected = f == focus && b == breakMinutes,
                onClick = { onPreset(f, b) },
                label = {
                    Text(
                        stringResource(R.string.preset_label, f, b),
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HardModeRow(enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.hard_mode), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.hard_mode_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = enabled, onCheckedChange = null)
    }
}

@Composable
private fun DurationStepper(label: String, minutes: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        FilledTonalIconButton(onClick = { onChange(-1) }) {
            Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.decrease))
        }
        Text(
            stringResource(R.string.minutes_short, minutes),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(72.dp),
        )
        FilledTonalIconButton(onClick = { onChange(+1) }) {
            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.increase))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskPicker(tasks: List<Pair<String, String>>, selectedId: String?, onSelect: (String?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val noTask = stringResource(R.string.timer_no_task)
    val selectedTitle = tasks.firstOrNull { it.first == selectedId }?.second ?: noTask
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selectedTitle,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(stringResource(R.string.timer_task_label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(noTask) }, onClick = { onSelect(null); expanded = false })
            tasks.forEach { (id, title) ->
                DropdownMenuItem(text = { Text(title, maxLines = 1) }, onClick = { onSelect(id); expanded = false })
            }
        }
    }
}
