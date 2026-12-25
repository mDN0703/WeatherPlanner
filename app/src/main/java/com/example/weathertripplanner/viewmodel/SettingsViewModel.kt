package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathertripplanner.data.settings.SettingsRepository
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.worker.BackgroundUpdateStatus
import com.example.weathertripplanner.worker.WorkManagerScheduler
import java.time.Instant
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val scheduler: WorkManagerScheduler,
) : ViewModel() {

    val temperatureUnit: StateFlow<TemperatureUnit> = settingsRepository.temperatureUnit
        .stateIn(viewModelScope, SharingStarted.Eagerly, TemperatureUnit.CELSIUS)

    val backgroundStatus: StateFlow<BackgroundUpdateStatus> = scheduler.observeStatus()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT),
            BackgroundUpdateStatus(),
        )

    val lastBackgroundUpdate: StateFlow<Instant?> = settingsRepository.lastBackgroundUpdate
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val areTripRemindersEnabled: StateFlow<Boolean> = settingsRepository.tripRemindersEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), false)

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch { settingsRepository.setTemperatureUnit(unit) }
    }

    fun runUpdateNow() {
        scheduler.runUpdateNow()
    }

    fun setTripRemindersEnabled(isEnabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setTripRemindersEnabled(isEnabled)
            if (isEnabled) scheduler.scheduleTripReminders() else scheduler.cancelTripReminders()
        }
    }

    fun checkTripRemindersNow() {
        scheduler.checkTripRemindersNow()
    }
}
