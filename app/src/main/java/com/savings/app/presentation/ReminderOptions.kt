package com.savings.app.presentation

import android.Manifest
import android.app.AlarmManager
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.savings.app.SavingsApp
import com.savings.app.designsystem.*
import com.savings.app.domain.UserPreferences
import kotlinx.coroutines.launch

/** Turns the reminder on or off, asking for notification permission on Android 13+. */
@Composable
fun rememberReminderToggle(save: (Boolean) -> Unit): (Boolean) -> Unit {
    val ask = rememberLauncherForActivityResult(RequestPermission()) { save(it) }
    return { on -> if (on && Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else save(on) }
}

@Composable
fun ReminderOptions(prefs: UserPreferences) {
    val context = LocalContext.current
    val store = (context.applicationContext as SavingsApp).preferences
    val scope = rememberCoroutineScope()
    Panel {
        TextButton({
            TimePickerDialog(context, { _, h, m -> scope.launch { store.setTime(h, m) } },
                prefs.reminderHour, prefs.reminderMinute, true).show()
        }) { Text("Reminder time: %02d:%02d".format(prefs.reminderHour, prefs.reminderMinute)) }
        listOf("Notification sound" to prefs.sound, "Vibration" to prefs.vibrate).forEachIndexed { i, (label, on) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f))
                Switch(on, { v -> scope.launch { if (i == 0) store.setSound(v) else store.setVibrate(v) } })
            }
        }
        if (Build.VERSION.SDK_INT >= 31 && !context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()) {
            TextButton({
                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + context.packageName)))
            }) { Text("Allow on-time reminders") }
        }
        Muted("Battery saving or force stop can delay reminders.")
    }
}
