package app.pwrflow.ui.badges

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pwrflow.R
import app.pwrflow.domain.badges.Badge
import app.pwrflow.domain.badges.BadgeCalculator
import app.pwrflow.domain.badges.BadgeState
import app.pwrflow.domain.gamification.Gamification
import app.pwrflow.domain.gamification.LevelInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate
import app.pwrflow.domain.stats.SessionRecord
import app.pwrflow.ui.appContainer
import app.pwrflow.ui.components.SubScreenScaffold
import kotlinx.coroutines.flow.combine
import java.time.ZoneId

@Composable
fun BadgesRoute(onBack: () -> Unit) {
    val container = appContainer()
    val data by remember {
        combine(
            container.sessionRepository.observeSessions(),
            container.examRepository.observeExams(),
            container.settingsStore.settings,
        ) { sessions, exams, settings ->
            val zone = ZoneId.systemDefault()
            val records = sessions.map { SessionRecord(it.startTime, it.endTime, it.actualDurationSec, it.completed, it.subjectId, it.manual) }
            BadgeCalculator.evaluate(records, exams.size, zone) to
                Gamification.summarize(records, settings.dailyGoalMinutes * 60L, LocalDate.now(zone), zone).level
        }.flowOn(Dispatchers.Default)
    }.collectAsState(initial = null)
    SubScreenScaffold(stringResource(R.string.badges_title), onBack) { padding ->
        BadgesGrid(data?.first.orEmpty(), Modifier.padding(padding), level = data?.second)
    }
}

@Composable
fun BadgesGrid(states: List<BadgeState>, modifier: Modifier = Modifier, level: LevelInfo? = null) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (level != null) {
            item(span = { GridItemSpan(maxLineSpan) }) { LevelCard(level) }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                stringResource(R.string.badges_count, states.count { it.unlocked }, states.size),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        items(states, key = { it.badge.name }) { BadgeCard(it) }
    }
}

@Composable
private fun LevelCard(level: LevelInfo) {
    val number = remember { java.text.NumberFormat.getIntegerInstance() }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("⭐", fontSize = 32.sp)
            Text(stringResource(R.string.level_title, level.level), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.level_total_xp, number.format(level.totalXp)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            LinearProgressIndicator(
                progress = { level.progress },
                modifier = Modifier.fillMaxWidth().height(10.dp),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f),
            )
            Text(
                stringResource(R.string.level_to_next, number.format(level.xpToNext), level.level + 1),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun BadgeCard(state: BadgeState) {
    val info = badgeInfo(state.badge)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (state.unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(info.emoji, fontSize = 36.sp, modifier = Modifier.alpha(if (state.unlocked) 1f else 0.35f))
            Text(stringResource(info.title), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            Text(
                stringResource(info.description, state.badge.target),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                minLines = 2,
            )
            if (!state.unlocked) {
                LinearProgressIndicator(
                    progress = { state.progress.toFloat() / state.badge.target },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
                Text(
                    stringResource(R.string.badges_progress, state.progress, state.badge.target),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(stringResource(R.string.badges_unlocked), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

private data class BadgeInfo(val emoji: String, @StringRes val title: Int, @StringRes val description: Int)

private fun badgeInfo(badge: Badge): BadgeInfo = when (badge) {
    Badge.FIRST_SESSION -> BadgeInfo("🌱", R.string.badge_first_session, R.string.badge_first_session_desc)
    Badge.SESSIONS_100 -> BadgeInfo("💯", R.string.badge_sessions_100, R.string.badge_sessions_desc)
    Badge.HOURS_10 -> BadgeInfo("⏱️", R.string.badge_hours_10, R.string.badge_hours_desc)
    Badge.HOURS_50 -> BadgeInfo("📚", R.string.badge_hours_50, R.string.badge_hours_desc)
    Badge.HOURS_100 -> BadgeInfo("🏅", R.string.badge_hours_100, R.string.badge_hours_desc)
    Badge.HOURS_500 -> BadgeInfo("🏆", R.string.badge_hours_500, R.string.badge_hours_desc)
    Badge.STREAK_3 -> BadgeInfo("🔥", R.string.badge_streak_3, R.string.badge_streak_desc)
    Badge.STREAK_7 -> BadgeInfo("⚡", R.string.badge_streak_7, R.string.badge_streak_desc)
    Badge.STREAK_30 -> BadgeInfo("🌟", R.string.badge_streak_30, R.string.badge_streak_desc)
    Badge.DAY_4H -> BadgeInfo("💪", R.string.badge_day_4h, R.string.badge_day_desc)
    Badge.DAY_8H -> BadgeInfo("🦾", R.string.badge_day_8h, R.string.badge_day_desc)
    Badge.EARLY_BIRD -> BadgeInfo("🌅", R.string.badge_early_bird, R.string.badge_early_bird_desc)
    Badge.NIGHT_OWL -> BadgeInfo("🦉", R.string.badge_night_owl, R.string.badge_night_owl_desc)
    Badge.FIRST_EXAM -> BadgeInfo("📝", R.string.badge_first_exam, R.string.badge_first_exam_desc)
    Badge.EXAMS_10 -> BadgeInfo("🎯", R.string.badge_exams_10, R.string.badge_exams_desc)
}
