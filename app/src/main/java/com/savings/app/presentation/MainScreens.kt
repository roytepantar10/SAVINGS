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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savings.app.designsystem.*
import com.savings.app.domain.*

@Composable
fun SettingsScreen(prefs: UserPreferences, onTheme: (ThemeMode) -> Unit, onReminder: (Boolean) -> Unit,
                   onColor: (ColorTheme) -> Unit, onFont: (AppFont) -> Unit,
                   onPlan: () -> Unit, onHistory: () -> Unit,
                   vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory)) = Screen("Settings") {
    val current by vm.current.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    var showDeveloper by rememberSaveable { mutableStateOf(false) }
    if (showDeveloper) DeveloperSheet { showDeveloper = false }
    SettingsGroup("Plan") {
        if (current.plan != null) {
            SettingsLink(VaultIcons.List, "Manage plan", onPlan)
            RowRule()
        }
        SettingsLink(VaultIcons.History, "Plan history", onHistory)
    }
    SettingsGroup("Appearance") {
        Box(Modifier.padding(Space.s)) { Segmented(ThemeMode.entries, prefs.theme, { it.label }, onTheme) }
        ColorThemePicker(prefs.colorTheme, onColor)
        RowRule()
        SettingsRow(VaultIcons.Font, "Font")
        Box(Modifier.padding(horizontal = Space.s).padding(bottom = Space.s)) {
            Segmented(AppFont.entries, prefs.font, { it.label }, onFont)
        }
    }
    val toggle = rememberReminderToggle(onReminder)
    Column {
        SettingsGroup("Reminders") {
            SettingsSwitch(VaultIcons.Bell, "Daily reminder", prefs.reminderOn, toggle)
            ReminderOptions(prefs)
        }
        SettingsNote("Sent while a plan is active. Battery saving or force stop can delay reminders.")
    }
    BackupPanel()
    SettingsGroup("Also from the developer") {
        // Ignore the tap if the phone has no browser.
        SettingsLink(VaultIcons.Globe, "Visit ECHO", { runCatching { uri.openUri("https://echobytepu.bond") } },
            value = "echobytepu.bond")
    }
    SettingsGroup("About UVault") {
        SettingsRow(VaultIcons.Info, "Version", value = "1.2.0")
        RowRule()
        SettingsLink(VaultIcons.Person, "Developer", { showDeveloper = true })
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

@Composable
private fun DeveloperSheet(onDismiss: () -> Unit) = VaultSheet("Developer", onDismiss) {
    val uri = LocalUriHandler.current
    // Ignore the tap if the phone has no app that can open the link.
    fun open(link: String) { runCatching { uri.openUri(link) } }
    Text("Tepantar & Claude", style = MaterialTheme.typography.displaySmall)
    Muted("UVault is a simple, offline savings tracker that helps you build a daily saving habit, one day at a time.")
    Column {
        Hairline()
        ActionRow(VaultIcons.Instagram, "Instagram", { open("https://www.instagram.com/__tepu__") }, detail = "@__tepu__")
        Hairline()
        ActionRow(VaultIcons.Mail, "Email", { open("mailto:roytepantar@gmail.com") }, detail = "roytepantar@gmail.com")
    }
}
