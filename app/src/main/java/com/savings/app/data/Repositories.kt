package com.savings.app.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.withTransaction
import com.savings.app.database.*
import com.savings.app.domain.*
import java.io.IOException
import kotlinx.coroutines.flow.*

fun SavingsEntry.toDay() = ScheduledDay(dayNumber, epochDay, scheduledAmount, status == DayStatus.SAVED, actualAmount)

fun PlanPause.toSpan() = PauseSpan(fromEpochDay, resumedEpochDay)

class RoomSavingsRepository(val db: SavingsDatabase) : SavingsRepository<SavingsPlan, SavingsEntry, ReminderSettings> {
    private val dao = db.dao()
    override fun plans() = dao.plans()
    override fun entries(planId: Long) = dao.entries(planId)
    override fun reminder() = dao.reminder()
    override fun openPlan() = dao.openPlan()
    fun savedTotals() = dao.savedTotals()
    fun pauses(planId: Long) = dao.pauses(planId).map { list -> list.map { it.toSpan() } }
    override suspend fun saveReminder(reminder: ReminderSettings) = dao.saveReminder(reminder)

    override suspend fun createPlan(draft: PlanDraft, today: Long, replaceOpen: Boolean): Long = db.withTransaction {
        SavingsEngine.validate(draft, today)?.let { throw IllegalArgumentException(it) }
        dao.findOpenPlan()?.let {
            check(replaceOpen) { "A plan is already open." }
            finish(it, PlanStatus.CANCELLED, today)
        }
        val id = dao.insertPlan(
            SavingsPlan(
                type = draft.type, startAmount = draft.startAmount,
                dailyIncrease = if (draft.type == PlanType.PROGRESSIVE) draft.increment else 0,
                startEpochDay = draft.startEpochDay, durationDays = draft.durationDays, currency = "BDT",
                totalTarget = SavingsEngine.totalTarget(draft), status = PlanStatus.ACTIVE, openSlot = 1,
            )
        )
        dao.insertEntries(SavingsEngine.schedule(draft).map { SavingsEntry(id, it.number, it.epochDay, it.scheduled) })
        id
    }

    /** Re-reads inside the transaction, so a double tap can't count twice. */
    override suspend fun markSaved(planId: Long, dayNumber: Int, amount: Long, today: Long, now: Long): Boolean = db.withTransaction {
        require(amount in 1..SavingsEngine.MAX_AMOUNT) { "Enter a valid amount." }
        val plan = dao.findPlan(planId)?.takeIf { it.openSlot != null } ?: return@withTransaction false
        val entries = dao.entriesNow(planId)
        val entry = entries.firstOrNull { it.dayNumber == dayNumber } ?: return@withTransaction false
        if (!SavingsEngine.canSave(entry.toDay(), today, plan.pausedFromEpochDay)) return@withTransaction false
        dao.updateEntry(entry.copy(status = DayStatus.SAVED, actualAmount = amount, completedAt = now))
        if (entries.all { it.dayNumber == dayNumber || it.status == DayStatus.SAVED }) finish(plan, PlanStatus.COMPLETED, today)
        true
    }

    override suspend fun pause(planId: Long, today: Long): Unit = db.withTransaction {
        val plan = dao.findPlan(planId)
        if (plan?.status == PlanStatus.ACTIVE) {
            val from = SavingsEngine.pauseStart(dao.entriesNow(planId).map { it.toDay() }, today)
            dao.updatePlan(plan.copy(status = PlanStatus.PAUSED, pausedFromEpochDay = from))
            dao.insertPause(PlanPause(planId = planId, fromEpochDay = from))
        }
    }

    override suspend fun resume(planId: Long, today: Long): Unit = db.withTransaction {
        val plan = dao.findPlan(planId)
        val from = plan?.pausedFromEpochDay
        if (plan?.status == PlanStatus.PAUSED && from != null) {
            val entries = dao.entriesNow(planId)
            val moved = SavingsEngine.resume(entries.map { it.toDay() }, from, today)
            // Latest first, so a date is always free before another day moves onto it.
            entries.indices.reversed().forEach { i ->
                if (entries[i].epochDay != moved[i].epochDay) dao.updateEntry(entries[i].copy(epochDay = moved[i].epochDay))
            }
            dao.updatePlan(plan.copy(status = PlanStatus.ACTIVE, pausedFromEpochDay = null))
            dao.endPause(planId, today)
        }
    }

    override suspend fun close(planId: Long, result: PlanStatus, today: Long): Unit = db.withTransaction {
        require(result == PlanStatus.COMPLETED || result == PlanStatus.CANCELLED)
        dao.findPlan(planId)?.takeIf { it.openSlot != null }?.let { finish(it, result, today) }
        Unit
    }

    private suspend fun finish(plan: SavingsPlan, result: PlanStatus, today: Long) {
        dao.updatePlan(plan.copy(status = result, openSlot = null, pausedFromEpochDay = null, closedEpochDay = today))
        dao.endPause(plan.id, today)
    }
}

private val Context.store by preferencesDataStore("settings")

class PreferencesRepository(private val context: Context) {
    private val theme = stringPreferencesKey("theme")
    private val onboarded = booleanPreferencesKey("onboarded")
    private val reminderOn = booleanPreferencesKey("reminder_on")
    private val hour = intPreferencesKey("reminder_hour")
    private val minute = intPreferencesKey("reminder_minute")

    private val sound = booleanPreferencesKey("reminder_sound")
    private val vibrate = booleanPreferencesKey("reminder_vibrate")
    private val colorTheme = stringPreferencesKey("color_theme")
    private val appFont = stringPreferencesKey("app_font")
    private val goal = stringPreferencesKey("goal")
    private val goalName = stringPreferencesKey("goal_name")
    private val notYet = longPreferencesKey("not_yet_day")

    suspend fun setTime(h: Int, m: Int) { context.store.edit { it[hour] = h; it[minute] = m } }
    suspend fun setSound(on: Boolean) { context.store.edit { it[sound] = on } }
    suspend fun setVibrate(on: Boolean) { context.store.edit { it[vibrate] = on } }
    suspend fun setNotYet(day: Long) { context.store.edit { it[notYet] = day } }
    suspend fun notYetDay(): Long? = context.store.data.first()[notYet]

    val preferences: Flow<UserPreferences> = context.store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toUser() }

    private fun Preferences.toUser() = UserPreferences(
        ThemeMode.entries.firstOrNull { it.name == this[theme] } ?: ThemeMode.SYSTEM,
        this[onboarded] ?: false, this[reminderOn] ?: true, this[hour] ?: 21, this[minute] ?: 0,
        this[sound] ?: true, this[vibrate] ?: true,
        ColorTheme.entries.firstOrNull { it.name == this[colorTheme] } ?: ColorTheme.OCEAN,
        AppFont.entries.firstOrNull { it.name == this[appFont] } ?: AppFont.DEFAULT,
        GoalType.entries.firstOrNull { it.name == this[goal] }, this[goalName] ?: "",
    )

    /** For rollback: a read error must fail here, not turn into default settings. */
    suspend fun snapshot(): Pair<UserPreferences, Long?> = context.store.data.first().let { it.toUser() to it[notYet] }

    suspend fun restore(p: UserPreferences, notYetDay: Long? = null) {
        context.store.edit {
            it[theme] = p.theme.name; it[onboarded] = p.onboarded; it[reminderOn] = p.reminderOn
            it[hour] = p.reminderHour; it[minute] = p.reminderMinute
            it[sound] = p.sound; it[vibrate] = p.vibrate; it[colorTheme] = p.colorTheme.name; it[appFont] = p.font.name
            val saved = p.goal
            if (saved == null) it.remove(goal) else it[goal] = saved.name
            it[goalName] = p.goalName
            if (notYetDay == null) it.remove(notYet) else it[notYet] = notYetDay
        }
    }
    suspend fun setGoal(type: GoalType, name: String) { context.store.edit { it[goal] = type.name; it[goalName] = name } }
    suspend fun setTheme(mode: ThemeMode) { context.store.edit { it[theme] = mode.name } }
    suspend fun setColorTheme(value: ColorTheme) { context.store.edit { it[colorTheme] = value.name } }
    suspend fun setFont(value: AppFont) { context.store.edit { it[appFont] = value.name } }
    suspend fun completeOnboarding() { context.store.edit { it[onboarded] = true } }
    suspend fun setReminder(on: Boolean) { context.store.edit { it[reminderOn] = on } }
}
