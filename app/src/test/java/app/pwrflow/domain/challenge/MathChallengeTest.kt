package app.pwrflow.domain.challenge

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathChallengeTest {
    @Test
    fun checksAnswer() {
        val c = MathChallenge(37, 24)
        assertEquals(888, c.answer)
        assertTrue(c.isCorrect("888"))
        assertTrue(c.isCorrect(" 888 "))
        assertFalse(c.isCorrect("887"))
        assertFalse(c.isCorrect(""))
        assertFalse(c.isCorrect("abc"))
    }

    @Test
    fun operandsAreTwoDigitsAndInRange() {
        val random = Random(42)
        repeat(1_000) {
            val c = MathChallenge.random(random)
            assertTrue(c.a in MathChallenge.FIRST_RANGE)
            assertTrue(c.b in MathChallenge.SECOND_RANGE)
        }
    }

    @Test
    fun nextProblemIsAlwaysDifferent() {
        val random = Random(7)
        var c = MathChallenge.random(random)
        repeat(500) {
            val n = MathChallenge.next(c, random)
            assertNotEquals(c, n)
            c = n
        }
    }
}
