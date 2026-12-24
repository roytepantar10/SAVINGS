package com.savings.app.presentation

import androidx.lifecycle.*
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.*
import com.savings.app.SavingsApp
import com.savings.app.data.PreferencesRepository
import com.savings.app.domain.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AppViewModel(private val repo: PreferencesRepository) : ViewModel() {
    val preferences = repo.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    fun setColorTheme(value: ColorTheme) { viewModelScope.launch { repo.setColorTheme(value) } }
    fun setFont(value: AppFont) { viewModelScope.launch { repo.setFont(value) } }
    fun setTheme(mode: ThemeMode) { viewModelScope.launch { repo.setTheme(mode) } }
    fun setReminder(on: Boolean) { viewModelScope.launch { repo.setReminder(on) } }
    fun setGoal(type: GoalType, name: String) { viewModelScope.launch { repo.setGoal(type, name) } }
    fun completeOnboarding() { viewModelScope.launch { repo.completeOnboarding() } }
    companion object {
        val Factory = viewModelFactory { initializer { AppViewModel((this[APPLICATION_KEY] as SavingsApp).preferences) } }
    }
}


