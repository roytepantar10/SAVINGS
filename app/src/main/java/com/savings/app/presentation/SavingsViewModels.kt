package com.savings.app.presentation

import androidx.lifecycle.*
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.*
import com.savings.app.SavingsApp
import com.savings.app.data.*
import com.savings.app.database.*
import com.savings.app.domain.*
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/** Local date, re-checked so midnight and timezone changes are picked up. */
fun todayFlow(): Flow<Long> = flow {
    while (true) { emit(LocalDate.now().toEpochDay()); delay(15_000) }
}.distinctUntilChanged()

data class CurrentPlan(
    val loading: Boolean = false, val plan: SavingsPlan? = null,
    val days: List<ScheduledDay> = emptyList(), val today: Long = LocalDate.now().toEpochDay(),
    val pauses: List<PauseSpan> = emptyList(),
) {
    val summary get() = plan?.let { SavingsEngine.summarize(days, it.totalTarget, today, pauses) }
    val todayDay get() = days.firstOrNull { it.epochDay == today }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PlanViewModel(private val repo: RoomSavingsRepository) : ViewModel() {
    val current: StateFlow<CurrentPlan> = repo.openPlan().flatMapLatest { plan ->
        if (plan == null) flowOf(CurrentPlan())
        else combine(repo.entries(plan.id), repo.pauses(plan.id), todayFlow()) { entries, pauses, today ->
            CurrentPlan(false, plan, entries.map { it.toDay() }, today, pauses)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CurrentPlan(loading = true))

    val history: StateFlow<List<Pair<SavingsPlan, Long>>> = combine(repo.plans(), repo.savedTotals()) { plans, totals ->
        val saved = totals.associate { it.planId to it.saved }
        plans.map { it to (saved[it.id] ?: 0L) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** End date of each listed plan, including pause shifts. */
    fun endDay(planId: Long): Flow<Long?> = repo.entries(planId).map { list -> list.maxOfOrNull { it.epochDay } }

    fun entriesOf(planId: Long) = repo.entries(planId)

    fun pausesOf(planId: Long) = repo.pauses(planId)

    val error = MutableStateFlow<String?>(null)
    private var creating = false

    private fun now() = LocalDate.now().toEpochDay()
    private fun act(block: suspend () -> Unit) = viewModelScope.launch {
        error.value = null
        try { block() } catch (e: IllegalArgumentException) { error.value = e.message }
        catch (e: IllegalStateException) { error.value = e.message }
        catch (e: android.database.SQLException) { error.value = "Couldn’t save. Nothing was changed." }
    }

    fun create(draft: PlanDraft, replaceOpen: Boolean, onDone: () -> Unit) {
        if (creating) return
        creating = true
        act { repo.createPlan(draft, now(), replaceOpen); onDone() }.invokeOnCompletion { creating = false }
    }
    fun save(planId: Long, day: Int, amount: Long) {
        act { repo.markSaved(planId, day, amount, now(), System.currentTimeMillis()) }
    }
    fun pause(planId: Long) { act { repo.pause(planId, now()) } }
    fun resume(planId: Long) { act { repo.resume(planId, now()) } }
    fun close(planId: Long, result: PlanStatus) { act { repo.close(planId, result, now()) } }

    companion object {
        val Factory = viewModelFactory { initializer { PlanViewModel((this[APPLICATION_KEY] as SavingsApp).savings) } }
    }
}
