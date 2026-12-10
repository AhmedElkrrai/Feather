package com.elkrrai.feather.feature.habits

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.elkrrai.feather.domain.habit.HabitState
import com.elkrrai.feather.domain.repository.HabitRepository
import com.elkrrai.feather.domain.settings.SettingsRepository
import com.elkrrai.feather.ui.navigation.HabitTreeRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Behind the page of a habit's tree. */
@HiltViewModel
class HabitTreeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: HabitRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val habitId: String = savedStateHandle.toRoute<HabitTreeRoute>().habitId

    /** The habit, or null while it loads or after it was deleted. */
    val habit: StateFlow<HabitState?> = repository.observeHabits()
        .map { all -> all.firstOrNull { it.habit.id == habitId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun pause(today: LocalDate, until: LocalDate?) {
        viewModelScope.launch { repository.pause(habitId, today, until) }
    }

    fun complete(today: LocalDate) {
        viewModelScope.launch { repository.complete(habitId, today) }
    }

    fun resume(today: LocalDate) {
        viewModelScope.launch { repository.resume(habitId, today) }
    }

    fun delete() {
        viewModelScope.launch { repository.delete(habitId) }
    }

    /** The tree was looked at with this many met weeks: the card on Your rhythm stops saying it grew. */
    fun markSeen(metWeeks: Int) {
        viewModelScope.launch { settings.setHabitTreeSeen(habitId, metWeeks) }
    }
}
