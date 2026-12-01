package com.elkrrai.feather.feature.story

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkrrai.feather.domain.habit.overview
import com.elkrrai.feather.domain.habit.weekStartOf
import com.elkrrai.feather.domain.repository.HabitRepository
import com.elkrrai.feather.domain.time.FIRST_DAY_OF_WEEK
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class SquirrelStoryViewModel @Inject constructor(habits: HabitRepository, clock: Clock) : ViewModel() {

    /** The most weeks any one habit has met its goal; null until the habits are read. */
    val bestWeeksMet: StateFlow<Int?> = habits.observeHabits()
        .map { all ->
            val thisWeek = weekStartOf(LocalDate.now(clock.withZone(ZoneId.systemDefault())), FIRST_DAY_OF_WEEK)
            all.maxOfOrNull { it.overview(thisWeek, FIRST_DAY_OF_WEEK).weeksMet } ?: 0
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
