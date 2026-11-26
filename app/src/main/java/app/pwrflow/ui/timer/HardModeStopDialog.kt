package app.pwrflow.ui.timer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pwrflow.R
import app.pwrflow.domain.challenge.MathChallenge

/**
 * Hard mode: the session only stops after the user solves a multiplication. A wrong answer swaps
 * in a new problem so guesses cannot simply be retried.
 */
@Composable
fun HardModeStopDialog(onSolved: () -> Unit, onDismiss: () -> Unit) {
    val initial = remember { MathChallenge.random() }
    var a by rememberSaveable { mutableIntStateOf(initial.a) }
    var b by rememberSaveable { mutableIntStateOf(initial.b) }
    var input by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val challenge = MathChallenge(a, b)

    fun submit() {
        if (input.isBlank()) return
        if (challenge.isCorrect(input)) {
            onSolved()
        } else {
            val next = MathChallenge.next(challenge)
            a = next.a
            b = next.b
            input = ""
            wrong = true
        }
    }

    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.hard_stop_title)) },
        text = {
            Column {
                Text(stringResource(R.string.hard_stop_text))
                Spacer(Modifier.height(16.dp))
                Text(
                    "$a × $b = ?",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { value -> input = value.filter(Char::isDigit).take(5) },
                    label = { Text(stringResource(R.string.hard_stop_answer)) },
                    singleLine = true,
                    isError = wrong,
                    supportingText = if (wrong) {
                        { Text(stringResource(R.string.hard_stop_wrong)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.focusRequester(focus),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = ::submit, enabled = input.isNotBlank()) {
                Text(stringResource(R.string.stop_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.hard_stop_keep_going)) }
        },
    )
}
