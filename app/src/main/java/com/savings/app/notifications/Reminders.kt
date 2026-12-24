package com.savings.app.notifications

import android.app.*
import android.content.*
import android.graphics.drawable.Icon
import android.os.Build
import androidx.work.*
import com.savings.app.MainActivity
import com.savings.app.R
import com.savings.app.SavingsApp
import com.savings.app.core.formatMoney
import com.savings.app.database.SavingsEntry
import com.savings.app.domain.*
import java.time.*
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.*

private const val ID = 1001
private const val ALARM = "com.savings.app.ALARM"
private const val YES = "com.savings.app.YES"
private const val NOT_YET = "com.savings.app.NOT_YET"
private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

private val PHRASES = listOf(
    "Small steps. Bigger savings.", "Your future self will thank you.",
    "Consistency builds more than money.", "Another day. Another step forward.",
    "Every contribution counts.", "Progress takes patience.", "Keep your goals in sight.",
    "A little today. More tomorrow.", "Discipline creates possibilities.", "Stay consistent. Stay focused.",
)

object Reminders {
    private val lock = Mutex()

    private fun action(c: Context, name: String, day: Long = 0) = PendingIntent.getBroadcast(
        c, 0, Intent(c, ReminderReceiver::class.java).setAction(name).putExtra("day", day), FLAGS)

    suspend fun today(app: SavingsApp): SavingsEntry? {
        val plan = app.savings.openPlan().first()?.takeIf { it.status == PlanStatus.ACTIVE } ?: return null
        val day = LocalDate.now().toEpochDay()
        return app.savings.entries(plan.id).first().firstOrNull { it.epochDay == day && it.status != DayStatus.SAVED }
    }

    /** Safe to call any time: one alarm and one notification at most. */
    suspend fun sync(c: Context) = lock.withLock {
        val app = c.applicationContext as SavingsApp
        if (app.restoreBlocked.value) return@withLock
        val prefs = app.preferences.preferences.first()
        val alarms = c.getSystemService(AlarmManager::class.java)
        val manager = c.getSystemService(NotificationManager::class.java)
        val alarm = action(c, ALARM)
        val plan = app.savings.openPlan().first()
        if (!prefs.reminderOn || plan?.status != PlanStatus.ACTIVE) {
            alarms.cancel(alarm)
            manager.cancel(ID)
            return@withLock
        }
        val now = ZonedDateTime.now()
        val at = LocalTime.of(prefs.reminderHour, prefs.reminderMinute)
        var next = now.toLocalDate().atTime(at).atZone(now.zone)
        val due = !next.isAfter(now)
        if (due) next = now.toLocalDate().plusDays(1).atTime(at).atZone(now.zone)
        val millis = next.toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms())
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, alarm)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, alarm)
        val entry = today(app)
        if (due && entry != null) show(c, app, entry, prefs) else manager.cancel(ID)
    }

    /** One phrase per reminder day: re-posts keep it, the next day takes the following one. */
    private fun phrase(c: Context, day: Long): String {
        val store = c.getSharedPreferences("phrases", Context.MODE_PRIVATE)
        var index = store.getInt("index", -1)
        if (index < 0 || store.getLong("day", 0) != day) {
            index = (index + 1) % PHRASES.size
            store.edit().putInt("index", index).putLong("day", day).apply()
        }
        return PHRASES[index]
    }

    private suspend fun show(c: Context, app: SavingsApp, e: SavingsEntry, p: UserPreferences) {
        val manager = c.getSystemService(NotificationManager::class.java)
        // Channel sound and vibration are fixed once created, so each combination has its own ID.
        val channel = "daily_${p.sound}_${p.vibrate}"
        manager.notificationChannels.filter { it.id.startsWith("daily_") && it.id != channel }
            .forEach { manager.deleteNotificationChannel(it.id) }
        manager.createNotificationChannel(
            NotificationChannel(channel, "Daily reminder", NotificationManager.IMPORTANCE_DEFAULT).apply {
                if (!p.sound) setSound(null, null)
                enableVibration(p.vibrate)
            })
        val status = if (app.preferences.notYetDay() == e.epochDay) "Today’s saving is pending."
            else "Did you save today?"
        val text = "Today’s target: ${formatMoney(e.scheduledAmount)}.\n$status\n\n${phrase(c, e.epochDay)}"
        val open = Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val midnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        fun button(label: String, name: String) =
            Notification.Action.Builder(null as Icon?, label, action(c, name, e.epochDay)).build()
        manager.notify(ID, Notification.Builder(c, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF17392C.toInt())
            .setContentTitle("UVault")
            .setContentText(status)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(PendingIntent.getActivity(c, 0, open, FLAGS))
            .addAction(button("YES", YES))
            .addAction(button("NOT YET", NOT_YET))
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(midnight - System.currentTimeMillis())
            .build())
    }

    /** Re-posts after a dismissal or a missed alarm, at most every few hours. */
    fun startRecovery(c: Context) {
        WorkManager.getInstance(c).enqueueUniquePeriodicWork("reminder", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<RecoveryWorker>(3, TimeUnit.HOURS).build())
    }
}

class RecoveryWorker(c: Context, params: WorkerParameters) : CoroutineWorker(c, params) {
    override suspend fun doWork(): Result { Reminders.sync(applicationContext); return Result.success() }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as SavingsApp
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val day = intent.getLongExtra("day", 0)
                val today = LocalDate.now().toEpochDay()
                // A button from an earlier date must never save today's entry.
                if (day == today && !app.restoreBlocked.value) when (intent.action) {
                    YES -> Reminders.today(app)?.let {
                        app.savings.markSaved(it.planId, it.dayNumber, it.scheduledAmount, today, System.currentTimeMillis())
                    }
                    NOT_YET -> app.preferences.setNotYet(day)
                }
                Reminders.sync(app)
            } finally { pending.finish() }
        }
    }
}
