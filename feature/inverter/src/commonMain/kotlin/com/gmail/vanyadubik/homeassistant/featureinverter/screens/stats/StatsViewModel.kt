package com.gmail.vanyadubik.homeassistant.featureinverter.screens.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gmail.vanyadubik.homeassistant.domen.model.StatsPeriod
import com.gmail.vanyadubik.homeassistant.domen.usecase.InverterUseCase
import com.gmail.vanyadubik.homeassistant.featureinverter.model.StatsUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(inverterUseCase: InverterUseCase) : ViewModel() {

    init {
        // brings the history back from the cloud copy, also when no inverter is connected yet
        viewModelScope.launch { inverterUseCase.restoreHistory() }
    }

    private val period = MutableStateFlow(StatsPeriod.Day)

    val state: StateFlow<StatsUiState> = period
        .flatMapLatest { selected -> inverterUseCase.observeStats(selected).map { StatsUiState(selected, it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StatsUiState())

    fun selectPeriod(value: StatsPeriod) {
        period.value = value
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
