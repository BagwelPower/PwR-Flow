package app.pwrflow.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pwrflow.domain.exam.ExamType
import app.pwrflow.domain.exam.SectionResult
import app.pwrflow.ui.exams.ExamEditorScreen
import app.pwrflow.ui.theme.PwrFlowTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-w400dp-h2000dp")
class ExamEditorTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var saved: Pair<ExamType, List<SectionResult>>? = null

    private fun setUp() = compose.setContent {
        PwrFlowTheme {
            ExamEditorScreen(existing = null, onBack = {}, onSave = { t, _, _, r -> saved = t to r }, onDelete = null)
        }
    }

    @Test
    fun saveIsDisabledUntilASectionIsFilledAndRejectsTooManyAnswers() {
        setUp()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        // Social sciences (20 questions) is the second section: its fields are the 3rd and 4th.
        compose.onAllNodesWithText("Correct")[1].performTextInput("15")
        compose.onAllNodesWithText("Wrong")[1].performTextInput("6")
        compose.onNodeWithText("Correct + wrong can be at most 20").assertExists()
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun savesOnlyFilledSectionsWithNets() {
        setUp()
        compose.onAllNodesWithText("Correct")[0].performTextInput("32")
        compose.onAllNodesWithText("Wrong")[0].performTextInput("8")
        // Net shown live, both for the section and as the total.
        compose.onAllNodesWithText("30").assertCountEquals(2)
        compose.onNodeWithText("Save").assertIsEnabled().performClick()
        assertEquals(ExamType.TYT to listOf(SectionResult("tyt_turkce", 32, 8)), saved)
    }
}
