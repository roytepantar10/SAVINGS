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
    Section("Appearance") {
        Spacer(Modifier.height(Space.m))
        Segmented(ThemeMode.entries, prefs.theme, { it.label }, onTheme)
    }
    Section("Reminders") {
        SwitchRow("Daily reminder", prefs.reminderOn, "Reminds you while a plan is active.", rememberReminderToggle(onReminder))
        ReminderOptions(prefs)
    }
    Section("Money") { LedgerRow("Currency", "BDT (৳)") }
    BackupPanel()
    Section("About UVault") {
        Row(Modifier.padding(vertical = Space.m), Arrangement.spacedBy(Space.m)) {
            VaultMark(36.dp, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
            Muted("Version 1.0.1. Offline, no accounts, no ads.", Modifier.weight(1f))
        }
    }
}
