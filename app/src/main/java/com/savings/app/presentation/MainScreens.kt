package com.savings.app.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.savings.app.designsystem.*
import com.savings.app.domain.*

@Composable
fun SettingsScreen(prefs: UserPreferences, onTheme: (ThemeMode) -> Unit, onReminder: (Boolean) -> Unit,
                   onColor: (ColorTheme) -> Unit) = Screen("Settings") {
    SettingsGroup("Appearance") {
        Box(Modifier.padding(Space.s)) { Segmented(ThemeMode.entries, prefs.theme, { it.label }, onTheme) }
        ColorThemePicker(prefs.colorTheme, onColor)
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

/** Three colour swatches; each previews that theme's main colour. */
@Composable
private fun ColorThemePicker(selected: ColorTheme, onSelect: (ColorTheme) -> Unit) =
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.s).padding(bottom = Space.s).selectableGroup()) {
        ColorTheme.entries.forEach {
            val on = it == selected
            Column(
                Modifier.weight(1f).clip(MaterialTheme.shapes.medium)
                    .selectable(on, role = Role.RadioButton) { onSelect(it) }.padding(vertical = Space.s),
                Arrangement.spacedBy(Space.xs), Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(32.dp).background(it.swatch, CircleShape), Alignment.Center) {
                    if (on) Icon(VaultIcons.Check, null, Modifier.size(18.dp), tint = Color.White)
                }
                Text(it.label, style = MaterialTheme.typography.labelMedium,
                    color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
