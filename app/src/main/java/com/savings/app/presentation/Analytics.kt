package com.savings.app.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savings.app.core.formatMoney
import com.savings.app.data.toDay
import com.savings.app.database.*
import com.savings.app.designsystem.*
import com.savings.app.domain.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Longest run of saved days in schedule order. */
fun bestStreak(saved: List<Boolean>): Int {
    var run = 0
    return saved.maxOfOrNull { run = if (it) run + 1 else 0; run } ?: 0
}

/** The latest plan, open or closed, with its records. A closed plan is frozen at its closing date. */
private data class PlanData(
    val plan: SavingsPlan, val entries: List<SavingsEntry>, val today: Long, val pauses: List<PauseSpan>,
) {
    fun status(e: SavingsEntry): DayStatus {
        val status = SavingsEngine.statusOf(e.toDay(), plan.closedEpochDay ?: today, plan.pausedFromEpochDay)
        // A plan closed while paused keeps its unmoved dates; those days weren't missed.
        return if (status == DayStatus.MISSED && pauses.any { e.epochDay in it }) DayStatus.UPCOMING else status
    }
    fun count(list: List<SavingsEntry>, s: DayStatus) = list.count { status(it) == s }
}

@Composable
private fun planData(vm: PlanViewModel): PlanData? {
    val history by vm.history.collectAsStateWithLifecycle()
    val today by remember { todayFlow() }.collectAsStateWithLifecycle(LocalDate.now().toEpochDay())
    val plan = history.firstOrNull()?.first ?: return null
    val entries by remember(plan.id) { vm.entriesOf(plan.id) }.collectAsStateWithLifecycle(emptyList())
    val pauses by remember(plan.id) { vm.pausesOf(plan.id) }.collectAsStateWithLifecycle(emptyList())
    return PlanData(plan, entries.filter { it.planId == plan.id }, today, pauses).takeIf { it.entries.isNotEmpty() }
}

private fun monthOf(day: Long) = YearMonth.from(LocalDate.ofEpochDay(day))
private val monthName = DateTimeFormatter.ofPattern("MMMM yyyy")

@Composable
private fun CompactScreen(title: String, eyebrow: String, content: @Composable ColumnScope.() -> Unit) = Screen {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PageHeader(title, eyebrow)
        content()
    }
}

@Composable
private fun Label(text: String) = Text(text, Modifier.padding(top = Space.xs).semantics { heading() },
    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)

@Composable
private fun StatRow(label: String, value: String) =
    Row(Modifier.fillMaxWidth().heightIn(min = 32.dp).semantics(mergeDescendants = true) {},
        Arrangement.spacedBy(Space.m), Alignment.CenterVertically) {
        Muted(label, Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall)
    }

@Composable
private fun MonthPicker(month: YearMonth, onMove: (Int) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    Text(month.format(monthName), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
    IconAction(VaultIcons.Previous, "Previous month", { onMove(-1) })
    IconAction(VaultIcons.Next, "Next month", { onMove(1) })
}

@Composable
private fun NoPlan(title: String, onNewPlan: () -> Unit) = Screen(title) {
    EmptyState("No plan yet", "Create a plan to track progress.") {
        PrimaryButton("Create a plan", onNewPlan, icon = VaultIcons.Plus)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory), onNewPlan: () -> Unit) {
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    var showing by rememberSaveable { mutableStateOf(false) }
    val data = planData(vm) ?: return NoPlan("Calendar", onNewPlan)
    val month = monthOf(data.today).plusMonths(offset.toLong())
    val inMonth = data.entries.filter { monthOf(it.epochDay) == month }
    val byDay = inMonth.associateBy { it.epochDay }
    val done = data.count(inMonth, DayStatus.SAVED)
    CompactScreen("Calendar", data.plan.type.title) {
        Column {
            MonthPicker(month) { offset += it }
            Row { "Mo Tu We Th Fr Sa Su".split(" ").forEach { Box(Modifier.weight(1f), Alignment.Center) {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } } }
            val cells = List<Int?>(month.atDay(1).dayOfWeek.value - 1) { null } + (1..month.lengthOfMonth())
            val fade = remember { Animatable(1f) }
            LaunchedEffect(offset) { fade.snapTo(0.3f); fade.animateTo(1f, tween(180)) }
            Column(Modifier.graphicsLayer { alpha = fade.value }) {
                cells.chunked(7).forEach { week ->
                    Row {
                        repeat(7) { i ->
                            val n = week.getOrNull(i)
                            if (n == null) Spacer(Modifier.weight(1f)) else {
                                val date = month.atDay(n).toEpochDay()
                                val status = byDay[date]?.let { data.status(it) }
                                // The whole cell is the touch target; the status mark inside it is smaller.
                                Box(Modifier.weight(1f).heightIn(min = 44.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .then(if (date == selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary,
                                        MaterialTheme.shapes.medium) else Modifier)
                                    .selectable(date == selected) { selected = date; showing = true }
                                    .semantics(mergeDescendants = true) { stateDescription = status?.label ?: "Not scheduled" },
                                    Alignment.Center) {
                                    Column(Modifier.padding(4.dp).widthIn(max = 40.dp).fillMaxWidth().heightIn(min = 34.dp)
                                        .dayFill(status), Arrangement.Center, Alignment.CenterHorizontally) {
                                        Text("$n", color = dayInk(status), style = MaterialTheme.typography.titleSmall)
                                        // Today is marked with a bar under the number.
                                        if (date == data.today) Box(Modifier.size(12.dp, 2.dp).background(dayInk(status)))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            FlowRow(Modifier.fillMaxWidth().padding(top = Space.s), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(Space.xs)) {
                DayStatus.entries.forEach {
                    Row(Modifier, Arrangement.spacedBy(Space.xs), Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).dayFill(it))
                        Text(it.label, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Hairline()
        Column {
            Label("This month")
            StatRow("Target", formatMoney(inMonth.sumOf { it.scheduledAmount }))
            StatRow("Saved", formatMoney(inMonth.sumOf { it.actualAmount }))
            StatRow("Days saved", "$done of ${inMonth.size} (${if (inMonth.isEmpty()) 0 else done * 100 / inMonth.size}%)")
        }
    }
    val date = selected
    if (showing && date != null) {
        val e = byDay[date]
        val canSave = e != null && data.plan.openSlot != null && SavingsEngine.canSave(e.toDay(), data.today, data.plan.pausedFromEpochDay)
        VaultSheet(formatDay(date), { showing = false }) { close ->
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                if (e == null) Muted("No savings scheduled.") else {
                    StatusLabel(data.status(e))
                    LedgerRow("Day", "${e.dayNumber}")
                    LedgerRow("Scheduled", formatMoney(e.scheduledAmount))
                    LedgerRow("Saved", formatMoney(e.actualAmount))
                    e.completedAt?.let {
                        LedgerRow("Completed", Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)))
                    }
                }
            }
            if (e != null && canSave) PrimaryButton("Mark saved",
                { close { vm.save(data.plan.id, e.dayNumber, e.scheduledAmount) } }, icon = VaultIcons.Check)
            QuietButton("Close", { close {} }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun InsightsScreen(vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory), onNewPlan: () -> Unit) {
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var view by rememberSaveable { mutableStateOf("Week") }
    val data = planData(vm) ?: return NoPlan("Insights", onNewPlan)
    val days = data.entries.map { it.toDay() }
    val sum = SavingsEngine.summarize(days, data.plan.totalTarget, data.plan.closedEpochDay ?: data.today, data.pauses)
    val best = bestStreak(days.map { it.saved })
    val month = monthOf(data.today).plusMonths(offset.toLong())
    val inMonth = data.entries.filter { monthOf(it.epochDay) == month }
    CompactScreen("Insights", "${data.plan.type.title} · ${data.plan.status.label}") {
        Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Muted("Total saved")
            Amount(sum.totalSaved, style = MaterialTheme.typography.displayMedium)
            ProgressLine(if (sum.totalTarget == 0L) 0f else sum.totalSaved.toFloat() / sum.totalTarget,
                MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.surfaceVariant)
            Muted("Target ${formatMoney(sum.totalTarget)}")
        }
        Hairline()
        Column {
            Label("Consistency")
            FigureGrid(listOf("Completion" to "${sum.completionPercent}%", "Current streak" to "${sum.streak}", "Best streak" to "$best"))
            StatRow("Average per saved day",
                formatMoney(if (sum.savedDays == 0) 0 else sum.totalSaved / sum.savedDays))
        }
        Hairline()
        Column {
            val byDay = data.entries.associate { it.epochDay to it.actualAmount }
            val bars = if (view == "Overall") data.entries.groupBy { monthOf(it.epochDay) }.values.map { m -> m.sumOf { it.actualAmount } }
                else (data.today - (if (view == "Week") 6 else 29)..data.today).map { byDay[it] ?: 0L }
            val max = bars.maxOrNull() ?: 0L
            PeriodSelector(view) { view = it }
            Spacer(Modifier.height(Space.s))
            if (max == 0L) Muted("No savings in this period.") else {
                Muted("${if (view == "Overall") "By month" else "By day"} · highest ${formatMoney(max)}")
                Spacer(Modifier.height(Space.s))
                Bars(bars, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.outline,
                    "Saved ${formatMoney(bars.sum())} in this chart", Modifier.height(80.dp))
            }
        }
        Hairline()
        Column {
            MonthPicker(month) { offset += it }
            StatRow("Amount saved", formatMoney(inMonth.sumOf { it.actualAmount }))
            FigureGrid(listOf(
                "Saved" to "${data.count(inMonth, DayStatus.SAVED)}",
                "Pending" to "${data.count(inMonth, DayStatus.PENDING)}",
                "Missed" to "${data.count(inMonth, DayStatus.MISSED)}",
            ))
        }
        Hairline()
        Column {
            Label("Milestones")
            listOf(1, 7, 30, 100, 180).forEach {
                Milestone("$it saved ${if (it == 1) "day" else "days"}", sum.savedDays, it)
            }
            Milestone("Full plan", sum.savedDays, sum.totalDays)
        }
    }
}

@Composable
private fun PeriodSelector(selected: String, onSelect: (String) -> Unit) = Row(
    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant)
        .padding(2.dp).selectableGroup(),
) {
    listOf("Week", "Month", "Overall").forEach {
        val on = it == selected
        Box(Modifier.weight(1f).clip(MaterialTheme.shapes.small)
            .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
            .selectable(on, role = Role.RadioButton) { onSelect(it) }.heightIn(min = 36.dp), Alignment.Center) {
            Text(it, style = MaterialTheme.typography.labelLarge,
                color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Milestone(label: String, savedDays: Int, goal: Int) {
    // Same rule as before: each milestone is reached once saved days meet its goal.
    val reached = savedDays >= goal
    Column(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {
            stateDescription = if (reached) "Reached" else "Not yet reached"
        },
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.s), Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            if (reached) Icon(VaultIcons.Check, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
            Text(if (reached) "Reached" else "$savedDays of $goal", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!reached) ProgressLine(savedDays / goal.toFloat(), MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.surfaceVariant)
    }
}
