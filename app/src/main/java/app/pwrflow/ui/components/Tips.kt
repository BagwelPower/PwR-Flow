package app.pwrflow.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pwrflow.R

/** One-time hints that introduce a screen's less obvious features. */
enum class Tip(@StringRes val text: Int) {
    TIMER(R.string.tip_timer),
    TASKS(R.string.tip_tasks),
    STATS(R.string.tip_stats),
    EXAMS(R.string.tip_exams),
    PLAN(R.string.tip_plan),
}

/** Which tips are still to be shown, and how to dismiss one. The default shows none (previews, tests). */
class TipsState(val unseen: Set<Tip>, val dismiss: (Tip) -> Unit)

val LocalTips = staticCompositionLocalOf { TipsState(emptySet()) {} }

/** Shows [tip] until the user taps "Got it"; renders nothing once it has been seen. */
@Composable
fun TipCard(tip: Tip, modifier: Modifier = Modifier) {
    val tips = LocalTips.current
    if (tip !in tips.unseen) return
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Text("💡", fontSize = 18.sp)
                Text(
                    stringResource(tip.text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
            }
            TextButton(onClick = { tips.dismiss(tip) }, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.tip_got_it))
            }
        }
    }
}
