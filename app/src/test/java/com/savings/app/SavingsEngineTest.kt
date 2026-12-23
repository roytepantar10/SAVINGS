package com.savings.app

import com.savings.app.domain.*
import org.junit.Assert.*
import org.junit.Test

class SavingsEngineTest {
    private val fixed = PlanDraft(PlanType.FIXED, 5_000, 0, 365, 1_000)
    private val rising = PlanDraft(PlanType.PROGRESSIVE, 500, 500, 365, 1_000)

    @Test fun totals() {
        assertEquals(1_825_000, SavingsEngine.totalTarget(fixed))
        assertEquals(33_397_500, SavingsEngine.totalTarget(rising))
        assertEquals(SavingsEngine.schedule(rising).sumOf { it.scheduled }, SavingsEngine.totalTarget(rising))
        assertEquals(2_000, SavingsEngine.amountFor(rising, 4))
    }

    @Test fun missedDayDoesNotShiftSchedule() {
        val third = SavingsEngine.schedule(rising)[2]
        assertEquals(3, third.number)
        assertEquals(1_002, third.epochDay)
        assertEquals(1_500, third.scheduled)
    }

    @Test fun pauseShiftsOnlyUnreachedDays() {
        val days = SavingsEngine.schedule(fixed)
        val from = SavingsEngine.pauseStart(days, 1_002)
        val moved = SavingsEngine.resume(days, from, 1_012)
        assertEquals(1_001, moved[1].epochDay)
        assertEquals(1_012, moved[2].epochDay)
        assertEquals(moved.size, moved.map { it.epochDay }.toSet().size)
    }

    @Test fun savedTodayStaysPutWhenPausing() {
        val days = SavingsEngine.schedule(fixed).map { if (it.number == 1) it.copy(saved = true) else it }
        assertEquals(1_001, SavingsEngine.pauseStart(days, 1_000))
    }

    @Test fun streakIgnoresUnsavedTodayAndBreaksOnMiss() {
        val days = SavingsEngine.schedule(fixed).map { if (it.number in listOf(1, 3, 4)) it.copy(saved = true) else it }
        assertEquals(2, SavingsEngine.streak(days, 1_004))
        assertEquals(0, SavingsEngine.streak(days, 1_005))
    }

    @Test fun rejectsBadInput() {
        assertNotNull(SavingsEngine.validate(fixed.copy(startAmount = 0), 1_000))
        assertNotNull(SavingsEngine.validate(fixed.copy(durationDays = 5_000), 1_000))
        assertNotNull(SavingsEngine.validate(rising.copy(increment = -1), 1_000))
        assertNull(SavingsEngine.validate(rising, 1_000))
    }
}
