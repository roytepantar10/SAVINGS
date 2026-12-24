package com.savings.app.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.savings.app.SavingsApp
import com.savings.app.core.formatMoney
import com.savings.app.data.*
import com.savings.app.designsystem.*
import com.savings.app.notifications.Reminders
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun BackupPanel(canExport: Boolean = true, onRestored: () -> Unit = {}) {
    val context = LocalContext.current
    val app = context.applicationContext as SavingsApp
    val manager = remember { BackupManager(app) }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<Backup?>(null) }
    val askNotify = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        scope.launch {
            // Same as the Settings switch: a denied permission turns the reminder off.
            if (!granted) app.preferences.setReminder(false)
            Reminders.sync(app)
            onRestored()
        }
    }

    fun run(failure: String, block: suspend () -> Unit) {
        busy = true; message = null
        scope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: IllegalArgumentException) { message = e.message }
            catch (e: Exception) { message = failure }
            finally { busy = false }
        }
    }

    val create = rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
        if (uri != null) run("Export failed. Try another location.") { manager.export(uri); message = "Backup saved." }
    }
    val open = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) run("Couldn’t read that file.") { pending = manager.read(uri) }
    }

    val pick = { open.launch(arrayOf("*/*")) }
    val status: @Composable () -> Unit = {
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = Space.s))
        message?.let { Muted(it, Modifier.padding(top = Space.s)) }
    }
    if (canExport) Column {
        SettingsGroup("Backup and restore") {
            SettingsLink(VaultIcons.Export, "Export backup",
                { create.launch("uvault-backup-${LocalDate.now()}.json") }, enabled = !busy)
            RowRule()
            SettingsLink(VaultIcons.Restore, "Restore from file", pick, enabled = !busy)
        }
        SettingsNote("Backups are not encrypted. Store them privately.")
        status()
    } else Column(Modifier.padding(top = Space.s)) {
        // First run: a compact secondary block that stays below the main action.
        Hairline()
        Spacer(Modifier.height(Space.m))
        Section("Backup and restore") {
            Muted("Restore an existing backup. Backups are not encrypted; keep them private.")
            Spacer(Modifier.height(12.dp))
            SecondaryButton("Restore from file", pick, icon = VaultIcons.Restore, enabled = !busy)
            status()
        }
    }

    pending?.let { b ->
        Confirm("Restore this backup?",
            "Exported ${b.exportedAt.take(10)}\n${b.plans.size} plans, " +
                "${b.entries.count { it.status == com.savings.app.domain.DayStatus.SAVED }} saved days, " +
                "${formatMoney(b.totalSaved)} saved.\n\nThis replaces all current app data. " +
                "To keep it, export it first.",
            "Replace and restore",
            {
                run("Restore failed. Check your data and try again.") {
                    manager.restore(b.copy(prefs = b.prefs.copy(onboarded = true)))
                    message = "Backup restored."
                    if (b.prefs.reminderOn && Build.VERSION.SDK_INT >= 33 &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS) else onRestored()
                }
            },
            { pending = null }, danger = true)
    }
}
