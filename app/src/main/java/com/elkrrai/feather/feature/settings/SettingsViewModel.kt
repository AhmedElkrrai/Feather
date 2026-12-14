package com.elkrrai.feather.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elkrrai.feather.domain.settings.AppSettings
import com.elkrrai.feather.domain.settings.BackupStyle
import com.elkrrai.feather.domain.settings.SettingsRepository
import com.elkrrai.feather.domain.settings.ThemeMode
import com.elkrrai.feather.domain.settings.TimeFormat
import com.elkrrai.feather.domain.settings.VoiceLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())


    fun setDefaultReminderTime(time: LocalTime) {
        viewModelScope.launch { repository.setDefaultReminderTime(time) }
    }

    fun setSnoozeMinutes(minutes: Int) {
        viewModelScope.launch { repository.setSnoozeMinutes(minutes) }
    }

    fun setDailySummaryEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setDailySummaryEnabled(enabled) }
    }

    fun setDailySummaryTime(time: LocalTime) {
        viewModelScope.launch { repository.setDailySummaryTime(time) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setPureBlack(enabled: Boolean) {
        viewModelScope.launch { repository.setPureBlack(enabled) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.setDynamicColor(enabled) }
    }

    fun setTimeFormat(format: TimeFormat) {
        viewModelScope.launch { repository.setTimeFormat(format) }
    }

    fun setVoiceLanguage(language: VoiceLanguage) {
        viewModelScope.launch { repository.setVoiceLanguage(language) }
    }

    fun setVoiceRegion(region: String) {
        viewModelScope.launch { repository.setVoiceRegion(region) }
    }

    fun setHabitsInToday(enabled: Boolean) {
        viewModelScope.launch { repository.setHabitsInToday(enabled) }
    }

    fun setBackupStyle(style: BackupStyle) {
        viewModelScope.launch { repository.setBackupStyle(style) }
    }

    fun setBirdAnimations(enabled: Boolean) {
        viewModelScope.launch { repository.setBirdAnimations(enabled) }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { repository.setReduceMotion(enabled) }
    }

    fun setAppLock(enabled: Boolean) {
        viewModelScope.launch { repository.setAppLock(enabled) }
    }

    fun setHideMenuTitles(enabled: Boolean) {
        viewModelScope.launch { repository.setHideMenuTitles(enabled) }
    }

    fun setCelebrations(enabled: Boolean) {
        viewModelScope.launch { repository.setCelebrations(enabled) }
    }

    fun setMessages(enabled: Boolean) {
        viewModelScope.launch { repository.setMessages(enabled) }
    }

    fun setSquirrelMenu(shown: Boolean) {
        viewModelScope.launch { repository.setSquirrelMenu(shown) }
    }

    fun setWeeklyFeather(enabled: Boolean) {
        viewModelScope.launch { repository.setWeeklyFeather(enabled) }
    }

    fun setMorningCard(enabled: Boolean) {
        viewModelScope.launch { repository.setMorningCard(enabled) }
    }

    fun setEveningCard(enabled: Boolean) {
        viewModelScope.launch { repository.setEveningCard(enabled) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { repository.setHaptics(enabled) }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoBackupEnabled(enabled) }
    }

    fun setBackupFolder(uri: String?) {
        viewModelScope.launch { repository.setBackupFolder(uri) }
    }
}
