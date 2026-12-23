package com.savings.app.presentation

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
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

private val DayStatus.tint: Color
    @Composable get() {
        val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        return when (this) {
            DayStatus.SAVED -> MaterialTheme.colorScheme.secondary
            DayStatus.PENDING -> if (dark) Color(0xFFE8B268) else Color(0xFF94590C)
            DayStatus.MISSED -> MaterialTheme.colorScheme.error
            DayStatus.UPCOMING -> MaterialTheme.colorScheme.outline
        }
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
private fun MonthPicker(month: YearMonth, onMove: (Int) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    TextButton({ onMove(-1) }, Modifier.semantics { contentDescription = "Previous month" }) { Text("‹") }
    Text(month.format(monthName), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
    TextButton({ onMove(1) }, Modifier.semantics { contentDescription = "Next month" }) { Text("›") }
}

@Composable
private fun Empty(title: String, onNewPlan: () -> Unit) = Screen(title) {
    Muted("Start a savings plan to see your days and progress here.")
    PrimaryButton("Create a plan", onNewPlan)
}

@Composable
fun CalendarScreen(vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory), onNewPlan: () -> Unit) {
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    var showing by rememberSaveable { mutableStateOf(false) }
    val data = planData(vm) ?: return Empty("Calendar", onNewPlan)
    val month = monthOf(data.today).plusMonths(offset.toLong())
    val inMonth = data.entries.filter { monthOf(it.epochDay) == month }
    val byDay = inMonth.associateBy { it.epochDay }
    val done = data.count(inMonth, DayStatus.SAVED)
    Screen("Calendar") {
        Panel {
            Muted("Target ${formatMoney(inMonth.sumOf { it.scheduledAmount })} · Saved ${formatMoney(inMonth.sumOf { it.actualAmount })}")
            Muted("$done of ${inMonth.size} days completed (${if (inMonth.isEmpty()) 0 else done * 100 / inMonth.size}%)")
        }
        MonthPicker(month) { offset += it }
        Row { "Mo Tu We Th Fr Sa Su".split(" ").forEach { Box(Modifier.weight(1f), Alignment.Center) { Muted(it) } } }
        val cells = List<Int?>(month.atDay(1).dayOfWeek.value - 1) { null } + (1..month.lengthOfMonth())
        val fade = remember { Animatable(1f) }
        LaunchedEffect(offset) { fade.snapTo(0.3f); fade.animateTo(1f, tween(180)) }
        Column(Modifier.graphicsLayer { alpha = fade.value }, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        cells.chunked(7).forEach { week ->
            Row {
                repeat(7) { i ->
                    val n = week.getOrNull(i)
                    if (n == null) Spacer(Modifier.weight(1f)) else {
                        val date = month.atDay(n).toEpochDay()
                        val status = byDay[date]?.let { data.status(it) }
                        Column(Modifier.weight(1f).heightIn(min = 48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(if (selected == date) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                            .then(if (date == data.today) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small) else Modifier)
                            .clickable { selected = date; showing = true }
                            .semantics(mergeDescendants = true) { stateDescription = status?.label ?: "Not scheduled" },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$n")
                            status?.let { Box(Modifier.size(8.dp).background(it.tint, androidx.compose.foundation.shape.CircleShape)) }
                        }
                    }
                }
            }
        }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            DayStatus.entries.forEach { Text("● ${it.label}", color = it.tint, style = MaterialTheme.typography.labelSmall) }
        }
    }
    val date = selected
    if (showing && date != null) {
        val e = byDay[date]
        val canSave = e != null && data.plan.openSlot != null && SavingsEngine.canSave(e.toDay(), data.today, data.plan.pausedFromEpochDay)
        AlertDialog({ showing = false }, title = { Text(formatDay(date)) },
            text = {
                Text(if (e == null) "No savings scheduled." else listOfNotNull(
                    "Day ${e.dayNumber} · ${data.status(e).label}", "Scheduled ${formatMoney(e.scheduledAmount)}",
                    "Saved ${formatMoney(e.actualAmount)}",
                    e.completedAt?.let { "Completed " + Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)) },
                ).joinToString("\n"))
            },
            confirmButton = {
                if (e != null && canSave) TextButton({ vm.save(data.plan.id, e.dayNumber, e.scheduledAmount); showing = false }) { Text("Mark saved") }
            },
            dismissButton = { TextButton({ showing = false }) { Text("Close") } })
    }
}

@Composable
fun InsightsScreen(vm: PlanViewModel = viewModel(factory = PlanViewModel.Factory), onNewPlan: () -> Unit) {
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var view by rememberSaveable { mutableStateOf("Week") }
    val data = planData(vm) ?: return Empty("Insights", onNewPlan)
    val days = data.entries.map { it.toDay() }
    val sum = SavingsEngine.summarize(days, data.plan.totalTarget, data.plan.closedEpochDay ?: data.today, data.pauses)
    val best = bestStreak(days.map { it.saved })
    val month = monthOf(data.today).plusMonths(offset.toLong())
    val inMonth = data.entries.filter { monthOf(it.epochDay) == month }
    Screen("Insights") {
        Muted("${data.plan.type.title} · ${data.plan.status.label}")
        Stat("Total saved", formatMoney(sum.totalSaved))
        Panel {
            Text("Target ${formatMoney(sum.totalTarget)}")
            Text("Average per completed day ${formatMoney(if (sum.savedDays == 0) 0 else sum.totalSaved / sum.savedDays)}")
            Text("Completion ${sum.completionPercent}%")
            Text("Streak ${sum.streak} · Best $best")
        }
        Panel {
            MonthPicker(month) { offset += it }
            Text("Saved ${formatMoney(inMonth.sumOf { it.actualAmount })}")
            Muted("${data.count(inMonth, DayStatus.SAVED)} completed · ${data.count(inMonth, DayStatus.PENDING)} pending · ${data.count(inMonth, DayStatus.MISSED)} missed")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            listOf("Week", "Month", "Overall").forEach { FilterChip(view == it, { view = it }, { Text(it) }) }
        }
        val byDay = data.entries.associate { it.epochDay to it.actualAmount }
        val bars = if (view == "Overall") data.entries.groupBy { monthOf(it.epochDay) }.values.map { m -> m.sumOf { it.actualAmount } }
            else (data.today - (if (view == "Week") 6 else 29)..data.today).map { byDay[it] ?: 0L }
        val max = bars.maxOrNull() ?: 0L
        Panel {
            if (max == 0L) Muted("Nothing saved in this period yet.") else {
                Muted("${if (view == "Overall") "By month" else "By day"} · highest ${formatMoney(max)}")
                Row(Modifier.fillMaxWidth().height(120.dp).semantics { contentDescription = "Saved ${formatMoney(bars.sum())} in this chart" },
                    Arrangement.spacedBy(2.dp), Alignment.Bottom) {
                    bars.forEach { Box(Modifier.weight(1f).fillMaxHeight(it / max.toFloat()).background(DayStatus.SAVED.tint)) }
                }
            }
        }
        Panel {
            Text("Milestones", style = MaterialTheme.typography.titleMedium)
            listOf(1, 7, 30, 100, 180).forEach {
                Muted("${if (sum.savedDays >= it) "✓" else "○"} $it saved ${if (it == 1) "day" else "days"}")
            }
            Muted("${if (sum.savedDays == sum.totalDays) "✓" else "○"} Full plan")
        }
    }
}
