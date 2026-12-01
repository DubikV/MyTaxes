package com.gmail.vanyadubik.homeassistant.featureinverter.screens.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gmail.vanyadubik.homeassistant.commonui.utils.localizedMessage
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSnapshot
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSource
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.usecase.InverterUseCase
import com.gmail.vanyadubik.homeassistant.featureinverter.model.InverterStatus
import com.gmail.vanyadubik.homeassistant.featureinverter.model.InverterUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Live data shared by the overview, battery and generator screens. */
@OptIn(ExperimentalCoroutinesApi::class)
class InverterViewModel(
    inverterUseCase: InverterUseCase,
) : ViewModel() {

    private sealed interface Event {
        data class SourceChanged(val source: InverterSource) : Event
        data class Reading(val result: ResultState<InverterSnapshot>) : Event
    }

    private val refreshTrigger = MutableStateFlow(0)

    private val events = merge(
        inverterUseCase.source.map { Event.SourceChanged(it) },
        refreshTrigger.flatMapLatest { inverterUseCase.observeSnapshot().map { Event.Reading(it) } },
    )

    /** The last state, so that the reading stays on screen when the screen is shown again after the updates stopped */
    private var lastState = InverterUiState()

    private val readings = flow {
        // a kept reading is shown while the new one is loaded, the screen marks it as refreshing
        val seed = if (lastState.snapshot != null) lastState.copy(status = InverterStatus.Connecting) else lastState
        emitAll(
            events.scan(seed) { previous, event ->
                when (event) {
                    // a reading of the other source must not stay on screen after the switch
                    is Event.SourceChanged ->
                        if (previous.source == event.source) previous else InverterUiState(InverterStatus.Connecting, event.source)
                    is Event.Reading -> previous.reduce(event.result)
                }
            },
        )
    }
        .onEach { lastState = it }

    val state: StateFlow<InverterUiState> = combine(
        readings,
        inverterUseCase.gridVoltageHistory,
        inverterUseCase.minGridVoltage,
    ) { reading, history, minVoltage -> reading.copy(voltageHistory = history, minGridVoltage = minVoltage) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), InverterUiState())

    fun refresh() {
        refreshTrigger.update { it + 1 }
    }

    private suspend fun InverterUiState.reduce(result: ResultState<InverterSnapshot>): InverterUiState = when (result) {
        is ResultState.Success -> copy(status = InverterStatus.Connected, snapshot = result.data, errorMessage = null)
        is ResultState.Error -> copy(status = InverterStatus.Error, errorMessage = result.localizedMessage())
        // the last reading stays on screen while the new one is loaded, the screen marks it as refreshing
        is ResultState.Loading -> copy(status = InverterStatus.Connecting)
        is ResultState.Inactive -> InverterUiState(InverterStatus.NotConfigured, source)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
