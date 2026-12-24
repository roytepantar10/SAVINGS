package com.savings.app.presentation

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlanSetupScreen(type: PlanType, firstRun: Boolean, onBack: () -> Unit, onCreated: () -> Unit,
                    vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory)) = Screen(type.title, "New plan", onBack) {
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

    if (firstRun) SetupSteps(3)
    FigureField(if (progressive) "Starting amount (৳)" else "Daily amount (৳)", amount, { amount = it }, true, prefix = "৳")
    if (progressive) FigureField("Daily increase (৳)", increment, { increment = it }, true, prefix = "৳")

    Section("Duration in days") {
        FlowRow(Modifier.padding(top = Space.m), Arrangement.spacedBy(Space.s), Arrangement.spacedBy(Space.s)) {
            listOf("30", "60", "90", "180", "365").forEach {
                Choice(it, !custom && duration == it) { custom = false; duration = it }
            }
            Choice("Custom", custom) { custom = true }
        }
        if (custom) Box(Modifier.padding(top = Space.m)) {
            FigureField("Number of days", duration, { duration = it }, false)
        }
    }
    SecondaryButton("Starts ${formatDay(start)}", { picking = true }, icon = VaultIcons.Calendar)

    if (problem == null) Section("Your plan") {
        LedgerRow("Day 1", formatMoney(draft.startAmount))
        if (progressive) LedgerRow("Last day", formatMoney(SavingsEngine.amountFor(draft, draft.durationDays)))
        LedgerRow("Ends", formatDay(start + draft.durationDays - 1))
        Column(Modifier.padding(top = Space.m).semantics(mergeDescendants = true) {}) {
            Muted("Total target")
            Amount(SavingsEngine.totalTarget(draft), style = MaterialTheme.typography.displayMedium)
        }
    } else if (amount.isNotEmpty()) Muted(problem)
    error?.let { ErrorNote(it) }

    Column {
        PrimaryButton("Start plan", {
            if (problem != null) vm.error.value = problem
            else if (!current.loading) { if (current.plan != null) confirming = true else create(false) }
        })
        QuietButton("Choose a different plan", onBack, Modifier.fillMaxWidth())
    }

    if (picking) {
        val state = rememberDatePickerState(initialSelectedDateMillis = start * 86_400_000)
        DatePickerDialog({ picking = false }, confirmButton = {
            TextButton({ state.selectedDateMillis?.let { start = it / 86_400_000 }; picking = false }) { Text("OK") }
        }) { DatePicker(state) }
    }
    if (confirming) Confirm("Replace your current plan?",
        "This cancels your current plan. Records and savings remain in History.",
        "Cancel and start new", { create(true) }, { confirming = false }, danger = true)
}

@Composable
fun DashboardScreen(
    goal: GoalType?, goalName: String, onGoal: () -> Unit, onNewPlan: () -> Unit,
    onPlan: () -> Unit, onDays: () -> Unit, onHistory: () -> Unit,
    vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory),
) = Screen {
    val s by vm.current.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val plan = s.plan
    val sum = s.summary

    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        VaultMark(28.dp, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.width(10.dp))
        Text("UVault", Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        if (plan?.status == PlanStatus.PAUSED) Tag(plan.status.label, LocalVaultColors.current.pending)
    }
    if (s.loading) { Skeleton(); return@Screen }
    if (plan == null || sum == null) {
        EmptyState("Your vault is empty",
            if (goal == null) "No open savings plan." else "Goal: ${goal.emoji} ${goalLabel(goal, goalName)}") {
            PrimaryButton("Create a plan", onNewPlan, icon = VaultIcons.Plus)
            if (goal != null) QuietButton("Change goal", onGoal)
            QuietButton("Plan history", onHistory)
        }
        return@Screen
    }
    val paused = plan.status == PlanStatus.PAUSED
    val day = s.todayDay?.takeIf { it.saved || plan.pausedFromEpochDay.let { p -> p == null || it.epochDay < p } }
    val ended = s.today > s.days.last().epochDay
    var amount by rememberSaveable(plan.id, s.today) { mutableStateOf("") }
    var custom by rememberSaveable(plan.id, s.today) { mutableStateOf(false) }

    GoalHero(goal, goalName, sum, onGoal)

    Slip {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Muted(if (day != null) "Today, day ${day.number} of ${sum.totalDays}" else "Today")
            if (day != null) Amount(if (day.saved) day.actual else day.scheduled, style = MaterialTheme.typography.displayMedium)
            val note = when {
                day?.saved == true -> "Saved today"
                paused -> "Plan paused"
                day != null -> null
                s.today < s.days.first().epochDay -> "Starts ${formatDay(s.days.first().epochDay)}"
                else -> "Schedule ended. Save missed days or complete the plan."
            }
            note?.let { Muted(it) }
        }
        if (paused) PrimaryButton("Resume plan", { vm.resume(plan.id) }, icon = VaultIcons.Play)
        else if (ended) PrimaryButton("See all days", onDays, icon = VaultIcons.List)
        else if (day != null && !day.saved) {
            if (custom) FigureField("Amount saved (৳)", amount, { amount = it }, true, prefix = "৳",
                placeholder = formatMoney(day.scheduled).removePrefix("৳"), compact = true)
            var saving by remember(plan.id, day.number) { mutableStateOf(false) }
            LaunchedEffect(error) { if (error != null) saving = false }
            val value = if (!custom || amount.isBlank()) day.scheduled else parseTaka(amount) ?: 0
            PrimaryButton(if (value > 0) "Save ${formatMoney(value)}" else "Save", {
                if (!saving) {
                    saving = value > 0
                    vm.save(plan.id, day.number, value)
                }
            }, icon = VaultIcons.Check)
            if (!custom) QuietButton("Different amount", { custom = true }, Modifier.fillMaxWidth())
        }
    }
    error?.let { ErrorNote(it) }

    Column {
        Hairline()
        ActionRow(VaultIcons.List, "Manage plan", onPlan)
        Hairline()
    }
}

fun goalLabel(goal: GoalType, name: String): String =
    if (goal == GoalType.OTHER) name.ifBlank { "My goal" } else goal.title

/** The goal and how close it is. Tapping the goal name changes it. */
@Composable
private fun GoalHero(goal: GoalType?, goalName: String, sum: Summary, onGoal: () -> Unit) {
    val colors = LocalVaultColors.current
    val fraction = if (sum.totalTarget == 0L) 0f else (sum.totalSaved.toFloat() / sum.totalTarget).coerceIn(0f, 1f)
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.extraLarge, color = colors.vault, contentColor = colors.onVault) {
        Column(
            Modifier.savingsTide(fraction, sum.totalSaved, colors.vaultAccent).padding(Space.gutter),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                    .clickable(onClickLabel = "Change goal", role = Role.Button, onClick = onGoal)
                    .heightIn(min = Dimens.touch),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                FloatingEmoji(goal?.emoji ?: "🎯")
                Text(if (goal == null) "Set your goal" else goalLabel(goal, goalName), Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall)
                Icon(VaultIcons.Next, null, Modifier.size(16.dp), tint = colors.onVaultMuted)
            }
            Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Space.s)) {
                Amount(sum.totalSaved, style = MaterialTheme.typography.displayMedium)
                ProgressLine(fraction, colors.vaultAccent, colors.vaultTrack)
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.s)) {
                    Text("of ${formatMoney(sum.totalTarget)}", Modifier.weight(1f), color = colors.onVaultMuted,
                        style = MaterialTheme.typography.bodyMedium)
                    Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

/** Plan details and every plan action, kept off the dashboard. */
@Composable
fun ManagePlanScreen(
    onBack: () -> Unit, onDays: () -> Unit, onHistory: () -> Unit, onNewPlan: () -> Unit,
    vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory),
) = Screen("Manage plan", onBack = onBack) {
    val s by vm.current.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var pending by remember { mutableStateOf<PlanStatus?>(null) }
    LaunchedEffect(s.loading, s.plan) { if (!s.loading && s.plan == null) onBack() }
    val plan = s.plan ?: return@Screen
    val sum = s.summary ?: return@Screen
    val paused = plan.status == PlanStatus.PAUSED

    Panel { PlanSummary(plan, s.days) }
    error?.let { ErrorNote(it) }
    Column {
        ActionRow(VaultIcons.List, "All days", onDays)
        Hairline()
        ActionRow(if (paused) VaultIcons.Play else VaultIcons.Pause, if (paused) "Resume plan" else "Pause plan",
            { if (paused) vm.resume(plan.id) else vm.pause(plan.id) })
        Hairline()
        ActionRow(VaultIcons.History, "Plan history", onHistory)
        Hairline()
        ActionRow(VaultIcons.Plus, "New plan", onNewPlan)
        Hairline()
        ActionRow(VaultIcons.Check, "Complete plan", { pending = PlanStatus.COMPLETED })
        Hairline()
        ActionRow(VaultIcons.Close, "Cancel plan", { pending = PlanStatus.CANCELLED }, danger = true)
    }
    pending?.let { result ->
        Confirm(if (result == PlanStatus.COMPLETED) "Complete this plan?" else "Cancel this plan?",
            "${sum.remainingDays} days unsaved. Closed plans can’t be reopened. They remain in History.",
            if (result == PlanStatus.COMPLETED) "Complete plan" else "Cancel plan",
            { vm.close(plan.id, result) }, { pending = null }, danger = result == PlanStatus.CANCELLED)
    }
}

@Composable
private fun Panel(content: @Composable () -> Unit) =
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, content = content)

@Composable
private fun PlanSummary(plan: com.savings.app.database.SavingsPlan, days: List<ScheduledDay>) {
    val fixed = plan.type == PlanType.FIXED
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth().padding(Space.m).semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Amount(plan.startAmount, Modifier.alignByBaseline(), MaterialTheme.typography.displaySmall)
            Text(if (fixed) "a day" else "first day", Modifier.alignByBaseline(),
                style = MaterialTheme.typography.bodyMedium, color = muted)
        }
        Text("${plan.type.title}, ${dayCount(days.size.toLong())}" +
            if (fixed) "" else ", +${formatMoney(plan.dailyIncrease)} daily",
            style = MaterialTheme.typography.bodySmall, color = muted)
        Text("${formatDay(days.first().epochDay)} to ${formatDay(days.last().epochDay)}",
            style = MaterialTheme.typography.bodySmall, color = muted)
    }
}

private fun dayCount(n: Long) = if (n == 1L) "1 day" else "$n days"

@Composable
fun DaysScreen(onBack: () -> Unit, vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory)) {
    val s by vm.current.collectAsStateWithLifecycle()
    var chosen by remember { mutableStateOf<ScheduledDay?>(null) }
    val plan = s.plan
    Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
        LazyColumn(Modifier.widthIn(max = Dimens.maxWidth).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Space.gutter, vertical = Space.m)) {
            item { PageHeader("All days", plan?.type?.title, onBack); Spacer(Modifier.height(Space.m)); Hairline() }
            if (plan != null) items(s.days, key = { it.number }) { day ->
                val status = SavingsEngine.statusOf(day, s.today, plan.pausedFromEpochDay)
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp).semantics(mergeDescendants = true) {},
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Text("${day.number}", Modifier.widthIn(min = 36.dp), style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(Modifier.weight(1f)) {
                        Amount(if (day.saved) day.actual else day.scheduled, style = MaterialTheme.typography.titleLarge)
                        Muted(formatDay(day.epochDay))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        StatusLabel(status)
                        if (SavingsEngine.canSave(day, s.today, plan.pausedFromEpochDay))
                            QuietButton("Mark saved", { chosen = day })
                    }
                }
                Hairline()
            }
        }
    }
    val day = chosen
    if (day != null && plan != null) Confirm("Mark day ${day.number} saved?",
        "This records ${formatMoney(day.scheduled)} for ${formatDay(day.epochDay)}.",
        "Mark saved", { vm.save(plan.id, day.number, day.scheduled) }, { chosen = null })
}

@Composable
fun HistoryScreen(onBack: () -> Unit, vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory)) =
    Screen("Plan history", "Archive", onBack) {
        val all by vm.history.collectAsStateWithLifecycle()
        val past = all.filter { it.first.openSlot == null }
        if (past.isEmpty()) EmptyState("Nothing archived yet", "Completed and cancelled plans appear here.") {}
        var open by remember { mutableStateOf<Long?>(null) }
        open?.let { id ->
            val list by remember(id) { vm.entriesOf(id) }.collectAsStateWithLifecycle(emptyList())
            VaultSheet("Savings history", { open = null }) { close ->
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(list, key = { it.dayNumber }) {
                        Column {
                            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp).semantics(mergeDescendants = true) {}) {
                                Muted(formatDay(it.epochDay), Modifier.weight(1f))
                                Text(if (it.status == DayStatus.SAVED) "Saved ${formatMoney(it.actualAmount)}" else "Not saved",
                                    style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
                            }
                        }
                    }
                }
                QuietButton("Close", { close {} }, Modifier.fillMaxWidth())
            }
        }
        if (past.isNotEmpty()) Column {
            Hairline()
            past.forEach { (plan, saved) ->
                key(plan.id) {
                    val end by remember(plan.id) { vm.endDay(plan.id) }.collectAsStateWithLifecycle(null)
                    Column(Modifier.padding(top = Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        Tag(plan.status.label, if (plan.status == PlanStatus.COMPLETED) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(plan.type.title, style = MaterialTheme.typography.titleLarge)
                        Muted("${formatDay(plan.startEpochDay)} to ${formatDay(end ?: (plan.startEpochDay + plan.durationDays - 1))}")
                        ProgressLine(if (plan.totalTarget == 0L) 0f else saved.toFloat() / plan.totalTarget,
                            MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.surfaceVariant)
                        Muted("Saved ${formatMoney(saved)} of ${formatMoney(plan.totalTarget)}")
                        QuietButton("View days", { open = plan.id })
                        Hairline()
                    }
                }
            }
        }
    }
