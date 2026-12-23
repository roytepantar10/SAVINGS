package com.savings.app

import com.savings.app.data.*
import com.savings.app.database.*
import com.savings.app.domain.*
import org.junit.Assert.*
import org.junit.Test

class BackupValidatorTest {
    private val draft = PlanDraft(PlanType.PROGRESSIVE, 500, 500, 5, 1_000)
    private val plan = SavingsPlan(1, draft.type, 500, 500, 1_000, 5, "BDT",
        SavingsEngine.totalTarget(draft), PlanStatus.ACTIVE, 1)
    private val entries = SavingsEngine.schedule(draft).map { SavingsEntry(1, it.number, it.epochDay, it.scheduled) }
    private fun backup(p: SavingsPlan = plan, e: List<SavingsEntry> = entries, pauses: List<PlanPause> = emptyList()) =
        Backup("2026-01-01T00:00:00Z", listOf(p), e, pauses, null, UserPreferences(ThemeMode.SYSTEM, true, false, 21, 0))
    private fun rejected(b: Backup) = assertNotNull(BackupValidator.validate(b))
    private fun accepted(b: Backup) = assertNull(BackupValidator.validate(b))

    @Test fun acceptsNewPlanAndAnyEnteredAmount() {
        accepted(backup())
        accepted(backup(e = entries.map { if (it.dayNumber == 1) it.copy(status = DayStatus.SAVED, actualAmount = 7) else it }))
    }

    @Test fun rejectsInconsistentData() {
        rejected(backup(e = entries + entries[0]))
        rejected(backup(e = entries.drop(1)))
        rejected(backup(e = entries.map { it.copy(scheduledAmount = 500) }))
        rejected(backup(e = entries.map { it.copy(epochDay = it.epochDay + 1) }))
        rejected(backup(e = entries.map { it.copy(actualAmount = 1) }))
        rejected(backup(p = plan.copy(status = PlanStatus.PAUSED, pausedFromEpochDay = 1_002)))
        rejected(backup(p = plan.copy(totalTarget = 1)))
    }

    @Test fun acceptsResumedDatesAndCloseWhilePaused() {
        val moved = entries.map { if (it.epochDay >= 1_002) it.copy(epochDay = it.epochDay + 4) else it }
        val pause = listOf(PlanPause(1, 1, 1_002, 1_006))
        accepted(backup(e = moved, pauses = pause))
        val closed = plan.copy(status = PlanStatus.CANCELLED, openSlot = null, closedEpochDay = 1_006)
        accepted(backup(p = closed, pauses = pause))
    }

    @Test fun acceptsPartialMigratedHistory() {
        val old = plan.copy(status = PlanStatus.CANCELLED, openSlot = null)
        accepted(backup(p = old, e = entries.take(2)))
    }
}
