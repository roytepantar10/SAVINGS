package com.savings.app.presentation

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.runtime.saveable.rememberSaveable
import com.savings.app.notifications.Reminders
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

/** The reminder starts on, so Android 13+ must be asked for notification permission once. */
@Composable
fun AskReminderPermission(reminderOn: Boolean, save: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var asked by rememberSaveable { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        if (!granted) save(false) else scope.launch { Reminders.sync(context.applicationContext) }
    }
    LaunchedEffect(reminderOn) {
        if (reminderOn && !asked && Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            asked = true
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderOptions(prefs: UserPreferences) {
    val context = LocalContext.current
    val store = (context.applicationContext as SavingsApp).preferences
    val scope = rememberCoroutineScope()
    var picking by remember { mutableStateOf(false) }
    Column {
        RowRule()
        SettingsLink(VaultIcons.Clock, "Reminder time", { picking = true },
            value = "%02d:%02d".format(prefs.reminderHour, prefs.reminderMinute))
        RowRule()
        SettingsSwitch(VaultIcons.Sound, "Notification sound", prefs.sound) { scope.launch { store.setSound(it) } }
        RowRule()
        SettingsSwitch(VaultIcons.Vibrate, "Vibration", prefs.vibrate) { scope.launch { store.setVibrate(it) } }
        if (Build.VERSION.SDK_INT >= 31 && !context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()) {
            RowRule()
            SettingsLink(VaultIcons.Clock, "Allow on-time reminders", {
                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + context.packageName)))
            })
        }
    }
    if (picking) {
        val time = rememberTimePickerState(prefs.reminderHour, prefs.reminderMinute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text("Reminder time") },
            text = { TimeInput(time) },
            confirmButton = {
                TextButton({ picking = false; scope.launch { store.setTime(time.hour, time.minute) } }) { Text("OK") }
            },
            dismissButton = { TextButton({ picking = false }) { Text("Cancel") } },
        )
    }
}

