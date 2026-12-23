package com.savings.app.domain

/** Pure savings rules. No Android, Room or UI dependencies. Money is in poisha, dates are epoch days. */

data class PlanDraft(
    val type: PlanType, val startAmount: Long, val increment: Long,
    val durationDays: Int, val startEpochDay: Long,
)

data class ScheduledDay(
    val number: Int, val epochDay: Long, val scheduled: Long,
    val saved: Boolean = false, val actual: Long = 0,
)

/** One pause from the plan's history; [resumed] is null while it is still open. */
data class PauseSpan(val from: Long, val resumed: Long? = null) {
    operator fun contains(day: Long) = day >= from && (resumed == null || day < resumed)
}

data class Summary(
    val totalSaved: Long, val totalTarget: Long, val remaining: Long,
    val savedDays: Int, val totalDays: Int, val remainingDays: Int,
    val completionPercent: Int, val streak: Int,
)

object SavingsEngine {
    const val MAX_AMOUNT = 100_000_000L // ৳1,000,000 per entry or increment
    const val MAX_DAYS = 3650
    const val MAX_START_OFFSET = 365L

    /** Returns a message for the first problem, or null if the draft is valid. */
    fun validate(draft: PlanDraft, today: Long): String? = when {
        draft.startAmount <= 0 -> "Enter a daily amount above zero."
        draft.startAmount > MAX_AMOUNT -> "That amount is too large."
        draft.type == PlanType.PROGRESSIVE && draft.increment <= 0 -> "Enter a daily increase above zero."
        draft.type == PlanType.PROGRESSIVE && draft.increment > MAX_AMOUNT -> "That increase is too large."
        draft.durationDays !in 1..MAX_DAYS -> "Duration must be 1 to $MAX_DAYS days."
        draft.startEpochDay !in (today - MAX_START_OFFSET)..(today + MAX_START_OFFSET) ->
            "Start date must be within a year of today."
        else -> null
    }

    fun amountFor(draft: PlanDraft, dayNumber: Int): Long {
        require(dayNumber in 1..draft.durationDays)
        if (draft.type == PlanType.FIXED) return draft.startAmount
        return Math.addExact(draft.startAmount, Math.multiplyExact((dayNumber - 1).toLong(), draft.increment))
    }

    /** n × (first + last) / 2, which equals (n / 2) × [2a + (n − 1)d] without losing the half. */
    fun totalTarget(draft: PlanDraft): Long = Math.multiplyExact(
        draft.durationDays.toLong(), Math.addExact(draft.startAmount, amountFor(draft, draft.durationDays)),
    ) / 2

    fun schedule(draft: PlanDraft): List<ScheduledDay> = (1..draft.durationDays).map {
        ScheduledDay(it, draft.startEpochDay + it - 1, amountFor(draft, it))
    }

    fun statusOf(day: ScheduledDay, today: Long, pausedFrom: Long?): DayStatus = when {
        day.saved -> DayStatus.SAVED
        pausedFrom != null && day.epochDay >= pausedFrom -> DayStatus.UPCOMING
        day.epochDay > today -> DayStatus.UPCOMING
        day.epochDay == today -> DayStatus.PENDING
        else -> DayStatus.MISSED
    }

    fun canSave(day: ScheduledDay, today: Long, pausedFrom: Long?): Boolean =
        statusOf(day, today, pausedFrom).let { it == DayStatus.PENDING || it == DayStatus.MISSED }

    /** First date that stops counting when pausing today. A day already saved is never moved. */
    fun pauseStart(days: List<ScheduledDay>, today: Long): Long {
        val afterLastSaved = days.filter { it.saved }.maxOfOrNull { it.epochDay + 1 } ?: Long.MIN_VALUE
        return maxOf(today, afterLastSaved, days.minOf { it.epochDay })
    }

    /** Moves unreached days forward by the length of the pause. Day numbers and amounts never change. */
    fun resume(days: List<ScheduledDay>, pausedFrom: Long, today: Long): List<ScheduledDay> {
        val shift = (today - pausedFrom).coerceAtLeast(0)
        return days.map { if (it.epochDay >= pausedFrom) it.copy(epochDay = it.epochDay + shift) else it }
    }

    /**
     * Streak: consecutive saved scheduled days ending at the latest day that is due.
     * Today doesn't break it while still unsaved. Saving a missed day later repairs the gap.
     * An unsaved day inside a pause is never due. After a resume the days have already moved past
     * the pause; while paused, or if closed while paused, they haven't, so [pauses] excludes them.
     */
    fun streak(days: List<ScheduledDay>, today: Long, pauses: List<PauseSpan> = emptyList()): Int {
        val due = days.filter { day ->
            if (day.saved) day.epochDay <= today
            else day.epochDay < today && pauses.none { day.epochDay in it }
        }.sortedBy { it.number }
        return due.asReversed().takeWhile { it.saved }.size
    }

    fun summarize(
        days: List<ScheduledDay>, totalTarget: Long, today: Long, pauses: List<PauseSpan> = emptyList(),
    ): Summary {
        val saved = days.filter { it.saved }
        val total = saved.fold(0L) { sum, d -> Math.addExact(sum, d.actual) }
        return Summary(
            totalSaved = total, totalTarget = totalTarget, remaining = (totalTarget - total).coerceAtLeast(0),
            savedDays = saved.size, totalDays = days.size, remainingDays = days.size - saved.size,
            completionPercent = if (days.isEmpty()) 0 else saved.size * 100 / days.size,
            streak = streak(days, today, pauses),
        )
    }
}
