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
fun PlanSetupScreen(type: PlanType, onBack: () -> Unit, onCreated: () -> Unit,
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
fun DashboardScreen(onNewPlan: () -> Unit, onDays: () -> Unit, onHistory: () -> Unit,
                    vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory)) = Screen {
    val s by vm.current.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var pending by remember { mutableStateOf<PlanStatus?>(null) }
    val plan = s.plan
    val sum = s.summary

    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        VaultMark(28.dp, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.width(10.dp))
        Text("UVault", Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        plan?.let {
            Tag(it.status.label, if (it.status == PlanStatus.PAUSED) LocalVaultColors.current.pending else MaterialTheme.colorScheme.secondary)
        }
    }
    if (s.loading) { Skeleton(); return@Screen }
    if (plan == null || sum == null) {
        EmptyState("Your vault is empty", "No open savings plan.") {
            PrimaryButton("Create a plan", onNewPlan, icon = VaultIcons.Plus)
            QuietButton("Plan history", onHistory)
        }
        return@Screen
    }
    val paused = plan.status == PlanStatus.PAUSED
    val day = s.todayDay?.takeIf { it.saved || plan.pausedFromEpochDay.let { p -> p == null || it.epochDay < p } }
    var amount by rememberSaveable(plan.id, s.today) { mutableStateOf("") }
    var later by rememberSaveable(plan.id, s.today) { mutableStateOf(false) }

    VaultHero(sum)

    Slip {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Eyebrow(if (day != null) "Today · Day ${day.number}" else "Today")
            if (day != null) Amount(day.scheduled, style = MaterialTheme.typography.displayMedium)
            else Text("—", style = MaterialTheme.typography.displayMedium)
            AnimatedContent(when {
                day?.saved == true -> "Saved ${formatMoney(day.actual)}"
                paused -> "Plan paused"
                day != null -> "Not yet saved"
                s.today < s.days.first().epochDay -> "Starts ${formatDay(s.days.first().epochDay)}"
                else -> "Schedule ended. Save missed days or complete the plan."
            }, label = "status") {
                Row(Modifier, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    if (it.startsWith("Saved")) Icon(VaultIcons.Check, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                    Muted(it)
                }
            }
        }
        if (day != null && !day.saved) {
            Hairline()
            Text("Did you save today?", style = MaterialTheme.typography.titleMedium)
            FigureField("Amount, if different (৳)", amount, { amount = it }, true, prefix = "৳",
                placeholder = formatMoney(day.scheduled).removePrefix("৳"), compact = true)
            var saving by remember(plan.id, day.number) { mutableStateOf(false) }
            LaunchedEffect(error) { if (error != null) saving = false }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.s)) {
                PrimaryButton("Yes", {
                    val value = if (amount.isBlank()) day.scheduled else parseTaka(amount) ?: 0
                    if (!saving) {
                        saving = value > 0
                        vm.save(plan.id, day.number, value)
                    }
                }, Modifier.weight(1f), icon = VaultIcons.Check)
                SecondaryButton("Not yet", { later = true }, Modifier.weight(1f))
            }
            if (later) Muted("Today remains pending. You can mark it later.")
        }
    }
    error?.let { ErrorNote(it) }

    val statuses = s.days.map { SavingsEngine.statusOf(it, s.today, plan.pausedFromEpochDay) }
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column {
            Timeline(plan, s.days, s.today)
            StatStrip(listOf(
                "Done" to "${sum.savedDays}", "Left" to "${sum.remainingDays}",
                "Pending" to "${statuses.count { it == DayStatus.PENDING }}",
                "Missed" to "${statuses.count { it == DayStatus.MISSED }}",
                "Streak" to "${sum.streak}",
            ))
            PlanSummary(plan, s.days)
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), Arrangement.spacedBy(Space.s)) {
                CompactAction(VaultIcons.List, "All days", onDays, Modifier.weight(1f))
                CompactAction(if (paused) VaultIcons.Play else VaultIcons.Pause,
                    if (paused) "Resume plan" else "Pause plan",
                    { if (paused) vm.resume(plan.id) else vm.pause(plan.id) }, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Hairline()
            Row(Modifier.fillMaxWidth().padding(horizontal = Space.s, vertical = Space.xs)) {
                ManageAction(VaultIcons.History, "History", onHistory, Modifier.weight(1f))
                ManageAction(VaultIcons.Plus, "New plan", onNewPlan, Modifier.weight(1f))
                ManageAction(VaultIcons.Check, "Complete", { pending = PlanStatus.COMPLETED }, Modifier.weight(1f))
            }
        }
    }
    // Destructive, so it sits outside the panel, away from the everyday actions.
    TextButton({ pending = PlanStatus.CANCELLED }, Modifier.fillMaxWidth().heightIn(min = Dimens.touch),
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
        Icon(VaultIcons.Close, null, Modifier.size(18.dp))
        Spacer(Modifier.width(Space.s))
        Text("Cancel plan")
    }
    pending?.let { result ->
        Confirm(if (result == PlanStatus.COMPLETED) "Complete this plan?" else "Cancel this plan?",
            "${sum.remainingDays} days unsaved. Closed plans can’t be reopened. They remain in History.",
            if (result == PlanStatus.COMPLETED) "Complete plan" else "Cancel plan",
            { vm.close(plan.id, result) }, { pending = null }, danger = result == PlanStatus.CANCELLED)
    }
}

/** The forest "vault" block: what's in it, how far along, what remains. */
@Composable
private fun VaultHero(sum: Summary) {
    val colors = LocalVaultColors.current
    val largeText = LocalDensity.current.fontScale > 1.15f
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.extraLarge, color = colors.vault, contentColor = colors.onVault) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(Space.gutter)) {
            val stacked = maxWidth < 270.dp || largeText
            val total: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier.semantics(mergeDescendants = true) {}) {
                    Eyebrow("Total saved", colors.vaultAccent)
                    AnimatedContent(sum.totalSaved, label = "total") {
                        Amount(it, style = MaterialTheme.typography.displayMedium)
                    }
                    Text("of ${formatMoney(sum.totalTarget)}", color = colors.onVaultMuted,
                        style = MaterialTheme.typography.bodyMedium)
                    Text("${formatMoney(sum.remaining)} remaining", color = colors.onVault,
                        style = MaterialTheme.typography.titleSmall)
                }
            }
            val dial: @Composable () -> Unit = {
                VaultDial(sum.savedDays / sum.totalDays.toFloat(),
                    "${sum.completionPercent}% of ${sum.totalDays} days completed",
                    Modifier.size(96.dp), colors.vaultAccent, colors.vaultTrack) {
                    Text("${sum.completionPercent}%", style = MaterialTheme.typography.headlineSmall)
                }
            }
            if (stacked) Column(verticalArrangement = Arrangement.spacedBy(Space.m)) { total(Modifier.fillMaxWidth()); dial() }
            else Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.m), Alignment.CenterVertically) {
                total(Modifier.weight(1f)); dial()
            }
        }
    }
}

/** Where today sits in the schedule, with a selectable week around it. */
@Composable
private fun Timeline(plan: com.savings.app.database.SavingsPlan, days: List<ScheduledDay>, today: Long) {
    val from = plan.pausedFromEpochDay
    val first = days.first().epochDay
    val last = days.last().epochDay
    val reached = days.count { it.epochDay <= today && (from == null || it.epochDay < from || it.saved) }
    val remaining = when {
        plan.status == PlanStatus.PAUSED -> "End date shifts on resume"
        today < first -> "Starts in ${dayCount(first - today)}"
        today < last -> "${dayCount(last - today)} remaining"
        today == last -> "Ends today"
        else -> "Schedule ended"
    }
    val byDate = days.associateBy { it.epochDay }
    val centre = today.coerceIn(first, last)
    var selected by rememberSaveable(plan.id, today) { mutableLongStateOf(centre) }
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        FlowHeader("Day $reached of ${days.size}", remaining)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp)) {
            (centre - 3..centre + 3).forEach { date ->
                val status = byDate[date]?.let { SavingsEngine.statusOf(it, today, from) }
                val local = LocalDate.ofEpochDay(date)
                val isToday = date == today
                Column(
                    Modifier.weight(1f).clip(MaterialTheme.shapes.medium)
                        .selectable(date == selected) { selected = date }
                        .padding(vertical = Space.xs)
                        .semantics { contentDescription = "${formatDay(date)}, ${status?.label ?: "Not scheduled"}" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Space.xs),
                ) {
                    Text(local.format(weekday), style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(Modifier.widthIn(max = 36.dp).fillMaxWidth().heightIn(min = 34.dp).dayFill(status), Alignment.Center) {
                        Text("${local.dayOfMonth}", color = dayInk(status), style = MaterialTheme.typography.titleSmall)
                    }
                    Box(Modifier.size(16.dp, 3.dp).background(
                        if (date == selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        MaterialTheme.shapes.extraSmall))
                }
            }
        }
        // Today's figures are already shown above, so only other days need a line.
        if (selected != today) {
            val chosen = byDate[selected]
            Text(if (chosen == null) "${formatDay(selected)} · Not scheduled" else
                "${formatDay(selected)} · ${SavingsEngine.statusOf(chosen, today, from).label} · " +
                    formatMoney(if (chosen.saved) chosen.actual else chosen.scheduled),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Day count and time left on one line; wraps when the text is large. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowHeader(title: String, detail: String) =
    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

@Composable
private fun StatStrip(stats: List<Pair<String, String>>) {
    val columns = if (LocalDensity.current.fontScale > 1.15f || LocalConfiguration.current.screenWidthDp < 360) 3 else 5
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(vertical = Space.s),
        verticalArrangement = Arrangement.spacedBy(Space.s)) {
        stats.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (label, value) ->
                    Column(Modifier.weight(1f).semantics(mergeDescendants = true) {},
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp), maxLines = 1)
                        Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanSummary(plan: com.savings.app.database.SavingsPlan, days: List<ScheduledDay>) {
    val fixed = plan.type == PlanType.FIXED
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth().padding(12.dp).semantics(mergeDescendants = true) {}) {
        Text("Current plan", Modifier.semantics { heading() }, style = MaterialTheme.typography.labelMedium, color = muted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Amount(plan.startAmount, Modifier.alignByBaseline(), MaterialTheme.typography.headlineLarge)
            Text(if (fixed) "a day" else "first day", Modifier.alignByBaseline(),
                style = MaterialTheme.typography.bodyMedium, color = muted)
        }
        Text(if (fixed) plan.type.title else "${plan.type.title}, rises ${formatMoney(plan.dailyIncrease)} a day",
            style = MaterialTheme.typography.bodyMedium)
        Text("${formatDay(days.first().epochDay)} to ${formatDay(days.last().epochDay)}",
            style = MaterialTheme.typography.bodySmall, color = muted)
    }
}

@Composable
private fun CompactAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier) =
    FilledTonalButton(onClick, modifier.heightIn(min = Dimens.touch), shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(horizontal = Space.s)) {
        Icon(icon, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, textAlign = TextAlign.Center)
    }

@Composable
private fun ManageAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier) =
    Column(
        modifier.clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp).padding(vertical = Space.s),
        Arrangement.spacedBy(Space.xs, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }

private val weekday = DateTimeFormatter.ofPattern("EEEEE")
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
