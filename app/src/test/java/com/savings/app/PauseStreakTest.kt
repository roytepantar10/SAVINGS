package com.savings.app

import com.savings.app.domain.*
import org.junit.Assert.assertEquals
import org.junit.Test

class PauseStreakTest {
    private val days = SavingsEngine.schedule(PlanDraft(PlanType.FIXED, 5_000, 0, 30, 1_000))
    private fun List<ScheduledDay>.save(vararg n: Int) = map { if (it.number in n) it.copy(saved = true, actual = 5_000) else it }

    @Test fun openPauseKeepsStreak() {
        assertEquals(3, SavingsEngine.streak(days.save(1, 2, 3), 1_020, listOf(PauseSpan(1_003))))
    }

    @Test fun resumedPlanContinuesStreak() {
        val moved = SavingsEngine.resume(days.save(1, 2, 3), 1_003, 1_010)
        val pauses = listOf(PauseSpan(1_003, 1_010))
        assertEquals(3, SavingsEngine.streak(moved, 1_010, pauses))
        assertEquals(4, SavingsEngine.streak(moved.save(4), 1_010, pauses))
        assertEquals(0, SavingsEngine.streak(moved, 1_011, pauses))
    }

    @Test fun missBeforePauseStillBreaks() {
        assertEquals(0, SavingsEngine.streak(days.save(1, 2), 1_020, listOf(PauseSpan(1_003))))
    }

    @Test fun closedWhilePausedKeepsStreak() {
        assertEquals(3, SavingsEngine.streak(days.save(1, 2, 3), 1_015, listOf(PauseSpan(1_003, 1_015))))
    }
}
