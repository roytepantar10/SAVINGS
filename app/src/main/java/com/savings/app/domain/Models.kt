package com.savings.app.domain

import kotlinx.coroutines.flow.Flow

enum class PlanType(val title: String) { FIXED("Fixed daily amount"), PROGRESSIVE("Progressive daily amount") }
enum class DayStatus(val label: String) { SAVED("Saved"), PENDING("Pending"), MISSED("Missed"), UPCOMING("Upcoming") }
enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

enum class ColorTheme(val label: String) { FOREST("Forest"), OCEAN("Ocean"), PLUM("Plum") }

enum class AppFont(val label: String) { PLEX("IBM Plex"), DEFAULT("Default") }

enum class GoalType(val emoji: String, val title: String) {
    EMERGENCY("💸", "Emergency fund"), PHONE("📱", "New phone"),
    VACATION("🏖️", "Vacation"), GIFT("🎁", "Gift"),
    EDUCATION("🎓", "Education"), HOME("🏠", "New home"),
    VEHICLE("🚗", "New vehicle"), OTHER("💰", "Other"),
}

data class UserPreferences(val theme: ThemeMode, val onboarded: Boolean, val reminderOn: Boolean, val reminderHour: Int, val reminderMinute: Int, val sound: Boolean = true, val vibrate: Boolean = true, val colorTheme: ColorTheme = ColorTheme.OCEAN, val font: AppFont = AppFont.DEFAULT, val goal: GoalType? = null, val goalName: String = "")

enum class PlanStatus(val label: String) { ACTIVE("Active"), PAUSED("Paused"), COMPLETED("Completed"), CANCELLED("Cancelled") }

interface SavingsRepository<Plan, Entry, Reminder> {
    fun plans(): Flow<List<Plan>>
    fun entries(planId: Long): Flow<List<Entry>>
    fun reminder(): Flow<Reminder?>
    fun openPlan(): Flow<Plan?>
    /** Throws IllegalStateException if a plan is already open and [replaceOpen] is false. */
    suspend fun createPlan(draft: PlanDraft, today: Long, replaceOpen: Boolean): Long
    suspend fun markSaved(planId: Long, dayNumber: Int, amount: Long, today: Long, now: Long): Boolean
    suspend fun pause(planId: Long, today: Long)
    suspend fun resume(planId: Long, today: Long)
    suspend fun close(planId: Long, result: PlanStatus, today: Long)
    suspend fun saveReminder(reminder: Reminder)
}
