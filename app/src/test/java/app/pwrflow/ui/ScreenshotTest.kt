package app.pwrflow.ui

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pwrflow.data.db.TaskEntity
import app.pwrflow.domain.stats.Period
import app.pwrflow.domain.stats.SessionRecord
import app.pwrflow.domain.stats.StatsCalculator
import app.pwrflow.domain.timer.Phase
import app.pwrflow.ui.stats.StatsScreen
import app.pwrflow.ui.stats.StatsUiState
import app.pwrflow.ui.tasks.TasksScreen
import app.pwrflow.ui.tasks.TasksUiState
import app.pwrflow.ui.theme.PwrFlowTheme
import app.pwrflow.ui.timer.TimerMode
import app.pwrflow.ui.timer.TimerScreen
import app.pwrflow.ui.timer.TimerUiState
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import app.pwrflow.ui.share.CARD_DENSITY as ShareCardDensity
import app.pwrflow.ui.share.CARD_HEIGHT
import app.pwrflow.ui.share.CARD_WIDTH
import app.pwrflow.ui.share.ShareCard
import app.pwrflow.ui.theme.ChartPalettes
import org.junit.Rule
import org.junit.Test
import app.pwrflow.domain.sound.FocusSound
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

/**
 * Renders screens with made-up demo data into app/build/screenshots for visual review.
 * Not a pixel-diff test; it only fails if a screen crashes while rendering.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w400dp-h1300dp-xhdpi")
class ScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File("build/screenshots").apply { mkdirs() }

    private fun snap(name: String, dark: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) {
        if (dark) RuntimeEnvironment.setQualifiers("+night")
        if (fontScale != 1f) RuntimeEnvironment.setFontScale(fontScale)
        compose.setContent {
            PwrFlowTheme {
                Surface(color = MaterialTheme.colorScheme.background) { content() }
            }
        }
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun timerIdle() = snap("timer_idle") {
        TimerScreen(
            TimerUiState(remainingMs = 25 * 60_000L, totalMs = 25 * 60_000L,
                tasks = listOf(TaskEntity("1", "Demo görev", false, 0, 0))),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test
    @Config(qualifiers = "tr-w400dp-h1300dp-xhdpi")
    fun timerIdleSubjectsTurkish() = snap("timer_idle_subjects_tr") {
        TimerScreen(
            TimerUiState(
                remainingMs = 25 * 60_000L, totalMs = 25 * 60_000L,
                subjects = app.pwrflow.data.db.DefaultSubjects.create(0),
                selectedSubjectId = app.pwrflow.data.db.DefaultSubjects.idFor("matematik"),
                todaySec = 2 * 3600 + 10 * 60, dailyGoalMinutes = 240, examDaysLeft = 203, completedInCycle = 2,
            ),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test
    @Config(qualifiers = "tr-w400dp-h900dp-xhdpi")
    fun historyTurkish() = snap("history_tr") {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        fun at(daysAgo: Long, h: Int, m: Int) = today.minusDays(daysAgo).atTime(h, m).atZone(zone).toInstant().toEpochMilli()
        val subjects = app.pwrflow.data.db.DefaultSubjects.create(0)
        fun s(id: String, start: Long, min: Long, subject: String?, completed: Boolean = true, manual: Boolean = false) =
            app.pwrflow.data.db.FocusSessionEntity(id, start, start + min * 60_000, min * 60, min * 60, 0, completed, null, 0, 0,
                subjectId = subject?.let { app.pwrflow.data.db.DefaultSubjects.idFor(it) }, manual = manual)
        app.pwrflow.ui.history.HistoryList(
            sessions = listOf(
                s("a", at(0, 9, 0), 50, "matematik"),
                s("b", at(0, 10, 5), 25, "fizik"),
                s("c", at(0, 14, 0), 90, "turkce", manual = true),
                s("d", at(1, 20, 0), 12, null, completed = false),
                s("e", at(1, 21, 0), 25, "kimya"),
            ),
            subjects = subjects,
            onDelete = {},
        )
    }

    private fun demoExams(): List<app.pwrflow.data.repo.ExamResult> {
        val today = LocalDate.now()
        val nets = listOf(Triple(28, 9, 31), Triple(30, 8, 30), Triple(31, 7, 33), Triple(29, 6, 35), Triple(33, 5, 36), Triple(34, 4, 37))
        return nets.mapIndexed { i, (tr, wrong, mat) ->
            app.pwrflow.data.repo.ExamResult(
                id = "e$i", type = app.pwrflow.domain.exam.ExamType.TYT, name = "TYT Deneme ${i + 1}",
                date = today.minusWeeks((nets.size - i).toLong()),
                sections = listOf(
                    app.pwrflow.domain.exam.SectionResult("tyt_turkce", tr, wrong),
                    app.pwrflow.domain.exam.SectionResult("tyt_sosyal", 12, 4),
                    app.pwrflow.domain.exam.SectionResult("tyt_matematik", mat, 3),
                    app.pwrflow.domain.exam.SectionResult("tyt_fen", 10, 5),
                ),
                createdAt = i.toLong(),
            )
        }.reversed()
    }

    @Test
    @Config(qualifiers = "tr-w400dp-h1300dp-xhdpi")
    fun examsTurkish() = snap("exams_tr") { app.pwrflow.ui.exams.ExamsScreen(demoExams(), onEdit = {}) }

    @Test
    @Config(qualifiers = "tr-w400dp-h1300dp-xhdpi")
    fun examEditorTurkish() = snap("exam_editor_tr") {
        app.pwrflow.ui.exams.ExamEditorScreen(existing = demoExams().first(), onBack = {}, onSave = { _, _, _, _ -> }, onDelete = {})
    }

    @Test
    @Config(qualifiers = "tr-w360dp-h740dp-xhdpi")
    fun appRootNarrowTurkish() = snap("root_narrow_tr") { app.pwrflow.ui.navigation.PwrFlowRoot() }

    @Test
    @Config(qualifiers = "tr-w400dp-h1600dp-xhdpi")
    fun badgesTurkish() = snap("badges_tr") {
        val zone = ZoneId.systemDefault()
        val states = app.pwrflow.domain.badges.BadgeCalculator.evaluate(demoSessions(LocalDate.now(zone), zone), 3, zone)
        app.pwrflow.ui.badges.BadgesGrid(states, level = app.pwrflow.domain.gamification.Levels.of(12_340))
    }

    @Test
    @Config(qualifiers = "tr-w400dp-h900dp-xhdpi")
    fun onboardingTurkish() = snap("onboarding_tr") { app.pwrflow.ui.profile.OnboardingScreen(onDone = {}) }

    @Test
    @Config(qualifiers = "tr-w400dp-h1300dp-xhdpi")
    fun examEditorLgsTurkish() = snap("exam_editor_lgs_tr") {
        app.pwrflow.ui.exams.ExamEditorScreen(
            existing = app.pwrflow.data.repo.ExamResult(
                "l1", app.pwrflow.domain.exam.ExamType.LGS, "LGS Deneme 2", LocalDate.now(),
                listOf(
                    app.pwrflow.domain.exam.SectionResult("lgs_turkce", 17, 3),
                    app.pwrflow.domain.exam.SectionResult("lgs_matematik", 15, 3),
                    app.pwrflow.domain.exam.SectionResult("lgs_fen", 16, 2),
                ),
                0,
            ),
            types = app.pwrflow.domain.profile.StudyLevel.GRADE_8.orderedExamTypes,
            onBack = {}, onSave = { _, _, _, _ -> }, onDelete = {},
        )
    }

    // Large font (accessibility) checks on a narrow phone.
    @Test
    @Config(qualifiers = "tr-w360dp-h1400dp-xhdpi")
    fun largeFontTimer() = snap("large_timer_tr", fontScale = 1.5f) {
        TimerScreen(
            TimerUiState(
                remainingMs = 25 * 60_000L, totalMs = 25 * 60_000L,
                subjects = app.pwrflow.data.db.DefaultSubjects.create(0),
                todaySec = 2 * 3600 + 10 * 60, dailyGoalMinutes = 240, examDaysLeft = 203, completedInCycle = 2,
                tasks = listOf(TaskEntity("1", "Demo görev", false, 0, 0)),
            ),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test
    @Config(qualifiers = "tr-w360dp-h2000dp-xhdpi")
    fun largeFontStats() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val summary = StatsCalculator.compute(demoSessions(today, zone), Period.WEEK, today, today, zone, DayOfWeek.MONDAY, 4 * 3600)
        snap("large_stats_tr", fontScale = 1.5f) {
            StatsScreen(
                StatsUiState(summary = summary, period = Period.WEEK, themeKey = "flow", hasAnyData = true,
                    subjectNames = DEMO_SUBJECTS.toMap(), dailyGoalMinutes = 240),
                {}, {}, {}, {}, {},
            )
        }
    }

    @Test
    @Config(qualifiers = "tr-w360dp-h1600dp-xhdpi")
    fun largeFontExams() = snap("large_exams_tr", fontScale = 1.5f) { app.pwrflow.ui.exams.ExamsScreen(demoExams(), onEdit = {}) }

    @Test
    @Config(qualifiers = "tr-w360dp-h1600dp-xhdpi")
    fun largeFontOnboarding() = snap("large_onboarding_tr", fontScale = 1.5f) { app.pwrflow.ui.profile.OnboardingScreen(onDone = {}) }

    @Test
    @Config(qualifiers = "tr-w360dp-h1600dp-xhdpi")
    fun largeFontSettings() = snap("large_settings_tr", fontScale = 1.5f) { app.pwrflow.ui.settings.SettingsRoute() }

    private fun demoGame(): app.pwrflow.ui.timer.GameUi {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val sessions = demoSessions(today, zone).mapIndexed { i, r ->
            app.pwrflow.data.db.FocusSessionEntity("d$i", r.startTime, r.endTime, r.actualSec, r.actualSec, 0, r.completed, null, 0, 0, subjectId = r.subjectId)
        }
        val freeze = app.pwrflow.domain.gamification.StreakState(1, setOf(today.minusDays(3)), today.minusDays(1))
        return app.pwrflow.ui.timer.GameUiBuilder.build(sessions, 4 * 3600, freeze, today, zone, DayOfWeek.MONDAY)
    }

    @Test
    @Config(qualifiers = "tr-w400dp-h2000dp-xhdpi")
    fun timerGameTurkish() = snap("timer_game_tr") {
        TimerScreen(
            TimerUiState(
                remainingMs = 25 * 60_000L, totalMs = 25 * 60_000L,
                subjects = app.pwrflow.data.db.DefaultSubjects.create(0),
                todaySec = 2 * 3600 + 10 * 60, dailyGoalMinutes = 240, examDaysLeft = 203, completedInCycle = 2,
                game = demoGame(),
            ),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test
    @Config(qualifiers = "tr-w400dp-h900dp-xhdpi")
    fun celebrationTurkish() = snap("celebration_tr") {
        app.pwrflow.ui.timer.CelebrationContent(
            app.pwrflow.ui.timer.CelebrationInfo("x", 0, 25, 30, streakDays = 6, streakExtended = true, questsDoneToday = 2),
            onDismiss = {},
        )
    }

    private fun recap(page: Int, name: String) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val summary = StatsCalculator.compute(demoSessions(today, zone), Period.WEEK, today, today, zone, DayOfWeek.MONDAY)
        val names = DEMO_SUBJECTS.toMap()
        val rows = summary.subjectTotals.map { (id, sec) -> app.pwrflow.ui.components.BreakdownRow(names[id] ?: "-", sec) }
        snap(name) {
            app.pwrflow.ui.recap.RecapContent(
                summary, rows, ChartPalettes.byKey("flow"), app.pwrflow.domain.gamification.Levels.of(12_340),
                onShare = {}, onClose = {}, autoAdvance = false, initialPage = page,
            )
        }
    }

    @Test @Config(qualifiers = "tr-w400dp-h860dp-xhdpi") fun recapTotal() = recap(1, "recap_1_total_tr")
    @Test @Config(qualifiers = "tr-w400dp-h860dp-xhdpi") fun recapSubjects() = recap(2, "recap_2_subjects_tr")
    @Test @Config(qualifiers = "tr-w400dp-h860dp-xhdpi") fun recapClock() = recap(3, "recap_3_clock_tr")
    @Test @Config(qualifiers = "tr-w400dp-h860dp-xhdpi") fun recapBest() = recap(4, "recap_4_best_tr")
    @Test @Config(qualifiers = "tr-w400dp-h860dp-xhdpi") fun recapStreak() = recap(5, "recap_5_streak_tr")

    @Test
    @Config(qualifiers = "tr-w360dp-h2400dp-xhdpi")
    fun largeFontGame() = snap("large_game_tr", fontScale = 1.5f) {
        TimerScreen(
            TimerUiState(remainingMs = 25 * 60_000L, totalMs = 25 * 60_000L, todaySec = 7800, dailyGoalMinutes = 240,
                examDaysLeft = 203, game = demoGame().copy(freezes = 2)),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test
    @Config(qualifiers = "tr-w400dp-h2000dp-xhdpi")
    fun darkGame() = snap("dark_game_tr", dark = true) {
        TimerScreen(
            TimerUiState(remainingMs = 25 * 60_000L, totalMs = 25 * 60_000L, todaySec = 7800, dailyGoalMinutes = 240, game = demoGame()),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test
    @Config(qualifiers = "tr-w360dp-h800dp-xhdpi")
    fun largeFontRecap() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val summary = StatsCalculator.compute(demoSessions(today, zone), Period.MONTH, today, today, zone, DayOfWeek.MONDAY)
        val names = DEMO_SUBJECTS.toMap()
        val rows = summary.subjectTotals.map { (id, sec) -> app.pwrflow.ui.components.BreakdownRow(names[id] ?: "-", sec) }
        snap("large_recap_tr", fontScale = 1.5f) {
            app.pwrflow.ui.recap.RecapContent(summary, rows, ChartPalettes.byKey("flow"), null, {}, {}, autoAdvance = false, initialPage = 2)
        }
    }

    @Test
    @Config(qualifiers = "en-w400dp-h2000dp-xhdpi")
    fun timerGameEnglish() = snap("timer_game_en") {
        TimerScreen(
            TimerUiState(remainingMs = 25 * 60_000L, totalMs = 25 * 60_000L, todaySec = 7800, dailyGoalMinutes = 240,
                examDaysLeft = 203, examName = "YKS", completedInCycle = 2, game = demoGame()),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test @Config(qualifiers = "en-w400dp-h860dp-xhdpi") fun recapSubjectsEnglish() = recap(2, "recap_2_subjects_en")

    @Test
    @Config(qualifiers = "en-w400dp-h900dp-xhdpi")
    fun celebrationEnglish() = snap("celebration_en") {
        app.pwrflow.ui.timer.CelebrationContent(
            app.pwrflow.ui.timer.CelebrationInfo("x", 0, 25, 30, streakDays = 6, streakExtended = true, questsDoneToday = 2),
            onDismiss = {},
        )
    }

    @Test
    @Config(qualifiers = "tr-w400dp-h1300dp-xhdpi")
    fun deviceCheckTurkish() = snap("device_check_tr") {
        app.pwrflow.ui.devicecheck.DeviceCheckContent(
            checks = listOf(
                app.pwrflow.ui.devicecheck.Check(app.pwrflow.R.string.settings_notifications, app.pwrflow.R.string.settings_notifications_desc, true, true, null),
                app.pwrflow.ui.devicecheck.Check(app.pwrflow.R.string.settings_dnd, app.pwrflow.R.string.settings_dnd_desc, true, true) {},
                app.pwrflow.ui.devicecheck.Check(app.pwrflow.R.string.settings_battery, app.pwrflow.R.string.settings_battery_desc, false, true) {},
                app.pwrflow.ui.devicecheck.Check(app.pwrflow.R.string.settings_exact_alarm, app.pwrflow.R.string.settings_exact_alarm_desc, false, false) {},
            ),
            manufacturerScreen = true, sessionRunning = false, onOem = {}, onTest = {},
        )
    }

    @Test
    @Config(qualifiers = "tr-w400dp-h900dp-xhdpi")
    fun tasksWithDetailsTurkish() = snap("tasks_details_tr") {
        val today = LocalDate.now().toEpochDay()
        val mat = app.pwrflow.data.db.DefaultSubjects.idFor("matematik")
        val fiz = app.pwrflow.data.db.DefaultSubjects.idFor("fizik")
        TasksScreen(
            TasksUiState(
                loading = false,
                tasks = listOf(
                    TaskEntity("1", "Demo görev: türev testi", false, 3, 3, subjectId = mat, dueDateEpochDay = today - 2),
                    TaskEntity("2", "Demo görev: paragraf", false, 2, 2, dueDateEpochDay = today),
                    TaskEntity("3", "Demo görev: elektrik", false, 1, 1, subjectId = fiz, dueDateEpochDay = today + 3),
                    TaskEntity("4", "Demo görev: tekrar", false, 0, 0),
                    TaskEntity("6", "Demo görev: 40 paragraf", false, 0, 0, repeat = "DAILY"),
                    TaskEntity("5", "Demo görev: bitti", true, 0, 0, subjectId = mat),
                    TaskEntity("7", "Demo görev: haftalık deneme", true, 0, 0, repeat = "WEEKLY"),
                ),
                subjectNames = app.pwrflow.data.db.DefaultSubjects.create(0).associate { it.id to it.name },
            ),
            onAdd = {}, onToggle = {}, onDelete = {},
        )
    }

    @Test
    @Config(qualifiers = "tr-w400dp-h900dp-xhdpi")
    fun hardModeRunningTurkish() = snap("hard_running_tr") {
        TimerScreen(
            TimerUiState(mode = TimerMode.RUNNING, phase = Phase.FOCUS, remainingMs = 900_000, totalMs = 1_500_000, hardMode = true, pausesLeft = 1),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test
    @Config(qualifiers = "tr-w400dp-h900dp-xhdpi")
    fun permissionsSetupTurkish() = snap("setup_permissions_tr") {
        app.pwrflow.ui.profile.PermissionsSetupScreen(
            listOf(
                app.pwrflow.ui.devicecheck.Check(app.pwrflow.R.string.settings_notifications, app.pwrflow.R.string.settings_notifications_desc, true, true, null),
                app.pwrflow.ui.devicecheck.Check(app.pwrflow.R.string.settings_dnd, app.pwrflow.R.string.settings_dnd_desc, false, true) {},
                app.pwrflow.ui.devicecheck.Check(app.pwrflow.R.string.settings_battery, app.pwrflow.R.string.settings_battery_desc, false, true) {},
            ),
            onDone = {},
        )
    }

    @Test
    fun timerIdleHardMode() = snap("timer_idle_hard_mode") {
        TimerScreen(
            TimerUiState(remainingMs = 50 * 60_000L, totalMs = 50 * 60_000L, focusMinutes = 50, hardMode = true),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test
    fun timerRunningDark() = snap("timer_running_dark", dark = true) {
        TimerScreen(
            TimerUiState(mode = TimerMode.RUNNING, phase = Phase.FOCUS, remainingMs = 872_000, totalMs = 1_500_000,
                dndActive = true, activeTaskTitle = "Demo görev", activeSubjectName = "Matematik",
                todaySec = 4 * 3600 + 20 * 60, dailyGoalMinutes = 240),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test
    @Config(qualifiers = "tr-w900dp-h560dp-land-xhdpi")
    fun timerTabletLandscape() = snap("timer_tablet_landscape") {
        TimerScreen(
            TimerUiState(remainingMs = 25 * 60_000L, totalMs = 25 * 60_000L, focusSound = FocusSound.BROWN,
                tasks = listOf(TaskEntity("1", "Demo görev", false, 0, 0)), game = demoGame()),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test
    @Config(qualifiers = "tr-w800dp-h380dp-land-xhdpi")
    fun timerPhoneLandscapeRunning() = snap("timer_phone_landscape_running") {
        TimerScreen(
            TimerUiState(mode = TimerMode.RUNNING, phase = Phase.FOCUS, remainingMs = 872_000, totalMs = 1_500_000,
                dndActive = true, activeSubjectName = "Matematik", focusSound = FocusSound.PINK, pausesLeft = 1),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test
    fun breakReady() = snap("timer_break_ready") {
        TimerScreen(
            TimerUiState(mode = TimerMode.BREAK_READY, remainingMs = 900_000, totalMs = 900_000, completedInCycle = 4),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test
    fun tasks() = snap("tasks") {
        TasksScreen(
            TasksUiState(
                loading = false,
                tasks = listOf(
                    TaskEntity("1", "Demo görev A", false, 2, 2),
                    TaskEntity("2", "Demo görev B", false, 1, 1),
                    TaskEntity("3", "Demo görev C", true, 0, 0),
                ),
            ),
            onAdd = {}, onToggle = {}, onDelete = {},
        )
    }

    @Test
    fun settings() = snap("settings") { app.pwrflow.ui.settings.SettingsRoute() }

    @Test
    fun statsWeek() = stats(Period.WEEK, "flow", dark = false)

    @Test
    fun statsYearDark() = stats(Period.YEAR, "flow", dark = true)

    @Test
    fun statsDay() = stats(Period.DAY, "forest", dark = false)

    @Test
    fun statsMonth() = stats(Period.MONTH, "lavender", dark = false)

    @Test
    @Config(qualifiers = "w360dp-h640dp-xxhdpi")
    fun shareCardWeek() = card(Period.WEEK, "flow", "share_card_week")

    @Test
    @Config(qualifiers = "tr-w360dp-h640dp-xxhdpi")
    fun shareCardYearTurkish() = card(Period.YEAR, "lavender", "share_card_year_tr")

    @Test
    @Config(qualifiers = "tr-w360dp-h640dp-xxhdpi")
    fun shareCardWeekSubjectsTurkish() = card(Period.WEEK, "flow", "share_card_week_subjects_tr", withSubjects = true)

    @Test
    @Config(qualifiers = "tr-w360dp-h640dp-xxhdpi")
    fun shareCardDayTurkish() = card(Period.DAY, "sunset", "share_card_day_tr")

    private fun card(period: Period, theme: String, name: String, withSubjects: Boolean = false) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val summary = StatsCalculator.compute(demoSessions(today, zone), period, today, today, zone, DayOfWeek.MONDAY)
        snap(name) {
            CompositionLocalProvider(LocalDensity provides Density(ShareCardDensity, 1f)) {
                val names = DEMO_SUBJECTS.toMap()
                val rows = if (withSubjects) summary.subjectTotals.map { (id, sec) -> app.pwrflow.ui.components.BreakdownRow(names[id] ?: "-", sec) } else emptyList()
                ShareCard(summary, ChartPalettes.byKey(theme), Modifier.requiredSize(CARD_WIDTH, CARD_HEIGHT), rows)
            }
        }
    }

    private fun stats(period: Period, theme: String, dark: Boolean) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val summary = StatsCalculator.compute(demoSessions(today, zone), period, today, today, zone, DayOfWeek.MONDAY)
        snap("stats_${period.name.lowercase()}${if (dark) "_dark" else ""}", dark) {
            StatsScreen(
                StatsUiState(summary = summary, period = period, themeKey = theme, hasAnyData = true, subjectNames = DEMO_SUBJECTS.toMap()),
                {}, {}, {}, {}, {},
            )
        }
    }

    companion object {
        val DEMO_SUBJECTS = listOf("mat" to "Matematik", "tr" to "Türkçe", "fiz" to "Fizik", "kim" to "Kimya", "bio" to "Biyoloji", "geo" to "Geometri", "tar" to "Tarih")

        /** Deterministic fake study history for the last ~300 days. */
        fun demoSessions(today: LocalDate, zone: ZoneId): List<SessionRecord> {
            val result = mutableListOf<SessionRecord>()
            for (d in 0 until 300) {
                val day = today.minusDays(d.toLong())
                val seed = (day.toEpochDay() * 7919 % 13).toInt()
                if (seed < 3) continue // rest day
                val count = 1 + seed % 6
                for (i in 0 until count) {
                    val hour = 9 + (i * 2 + seed) % 12
                    val start = day.atTime(hour, (seed * 7) % 50).atZone(zone).toInstant().toEpochMilli()
                    val minutes = if ((seed + i) % 4 == 0) 50L else 25L
                    val subject = DEMO_SUBJECTS[(seed + i * 3) % DEMO_SUBJECTS.size].first
                    result += SessionRecord(start, start + minutes * 60_000, minutes * 60, (seed + i) % 5 != 0, subject)
                }
            }
            return result
        }
    }

    private fun demoPlanSubjects() = app.pwrflow.data.db.DefaultSubjects.create(0).take(5)

    @Test
    @Config(qualifiers = "tr-w400dp-h1300dp-xhdpi")
    fun planTurkish() = snap("plan_tr") {
        val subjects = demoPlanSubjects()
        val ids = subjects.map { it.id }
        val plan = listOf(
            app.pwrflow.data.db.StudyPlanEntity(app.pwrflow.data.db.StudyPlanEntity.idFor(ids[0], 1), ids[0], 1, 60, 0),
            app.pwrflow.data.db.StudyPlanEntity(app.pwrflow.data.db.StudyPlanEntity.idFor(ids[1], 1), ids[1], 1, 90, 0),
            app.pwrflow.data.db.StudyPlanEntity(app.pwrflow.data.db.StudyPlanEntity.idFor(ids[3], 1), ids[3], 1, 45, 0),
        )
        app.pwrflow.ui.plan.PlanScreen(
            app.pwrflow.ui.plan.PlanUiState(
                loading = false, subjects = subjects, plan = plan,
                week = listOf(
                    app.pwrflow.domain.goal.PlanRow(ids[0], 300, 240),
                    app.pwrflow.domain.goal.PlanRow(ids[1], 450, 455),
                    app.pwrflow.domain.goal.PlanRow(ids[3], 225, 60),
                ),
                today = LocalDate.of(2026, 11, 23),
            ),
            onBack = {}, onSet = { _, _, _ -> }, onCopy = { _, _ -> },
        )
    }

    @Test
    @Config(qualifiers = "tr-w400dp-h2000dp-xhdpi")
    fun timerWithPlanTurkish() = snap("timer_plan_tr") {
        val subjects = demoPlanSubjects()
        TimerScreen(
            TimerUiState(
                remainingMs = 25 * 60_000L, totalMs = 25 * 60_000L, subjects = subjects, game = demoGame(), hasPlan = true,
                todayPlan = listOf(
                    app.pwrflow.domain.goal.PlanRow(subjects[0].id, 60, 60),
                    app.pwrflow.domain.goal.PlanRow(subjects[1].id, 90, 35),
                ),
            ),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test
    @Config(qualifiers = "tr-w400dp-h900dp-xhdpi")
    fun tasksWithTipTurkish() {
        var dismissed: app.pwrflow.ui.components.Tip? = null
        snap("tip_tasks_tr") {
            androidx.compose.runtime.CompositionLocalProvider(
                app.pwrflow.ui.components.LocalTips provides app.pwrflow.ui.components.TipsState(
                    setOf(app.pwrflow.ui.components.Tip.TASKS),
                ) { dismissed = it },
            ) {
                TasksScreen(
                    TasksUiState(loading = false, tasks = listOf(TaskEntity("1", "Demo görev", false, 0, 0))),
                    onAdd = {}, onToggle = {}, onDelete = {},
                )
            }
        }
        compose.onNodeWithText("Anladım").performClick()
        org.junit.Assert.assertEquals(app.pwrflow.ui.components.Tip.TASKS, dismissed)
    }
}
