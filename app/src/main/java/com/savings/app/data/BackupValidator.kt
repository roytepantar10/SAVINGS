package com.savings.app.data

import com.savings.app.database.*
import com.savings.app.domain.*

/** Checks that imported data is something the app itself could have written. Never changes it. */
object BackupValidator {
    private const val DAMAGED = "The backup is damaged or was edited"
    private val DATES = -100_000L..100_000L

    /** Returns a message for the first problem, or null. */
    fun validate(b: Backup): String? {
        val ids = b.plans.map { it.id }.toSet()
        if (ids.size != b.plans.size || ids.any { it <= 0 }) return "$DAMAGED: plan IDs are invalid or repeated."
        if (b.plans.count { it.openSlot != null } > 1) return "$DAMAGED: more than one plan is open."
        if (b.entries.any { it.planId !in ids } || b.pauses.any { it.planId !in ids })
            return "$DAMAGED: a record belongs to no plan."
        if (b.entries.distinctBy { it.planId to it.dayNumber }.size != b.entries.size ||
            b.entries.distinctBy { it.planId to it.epochDay }.size != b.entries.size
        ) return "$DAMAGED: a plan day appears twice."
        if (b.pauses.any { it.id <= 0 } || b.pauses.distinctBy { it.id }.size != b.pauses.size)
            return "$DAMAGED: pause IDs are invalid or repeated."
        val dates = b.plans.flatMap { listOfNotNull(it.startEpochDay, it.pausedFromEpochDay, it.closedEpochDay) } +
            b.entries.map { it.epochDay } + b.pauses.flatMap { listOfNotNull(it.fromEpochDay, it.resumedEpochDay) }
        if (dates.any { it !in DATES }) return "$DAMAGED: a date is out of range."
        val times = listOfNotNull(b.prefs.reminderHour to b.prefs.reminderMinute, b.reminder?.let { it.hour to it.minute })
        if (times.any { it.first !in 0..23 || it.second !in 0..59 }) return "$DAMAGED: the reminder time is invalid."

        val entries = b.entries.groupBy { it.planId }
        val pauses = b.pauses.groupBy { it.planId }
        return b.plans.firstNotNullOfOrNull { p ->
            checkPlan(p, entries[p.id].orEmpty(), pauses[p.id].orEmpty().sortedBy { it.id })
                ?.let { "$DAMAGED: plan ${p.id} $it." }
        }
    }

    private fun checkPlan(p: SavingsPlan, days: List<SavingsEntry>, pauses: List<PlanPause>): String? {
        val open = p.status == PlanStatus.ACTIVE || p.status == PlanStatus.PAUSED
        if (p.openSlot != (if (open) 1 else null) || (open && p.closedEpochDay != null) ||
            (p.status == PlanStatus.COMPLETED && p.closedEpochDay == null)
        ) return "has a status that doesn't match its records"
        val paused = p.status == PlanStatus.PAUSED
        if ((p.pausedFromEpochDay != null) != paused) return "has an inconsistent pause date"
        val openPauses = pauses.filter { it.resumedEpochDay == null }
        val pausesMatch = if (paused)
            openPauses.size == 1 && openPauses[0] == pauses.last() && openPauses[0].fromEpochDay == p.pausedFromEpochDay
        else openPauses.isEmpty()
        if (!pausesMatch) return "has an inconsistent pause history"
        if (p.durationDays !in 1..SavingsEngine.MAX_DAYS) return "has an invalid duration"
        if (days.any { it.dayNumber !in 1..p.durationDays }) return "has a day outside its duration"
        if (days.any {
                if (it.status == DayStatus.SAVED) it.actualAmount !in 1..SavingsEngine.MAX_AMOUNT
                else it.actualAmount != 0L || it.completedAt != null
            }
        ) return "has an invalid saved amount or record status"

        // Plans migrated from database v1 are the only closed plans without a closing date.
        // They may hold only some days, and their amounts predate the current rules.
        if (p.status == PlanStatus.CANCELLED && p.closedEpochDay == null) {
            if (p.startAmount < 0 || p.dailyIncrease < 0 || p.totalTarget < 0 || pauses.isNotEmpty())
                return "has invalid values"
            return null
        }

        val draft = PlanDraft(p.type, p.startAmount, p.dailyIncrease, p.durationDays, p.startEpochDay)
        // Passing the start date as "today" skips the new-plan rule about how far off it may be.
        if (SavingsEngine.validate(draft, p.startEpochDay) != null ||
            (p.type == PlanType.FIXED && p.dailyIncrease != 0L) || p.currency != "BDT"
        ) return "has invalid amounts or currency"
        if (p.totalTarget != SavingsEngine.totalTarget(draft)) return "has a wrong total target"
        // The app writes every day when a plan is created.
        if (days.size != p.durationDays) return "is missing daily records"
        if (days.any { it.status != DayStatus.SAVED && it.status != DayStatus.UPCOMING })
            return "has an invalid record status"
        if (days.any { it.scheduledAmount != SavingsEngine.amountFor(draft, it.dayNumber) })
            return "has a scheduled amount that doesn't match its formula"
        if (open && days.all { it.status == DayStatus.SAVED }) return "is fully saved but still open"
        if (paused && days.any { it.status == DayStatus.SAVED && it.epochDay >= p.pausedFromEpochDay!! })
            return "has a saving dated inside a pause"
        return checkDates(p, days, pauses)
    }

    /** Replays each resume with the engine and compares the resulting dates. */
    private fun checkDates(p: SavingsPlan, days: List<SavingsEntry>, pauses: List<PlanPause>): String? {
        val actual = days.sortedBy { it.dayNumber }.map { it.epochDay }
        var replay = SavingsEngine.schedule(
            PlanDraft(p.type, p.startAmount, p.dailyIncrease, p.durationDays, p.startEpochDay),
        )
        var beforeLast = replay
        pauses.forEach { pause ->
            val resumed = pause.resumedEpochDay ?: return@forEach
            beforeLast = replay
            replay = SavingsEngine.resume(replay, pause.fromEpochDay, resumed)
        }
        // Closing while paused also ends the pause, on the closing date, but moves no days.
        val closedWhilePaused = p.closedEpochDay != null && pauses.lastOrNull()?.resumedEpochDay == p.closedEpochDay
        val matches = actual == replay.map { it.epochDay } ||
            (closedWhilePaused && actual == beforeLast.map { it.epochDay })
        return if (matches) null else "has dates that don't match its day numbers and pauses"
    }
}
