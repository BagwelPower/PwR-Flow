package app.pwrflow.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pwrflow.ui.theme.PwrFlowTheme
import app.pwrflow.ui.timer.HardModeStopDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en")
class HardModeStopDialogTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var solved = 0
    private var dismissed = 0

    private fun problem(): Pair<Int, Int> {
        val text = compose.onNode(hasText("× ", substring = true)).fetchSemanticsNode()
            .config[SemanticsProperties.Text].joinToString("") { it.text }
        val (a, b) = Regex("""(\d+) × (\d+)""").find(text)!!.destructured
        return a.toInt() to b.toInt()
    }

    private fun setUp() = compose.setContent {
        PwrFlowTheme { HardModeStopDialog(onSolved = { solved++ }, onDismiss = { dismissed++ }) }
    }

    @Test
    fun wrongAnswerShowsNewProblemAndDoesNotStop() {
        setUp()
        val first = problem()
        compose.onNodeWithText("Answer").performTextInput((first.first * first.second + 1).toString())
        compose.onNodeWithText("End").performClick()
        compose.onNodeWithText("Wrong answer. Here is a new one.").assertExists()
        assertNotEquals(first, problem())
        assertEquals(0, solved)
    }

    @Test
    fun correctAnswerStopsTheSession() {
        setUp()
        val (a, b) = problem()
        compose.onNodeWithText("Answer").performTextReplacement((a * b).toString())
        compose.onNodeWithText("End").performClick()
        assertEquals(1, solved)
    }

    @Test
    fun keepGoingDismissesWithoutStopping() {
        setUp()
        compose.onNodeWithText("Keep going").performClick()
        assertEquals(1, dismissed)
        assertEquals(0, solved)
    }

    @Test
    fun nonDigitsAreIgnored() {
        setUp()
        compose.onNodeWithText("Answer").performTextInput("12a-3")
        compose.onNodeWithText("123").assertExists()
    }
}
