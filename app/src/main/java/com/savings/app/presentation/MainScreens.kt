package com.savings.app.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.savings.app.designsystem.*
import com.savings.app.domain.*

@Composable
fun SettingsScreen(prefs: UserPreferences, onTheme: (ThemeMode) -> Unit, onReminder: (Boolean) -> Unit) = Screen("Settings") {
    SettingsGroup("Appearance") {
        Box(Modifier.padding(Space.s)) { Segmented(ThemeMode.entries, prefs.theme, { it.label }, onTheme) }
    }
    val toggle = rememberReminderToggle(onReminder)
    Column {
        SettingsGroup("Reminders") {
            SettingsSwitch(VaultIcons.Bell, "Daily reminder", prefs.reminderOn, toggle)
            ReminderOptions(prefs)
        }
        SettingsNote("Sent while a plan is active. Battery saving or force stop can delay reminders.")
    }
    SettingsGroup("Money") { SettingsRow(VaultIcons.Taka, "Currency", value = "BDT (৳)") }
    BackupPanel()
    SettingsGroup("About UVault") {
        SettingsRow(VaultIcons.Info, "Version", value = "1.1.0")
    }
    SettingsNote("Offline, no accounts, no ads.")
}
