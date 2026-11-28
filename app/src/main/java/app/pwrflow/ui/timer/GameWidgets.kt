package app.pwrflow.ui.timer

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.pwrflow.R
import app.pwrflow.domain.gamification.QuestKind
import app.pwrflow.domain.gamification.QuestProgress
import app.pwrflow.domain.gamification.WeeklyQuests
import app.pwrflow.domain.gamification.WeeklyQuestKind
import app.pwrflow.domain.gamification.WeeklyQuestProgress
import app.pwrflow.domain.gamification.Quests
import app.pwrflow.domain.gamification.XpRules
import app.pwrflow.ui.stats.currentLocale
import java.time.format.TextStyle
import kotlin.math.sin
import kotlin.random.Random

/** 🔥 streak · ❄️ freezes · ⭐ level with XP progress. */
@Composable
fun StreakLevelBar(game: GameUi) {
    val streakText = pluralStringResource(R.plurals.streak_days, game.streakDays, game.streakDays)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Pill("🔥 ${game.streakDays}", description = streakText)
        if (game.freezes > 0) {
            Pill("❄️ ${game.freezes}", description = pluralStringResource(R.plurals.freezes_held, game.freezes, game.freezes))
        }
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(50),
            modifier = Modifier.semantics(mergeDescendants = true) {},
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.level_short, game.level.level), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(8.dp))
                LinearProgressIndicator(
                    progress = { game.level.progress },
                    modifier = Modifier.width(44.dp).height(6.dp),
                    trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.18f),
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
        }
    }
}

@Composable
private fun Pill(text: String, description: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(50),
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

/** This week at a glance: studied, frozen, missed, today, coming. */
@Composable
fun WeekStrip(week: List<Pair<java.time.LocalDate, DayMark>>) {
    val locale = currentLocale()
    val primary = MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        week.forEach { (day, mark) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val base = Modifier.size(30.dp)
                val circle = when (mark) {
                    DayMark.ACTIVE -> base.background(primary, CircleShape)
                    DayMark.FROZEN -> base.background(Color(0xFFCDE7F7), CircleShape)
                    DayMark.TODAY -> base.border(2.dp, primary, CircleShape)
                    DayMark.MISSED -> base.background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                    DayMark.FUTURE -> base.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                }
                Box(circle, contentAlignment = Alignment.Center) {
                    when (mark) {
                        DayMark.ACTIVE -> Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                        DayMark.FROZEN -> Text("❄️", fontSize = 13.sp)
                        else -> Unit
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun QuestsCard(quests: List<QuestProgress>, todayXp: Long) {
    if (quests.isEmpty()) return
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.quests_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(
                    stringResource(R.string.quests_today_xp, todayXp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            quests.forEach { q -> QuestRow(q) }
        }
    }
}

@Composable
private fun QuestRow(q: QuestProgress) {
    val (emoji, text) = when (q.quest.kind) {
        QuestKind.FOCUS_MINUTES -> "⏱️" to stringResource(R.string.quest_focus_minutes, q.quest.target)
        QuestKind.SESSIONS -> "🍅" to stringResource(R.string.quest_sessions, q.quest.target)
        QuestKind.EARLY_SESSION -> "🌅" to stringResource(R.string.quest_early, Quests.EARLY_BEFORE_HOUR)
        QuestKind.TWO_SUBJECTS -> "📚" to stringResource(R.string.quest_two_subjects, q.quest.target)
        QuestKind.LONG_SESSION -> "💪" to stringResource(R.string.quest_long_session, Quests.LONG_SESSION_MINUTES)
    }
    QuestLine(emoji, text, q.progress, q.quest.target, q.done, XpRules.QUEST_XP)
}

@Composable
private fun QuestLine(emoji: String, text: String, progress: Int, target: Int, done: Boolean, xp: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 22.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress.toFloat() / target },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
        Spacer(Modifier.width(12.dp))
        if (done) {
            Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.quest_done), tint = MaterialTheme.colorScheme.primary)
        } else {
            Text("+$xp XP", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Monday-to-Sunday quests with a bigger reward. */
@Composable
fun WeeklyQuestsCard(quests: List<WeeklyQuestProgress>, daysLeft: Int) {
    if (quests.isEmpty()) return
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.weekly_quests_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(
                    pluralStringResource(R.plurals.weekly_quests_days_left, daysLeft, daysLeft),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            quests.forEach { q ->
                val (emoji, text) = when (q.quest.kind) {
                    WeeklyQuestKind.FOCUS_HOURS -> "🏔️" to stringResource(R.string.weekly_quest_hours, q.quest.target)
                    WeeklyQuestKind.ACTIVE_DAYS -> "📅" to stringResource(R.string.weekly_quest_days, q.quest.target, WeeklyQuests.ACTIVE_DAY_MINUTES)
                    WeeklyQuestKind.SESSIONS -> "🍅" to stringResource(R.string.weekly_quest_sessions, q.quest.target)
                    WeeklyQuestKind.SUBJECTS -> "📚" to stringResource(R.string.weekly_quest_subjects, q.quest.target)
                    WeeklyQuestKind.LONG_SESSIONS -> "💪" to stringResource(R.string.weekly_quest_long, q.quest.target, Quests.LONG_SESSION_MINUTES)
                }
                QuestLine(emoji, text, q.progress, q.quest.target, q.done, XpRules.WEEKLY_QUEST_XP)
            }
        }
    }
}

/** Shown once after a focus session completes: confetti, XP and the streak. */
@Composable
fun CelebrationDialog(info: CelebrationInfo, onDismiss: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(info.sessionId) { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CelebrationContent(info, onDismiss)
    }
}

@Composable
fun CelebrationContent(info: CelebrationInfo, onDismiss: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Confetti(Modifier.fillMaxSize())
            Card(
                modifier = Modifier.padding(32.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("🎉", fontSize = 56.sp)
                    Text(stringResource(R.string.celebrate_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Text(
                        pluralStringResource(R.plurals.celebrate_minutes, info.minutes, info.minutes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("+${info.xp} XP", fontSize = 36.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "🔥 " + pluralStringResource(R.plurals.streak_days, info.streakDays, info.streakDays) +
                            if (info.streakExtended) " · " + stringResource(R.string.celebrate_streak_up) else "",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    if (info.questsDoneToday > 0) {
                        Text(
                            pluralStringResource(R.plurals.celebrate_quests, info.questsDoneToday, info.questsDoneToday, Quests.PER_DAY),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.celebrate_continue)) }
                }
            }
        }
}

private data class Piece(val x: Float, val speed: Float, val size: Float, val sway: Float, val phase: Float, val color: Color, val spin: Float)

/** Lightweight falling confetti drawn on a canvas (no extra library). */
@Composable
private fun Confetti(modifier: Modifier) {
    val colors = listOf(Color(0xFFE46C38), Color(0xFFFFB597), Color(0xFFFFF1E4), Color(0xFF7DD3FC), Color(0xFFFACC15), Color(0xFF86EFAC))
    val pieces = remember {
        val r = Random(7)
        List(90) {
            Piece(
                x = r.nextFloat(), speed = 0.25f + r.nextFloat() * 0.5f, size = 6f + r.nextFloat() * 8f,
                sway = 10f + r.nextFloat() * 30f, phase = r.nextFloat(), color = colors[it % colors.size], spin = r.nextFloat() * 360f,
            )
        }
    }
    val t by rememberInfiniteTransition(label = "confetti").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "t",
    )
    Canvas(modifier) {
        pieces.forEach { p ->
            val progress = (p.phase + t * p.speed * 2) % 1f
            val y = progress * (size.height + 40f) - 20f
            val x = p.x * size.width + sin((progress * 6 + p.phase * 6).toDouble()).toFloat() * p.sway
            rotate(p.spin + progress * 720f, Offset(x, y)) {
                drawRect(p.color, topLeft = Offset(x - p.size / 2, y - p.size / 4), size = Size(p.size, p.size / 2))
            }
        }
    }
}
