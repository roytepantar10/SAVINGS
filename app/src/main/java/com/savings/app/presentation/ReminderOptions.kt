package com.savings.app.presentation

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderOptions(prefs: UserPreferences) {
    val context = LocalContext.current
    val store = (context.applicationContext as SavingsApp).preferences
    val scope = rememberCoroutineScope()
    var picking by remember { mutableStateOf(false) }
    Column {
        ActionRow(VaultIcons.Clock, "Reminder time: %02d:%02d".format(prefs.reminderHour, prefs.reminderMinute), { picking = true })
        SwitchRow("Notification sound", prefs.sound) { scope.launch { store.setSound(it) } }
        SwitchRow("Vibration", prefs.vibrate) { scope.launch { store.setVibrate(it) } }
        if (Build.VERSION.SDK_INT >= 31 && !context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()) {
            ActionRow(VaultIcons.Clock, "Allow on-time reminders", {
                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + context.packageName)))
            })
        }
        Muted("Battery saving or force stop can delay reminders.", Modifier.padding(top = 12.dp))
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

/** A whole-row toggle with its rule. */
@Composable
fun SwitchRow(label: String, on: Boolean, detail: String? = null, onChange: (Boolean) -> Unit) = Column {
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 60.dp).padding(vertical = Space.s),
        Arrangement.spacedBy(Space.m), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            detail?.let { Muted(it) }
        }
        Switch(on, onCheckedChange = null)
    }
    Hairline()
}
