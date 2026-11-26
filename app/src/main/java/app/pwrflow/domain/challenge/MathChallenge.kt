package app.pwrflow.domain.challenge

import kotlin.random.Random

/**
 * A two-digit multiplication the user must solve to stop a focus session early in hard mode.
 * The point is friction, not difficulty: it should take a few seconds of real thought.
 */
data class MathChallenge(val a: Int, val b: Int) {
    val answer: Int get() = a * b

    /** Accepts surrounding whitespace; anything that is not exactly the answer is wrong. */
    fun isCorrect(input: String): Boolean = input.trim().toIntOrNull() == answer

    companion object {
        val FIRST_RANGE = 13..49
        val SECOND_RANGE = 13..29

        fun random(random: Random = Random.Default): MathChallenge = MathChallenge(
            a = random.nextInt(FIRST_RANGE.first, FIRST_RANGE.last + 1),
            b = random.nextInt(SECOND_RANGE.first, SECOND_RANGE.last + 1),
        )

        /** A new problem that differs from [previous], so a wrong guess cannot simply be retried. */
        fun next(previous: MathChallenge, random: Random = Random.Default): MathChallenge {
            var candidate = random(random)
            while (candidate == previous) candidate = random(random)
            return candidate
        }
    }
}
