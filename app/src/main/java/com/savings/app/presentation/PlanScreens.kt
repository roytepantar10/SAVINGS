package com.savings.app.presentation

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savings.app.core.*
import com.savings.app.designsystem.*
import com.savings.app.domain.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun formatDay(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

@Composable
fun Confirm(title: String, text: String, action: String, onConfirm: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss, title = { Text(title) }, text = { Text(text) },
    confirmButton = { TextButton({ onDismiss(); onConfirm() }) { Text(action) } },
    dismissButton = { TextButton(onDismiss) { Text("Go back") } },
)

@Composable
private fun NumberField(label: String, value: String, decimal: Boolean, onChange: (String) -> Unit) = OutlinedTextField(
    value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanSetupScreen(type: PlanType, onBack: () -> Unit, onCreated: () -> Unit,
                    vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory)) = Screen(type.title) {
    val current by vm.current.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val today = LocalDate.now().toEpochDay()
    var amount by rememberSaveable { mutableStateOf("") }
    var increment by rememberSaveable { mutableStateOf("") }
    var duration by rememberSaveable { mutableStateOf("30") }
    var custom by rememberSaveable { mutableStateOf(false) }
    var start by rememberSaveable { mutableLongStateOf(today) }
    var picking by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }

    val progressive = type == PlanType.PROGRESSIVE
    val draft = PlanDraft(type, parseTaka(amount) ?: 0, if (progressive) parseTaka(increment) ?: 0 else 0,
        duration.toIntOrNull() ?: 0, start)
    val problem = SavingsEngine.validate(draft, today)
    fun create(replace: Boolean) = vm.create(draft, replace, onCreated)

    NumberField(if (progressive) "Starting amount (৳)" else "Daily amount (৳)", amount, true) { amount = it }
    if (progressive) NumberField("Daily increase (৳)", increment, true) { increment = it }
    Muted("Duration in days")
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        listOf("30", "60", "90", "180", "365").forEach {
            FilterChip(!custom && duration == it, { custom = false; duration = it }, { Text(it) })
        }
        FilterChip(custom, { custom = true }, { Text("Custom") })
    }
    if (custom) NumberField("Number of days", duration, false) { duration = it }
    OutlinedButton({ picking = true }) { Text("Starts ${formatDay(start)}") }

    if (problem == null) Panel {
        Muted("Day 1")
        Text(formatMoney(draft.startAmount), style = MaterialTheme.typography.headlineSmall)
        if (progressive) Muted("Last day: ${formatMoney(SavingsEngine.amountFor(draft, draft.durationDays))}")
        Muted("Total target")
        Text(formatMoney(SavingsEngine.totalTarget(draft)), style = MaterialTheme.typography.headlineSmall)
        Muted("Ends ${formatDay(start + draft.durationDays - 1)}")
    } else if (amount.isNotEmpty()) Muted(problem)
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

    PrimaryButton("Start plan") {
        if (problem != null) vm.error.value = problem
        else if (!current.loading) { if (current.plan != null) confirming = true else create(false) }
    }
    TextButton(onBack) { Text("Choose a different plan") }

    if (picking) {
        val state = rememberDatePickerState(initialSelectedDateMillis = start * 86_400_000)
        DatePickerDialog({ picking = false }, confirmButton = {
            TextButton({ state.selectedDateMillis?.let { start = it / 86_400_000 }; picking = false }) { Text("OK") }
        }) { DatePicker(state) }
    }
    if (confirming) Confirm("Replace your current plan?",
        "Your current plan will be cancelled. Its records and savings stay in History.",
        "Cancel it and start new", { create(true) }, { confirming = false })
}

@Composable
fun DashboardScreen(onNewPlan: () -> Unit, onDays: () -> Unit, onHistory: () -> Unit,
                    vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory)) = Screen("Today") {
    val s by vm.current.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var pending by remember { mutableStateOf<PlanStatus?>(null) }
    val plan = s.plan
    val sum = s.summary
    if (s.loading) return@Screen
    if (plan == null || sum == null) {
        Panel { Muted("You don’t have an open savings plan.") }
        PrimaryButton("Create a plan", onNewPlan)
        TextButton(onHistory) { Text("Plan history") }
        return@Screen
    }
    val paused = plan.status == PlanStatus.PAUSED
    val day = s.todayDay?.takeIf { it.saved || plan.pausedFromEpochDay.let { p -> p == null || it.epochDay < p } }
    var amount by rememberSaveable(plan.id, s.today) { mutableStateOf("") }
    var later by rememberSaveable(plan.id, s.today) { mutableStateOf(false) }

    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
        Column(Modifier.padding(Space.l)) {
            Text("Today’s saving target")
            Text(day?.let { formatMoney(it.scheduled) } ?: "—", style = MaterialTheme.typography.displayLarge)
            AnimatedContent(when {
                day?.saved == true -> "✓ Saved ${formatMoney(day.actual)}"
                paused -> "Plan paused"
                day != null -> "Day ${day.number} · Not yet saved"
                s.today < s.days.first().epochDay -> "Starts ${formatDay(s.days.first().epochDay)}"
                else -> "Schedule ended. Catch up on missed days or complete the plan."
            }, label = "status") { Text(it) }
        }
    }
    if (day != null && !day.saved) {
        Text("Did you save today?", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(amount, { amount = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Amount, if different (৳)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        var saving by remember(plan.id, day.number) { mutableStateOf(false) }
        LaunchedEffect(error) { if (error != null) saving = false }
        PrimaryButton("Yes") {
            val value = if (amount.isBlank()) day.scheduled else parseTaka(amount) ?: 0
            if (!saving) {
                saving = value > 0
                vm.save(plan.id, day.number, value)
            }
        }
        OutlinedButton({ later = true }, Modifier.fillMaxWidth()) { Text("Not yet") }
        if (later) Muted("No problem. Today stays pending and you can mark it later.")
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

    Panel {
        Muted("Total saved")
        AnimatedContent(sum.totalSaved, label = "total") {
            Text(formatMoney(it), style = MaterialTheme.typography.displaySmall)
        }
        Progress(androidx.compose.animation.core.animateFloatAsState(sum.savedDays / sum.totalDays.toFloat(), label = "progress").value)
        Muted("${sum.completionPercent}% of your ${sum.totalDays} days completed")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        Stat("Total target", formatMoney(sum.totalTarget), Modifier.weight(1f))
        Stat("Remaining", formatMoney(sum.remaining), Modifier.weight(1f))
    }
    Stat("Current plan", plan.type.title)
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        Stat("Done", "${sum.savedDays}", Modifier.weight(1f))
        Stat("Left", "${sum.remainingDays}", Modifier.weight(1f))
        Stat("Streak", "${sum.streak}", Modifier.weight(1f))
    }
    val statuses = s.days.map { SavingsEngine.statusOf(it, s.today, plan.pausedFromEpochDay) }
    Panel {
        Muted("${statuses.count { it == DayStatus.PENDING }} pending · ${statuses.count { it == DayStatus.MISSED }} missed · Best streak ${bestStreak(s.days.map { it.saved })}")
        Muted("${formatDay(s.days.first().epochDay)} to ${formatDay(s.days.last().epochDay)} · ${plan.durationDays} days")
        Muted(if (plan.type == PlanType.FIXED) "${formatMoney(plan.startAmount)} a day"
            else "Starts at ${formatMoney(plan.startAmount)}, rises ${formatMoney(plan.dailyIncrease)} a day")
    }
    PrimaryButton("All days", onDays)
    OutlinedButton({ if (paused) vm.resume(plan.id) else vm.pause(plan.id) }, Modifier.fillMaxWidth()) {
        Text(if (paused) "Resume plan" else "Pause plan")
    }
    Row {
        TextButton({ pending = PlanStatus.COMPLETED }) { Text("Complete") }
        TextButton({ pending = PlanStatus.CANCELLED }) { Text("Cancel plan") }
    }
    Row {
        TextButton(onHistory) { Text("History") }
        TextButton(onNewPlan) { Text("New plan") }
    }
    pending?.let { result ->
        Confirm(if (result == PlanStatus.COMPLETED) "Complete this plan?" else "Cancel this plan?",
            "${sum.remainingDays} days are unsaved. A closed plan can’t be reopened; it stays in History.",
            if (result == PlanStatus.COMPLETED) "Complete plan" else "Cancel plan",
            { vm.close(plan.id, result) }, { pending = null })
    }
}

@Composable
fun DaysScreen(vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory)) {
    val s by vm.current.collectAsStateWithLifecycle()
    var chosen by remember { mutableStateOf<ScheduledDay?>(null) }
    val plan = s.plan
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        item { Text("All days", style = MaterialTheme.typography.headlineMedium) }
        if (plan != null) items(s.days, key = { it.number }) { day ->
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Day ${day.number} · ${formatMoney(if (day.saved) day.actual else day.scheduled)}")
                        Muted("${formatDay(day.epochDay)} · ${SavingsEngine.statusOf(day, s.today, plan.pausedFromEpochDay).label}")
                    }
                    if (SavingsEngine.canSave(day, s.today, plan.pausedFromEpochDay))
                        TextButton({ chosen = day }) { Text("Mark saved") }
                }
            }
        }
    }
    val day = chosen
    if (day != null && plan != null) Confirm("Mark day ${day.number} saved?",
        "This records ${formatMoney(day.scheduled)} for ${formatDay(day.epochDay)}.",
        "Mark saved", { vm.save(plan.id, day.number, day.scheduled) }, { chosen = null })
}

@Composable
fun HistoryScreen(vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory)) = Screen("Plan history") {
    val all by vm.history.collectAsStateWithLifecycle()
    val past = all.filter { it.first.openSlot == null }
    if (past.isEmpty()) Muted("Completed and cancelled plans will appear here.")
    var open by remember { mutableStateOf<Long?>(null) }
    open?.let { id ->
        val list by remember(id) { vm.entriesOf(id) }.collectAsStateWithLifecycle(emptyList())
        AlertDialog({ open = null }, confirmButton = { TextButton({ open = null }) { Text("Close") } },
            title = { Text("Savings history") },
            text = {
                LazyColumn { items(list, key = { it.dayNumber }) {
                    Text("${formatDay(it.epochDay)} · " + if (it.status == DayStatus.SAVED) "Saved ${formatMoney(it.actualAmount)}" else "Not saved")
                } }
            })
    }
    past.forEach { (plan, saved) ->
        key(plan.id) {
            val end by remember(plan.id) { vm.endDay(plan.id) }.collectAsStateWithLifecycle(null)
            Panel {
                Text("${plan.type.title} · ${plan.status.label}", style = MaterialTheme.typography.titleMedium)
                Muted("${formatDay(plan.startEpochDay)} to ${formatDay(end ?: (plan.startEpochDay + plan.durationDays - 1))}")
                Muted("Saved ${formatMoney(saved)} of ${formatMoney(plan.totalTarget)}")
                TextButton({ open = plan.id }) { Text("View days") }
            }
        }
    }
}
