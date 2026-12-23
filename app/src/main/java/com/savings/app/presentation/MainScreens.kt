package com.savings.app.presentation

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savings.app.core.formatMoney
import com.savings.app.designsystem.*
import com.savings.app.domain.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SettingsScreen(prefs: UserPreferences, onTheme: (ThemeMode) -> Unit, onReminder: (Boolean) -> Unit) = Screen("Settings") {
    Panel {
        Text("Appearance", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            ThemeMode.entries.forEach { FilterChip(prefs.theme == it, { onTheme(it) }, { Text(it.label) }) }
        }
    }
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Daily reminder", style = MaterialTheme.typography.titleMedium)
                Muted("Reminds you while a plan is active.")
            }
            Switch(prefs.reminderOn, rememberReminderToggle(onReminder))
        }
    }
    ReminderOptions(prefs)
    Stat("Currency", "BDT (৳)")
    BackupPanel()
    Panel { Text("About SAVINGS"); Muted("Version 1.0.0. Offline, no accounts, no ads.") }
}
