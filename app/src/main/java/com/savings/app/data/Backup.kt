package com.savings.app.data

import android.net.Uri
import android.util.Log
import androidx.room.withTransaction
import com.savings.app.SavingsApp
import com.savings.app.database.*
import com.savings.app.domain.*
import java.io.File
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val FORMAT = "SAVINGS_BACKUP"
private const val SCHEMA = 1
private const val MAX_BYTES = 20_000_000

data class Backup(
    val exportedAt: String, val plans: List<SavingsPlan>, val entries: List<SavingsEntry>,
    val pauses: List<PlanPause>, val reminder: ReminderSettings?, val prefs: UserPreferences,
) {
    val totalSaved get() = entries.filter { it.status == DayStatus.SAVED }.fold(0L) { a, e -> Math.addExact(a, e.actualAmount) }
}

private data class RestoreState(val backup: Backup, val notYetDay: Long? = null)

class BackupManager(private val app: SavingsApp) {
    private val db get() = app.savings.db

    private val journal by lazy {
        RestoreJournal(
            File(app.noBackupFilesDir, "restore-journal.json"),
            encode = { s: RestoreState -> JSONObject().put("data", encode(s.backup)).putOpt("notYetDay", s.notYetDay).toString() },
            // No validation here: whatever was on the device must always be recoverable.
            decode = { text -> JSONObject(text).let { RestoreState(parse(it.getJSONObject("data")), it.optionalLong("notYetDay")) } },
            snapshot = ::snapshot, apply = ::applyState,
        )
    }

    /** Rolls back an interrupted restore. False means it is still unfinished and data must not be used. */
    suspend fun recover(): Boolean = withContext(NonCancellable + Dispatchers.IO) {
        try { journal.recover(); true }
        catch (e: Exception) { Log.e("SAVINGS", "Restore recovery failed", e); false }
    }

    suspend fun export(uri: Uri) = withContext(Dispatchers.IO) {
        val prefs = app.preferences.preferences.first()
        val data = db.withTransaction {
            val d = db.dao()
            Backup(Instant.now().toString(), d.allPlans(), d.allEntries(), d.allPauses(), d.reminderNow(), prefs)
        }
        val bytes = encode(data).toString().toByteArray()
        val out = app.contentResolver.openOutputStream(uri, "wt") ?: error("Couldn’t open that location.")
        out.use { it.write(bytes) }
    }

    /** Reads and validates only; nothing is changed. */
    suspend fun read(uri: Uri): Backup = withContext(Dispatchers.IO) {
        val input = app.contentResolver.openInputStream(uri) ?: error("Couldn’t open that file.")
        val text = input.use { stream ->
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            while (true) {
                val n = stream.read(chunk)
                if (n < 0) break
                buffer.write(chunk, 0, n)
                require(buffer.size() <= MAX_BYTES) { "That file is too large." }
            }
            buffer.toString("UTF-8")
        }
        try { decode(JSONObject(text)) }
        catch (e: org.json.JSONException) { throw IllegalArgumentException("This isn’t a valid UVault backup.") }
        catch (e: IllegalArgumentException) {
            if (e.message?.startsWith("No enum constant") == true) throw IllegalArgumentException("The backup is damaged or was edited.")
            throw e
        }
    }

    /** Replaces all data, or leaves the previous database and settings in place. */
    suspend fun restore(b: Backup) = withContext(NonCancellable + Dispatchers.IO) {
        BackupValidator.validate(b)?.let { throw IllegalArgumentException(it) }
        try { journal.run(RestoreState(b)) }
        catch (e: RestoreRolledBackException) {
            throw IllegalArgumentException("Restore failed. Your previous data was kept.")
        } catch (e: RestoreIncompleteException) {
            app.restoreBlocked.value = true
            throw IllegalArgumentException("Restore didn’t finish. Your previous data will be recovered.")
        }
    }

    private suspend fun snapshot(): RestoreState {
        val (prefs, notYetDay) = app.preferences.snapshot()
        val data = db.withTransaction {
            val d = db.dao()
            Backup(Instant.now().toString(), d.allPlans(), d.allEntries(), d.allPauses(), d.reminderNow(), prefs)
        }
        return RestoreState(data, notYetDay)
    }

    private suspend fun applyState(state: RestoreState) {
        val b = state.backup
        db.withTransaction {
            val d = db.dao()
            d.clearPlans() // entries and pauses cascade
            d.clearReminder()
            b.plans.forEach { d.insertPlan(it) }
            d.insertEntries(b.entries)
            b.pauses.forEach { d.insertPause(it) }
            b.reminder?.let { d.saveReminder(it) }
            check(d.allPlans().size == b.plans.size && d.allEntries().size == b.entries.size &&
                d.allEntries().filter { it.status == DayStatus.SAVED }.sumOf { it.actualAmount } == b.totalSaved)
        }
        app.preferences.restore(b.prefs, state.notYetDay)
    }

    private fun encode(b: Backup) = JSONObject()
        .put("format", FORMAT).put("schemaVersion", SCHEMA)
        .put("appVersion", app.packageManager.getPackageInfo(app.packageName, 0).versionName)
        .put("exportedAt", b.exportedAt).put("totalSaved", b.totalSaved)
        .put("plans", JSONArray(b.plans.map { p ->
            JSONObject().put("id", p.id).put("type", p.type.name).put("startAmount", p.startAmount)
                .put("dailyIncrease", p.dailyIncrease).put("startEpochDay", p.startEpochDay)
                .put("durationDays", p.durationDays).put("currency", p.currency).put("totalTarget", p.totalTarget)
                .put("status", p.status.name).putOpt("openSlot", p.openSlot)
                .putOpt("pausedFrom", p.pausedFromEpochDay).putOpt("closedDay", p.closedEpochDay)
        }))
        .put("entries", JSONArray(b.entries.map { e ->
            JSONObject().put("planId", e.planId).put("day", e.dayNumber).put("epochDay", e.epochDay)
                .put("scheduled", e.scheduledAmount).put("actual", e.actualAmount)
                .put("status", e.status.name).putOpt("completedAt", e.completedAt)
        }))
        .put("pauses", JSONArray(b.pauses.map { p ->
            JSONObject().put("id", p.id).put("planId", p.planId).put("from", p.fromEpochDay)
                .putOpt("resumed", p.resumedEpochDay)
        }))
        .putOpt("reminder", b.reminder?.let {
            JSONObject().put("enabled", it.enabled).put("hour", it.hour).put("minute", it.minute)
        })
        .put("settings", b.prefs.let {
            JSONObject().put("theme", it.theme.name).put("onboarded", it.onboarded).put("reminderOn", it.reminderOn)
                .put("hour", it.reminderHour).put("minute", it.reminderMinute)
                .put("sound", it.sound).put("vibrate", it.vibrate)
                .put("colorTheme", it.colorTheme.name).put("font", it.font.name)
                .putOpt("goal", it.goal?.name).put("goalName", it.goalName)
        })

    private fun <T> JSONObject.list(key: String, read: (JSONObject) -> T): List<T> =
        getJSONArray(key).let { a -> (0 until a.length()).map { read(a.getJSONObject(it)) } }

    private fun JSONObject.optionalLong(key: String) = if (isNull(key)) null else getLong(key)

    private fun decode(j: JSONObject): Backup {
        val result = parse(j)
        BackupValidator.validate(result)?.let { throw IllegalArgumentException(it) }
        require(result.totalSaved == j.getLong("totalSaved")) { "The backup’s saved total doesn’t match its records." }
        return result
    }

    private fun parse(j: JSONObject): Backup {
        require(j.optString("format") == FORMAT) { "This isn’t a UVault backup." }
        val version = j.getInt("schemaVersion")
        require(version <= SCHEMA) { "This backup is from a newer UVault. Update the app first." }
        require(version == SCHEMA) { "Unsupported backup version." }
        val plans = j.list("plans") {
            SavingsPlan(it.getLong("id"), PlanType.valueOf(it.getString("type")), it.getLong("startAmount"),
                it.getLong("dailyIncrease"), it.getLong("startEpochDay"), it.getInt("durationDays"),
                it.getString("currency"), it.getLong("totalTarget"), PlanStatus.valueOf(it.getString("status")),
                it.optionalLong("openSlot")?.toInt(), it.optionalLong("pausedFrom"), it.optionalLong("closedDay"))
        }
        val entries = j.list("entries") {
            SavingsEntry(it.getLong("planId"), it.getInt("day"), it.getLong("epochDay"), it.getLong("scheduled"),
                it.getLong("actual"), DayStatus.valueOf(it.getString("status")), it.optionalLong("completedAt"))
        }
        val pauses = j.list("pauses") {
            PlanPause(it.getLong("id"), it.getLong("planId"), it.getLong("from"), it.optionalLong("resumed"))
        }
        val reminder = j.optJSONObject("reminder")?.let {
            ReminderSettings(1, it.getBoolean("enabled"), it.getInt("hour"), it.getInt("minute"))
        }
        val s = j.getJSONObject("settings")
        val prefs = UserPreferences(ThemeMode.valueOf(s.getString("theme")), s.getBoolean("onboarded"),
            s.getBoolean("reminderOn"), s.getInt("hour"), s.getInt("minute"), s.getBoolean("sound"), s.getBoolean("vibrate"),
            ColorTheme.entries.firstOrNull { it.name == s.optString("colorTheme") } ?: ColorTheme.OCEAN,
            AppFont.entries.firstOrNull { it.name == s.optString("font") } ?: AppFont.DEFAULT,
            GoalType.entries.firstOrNull { it.name == s.optString("goal") }, s.optString("goalName"))

        return Backup(j.getString("exportedAt"), plans, entries, pauses, reminder, prefs)
    }
}
