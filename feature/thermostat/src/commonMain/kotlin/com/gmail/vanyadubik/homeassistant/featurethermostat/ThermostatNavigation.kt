package com.gmail.vanyadubik.homeassistant.featurethermostat

import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.AdaptiveContent
import com.gmail.vanyadubik.homeassistant.featurethermostat.screens.thermostat.ThermostatScreen
import com.gmail.vanyadubik.homeassistant.featurethermostat.screens.thermostat.ThermostatViewModel
import org.koin.compose.viewmodel.koinViewModel

object ThermostatRoutes {
    const val THERMOSTAT = "thermostat"
}

/** The thermostat control screen; the host decides where the settings of the thermostat live ([onOpenSettings]). */
fun NavGraphBuilder.thermostatGraph(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    composable(ThermostatRoutes.THERMOSTAT) {
        val viewModel = koinViewModel<ThermostatViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        // a column of cards, which a wide window would only stretch
        AdaptiveContent(maxWidth = SCREEN_MAX_WIDTH) {
            ThermostatScreen(
                state = state,
                onBack = onBack,
                onRefresh = viewModel::refresh,
                onOpenSettings = onOpenSettings,
                onAdjustTarget = viewModel::adjustTargetTemperature,
                onModeSelected = viewModel::setMode,
                onRetryAction = viewModel::retryLastAction,
                onDismissActionError = viewModel::dismissActionError,
            )
        }
    }
}

private val SCREEN_MAX_WIDTH = 600.dp
