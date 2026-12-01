package com.gmail.vanyadubik.homeassistant.featureinverter

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Battery5Bar
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.AdaptiveContent
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.LocalWindowLayout
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.BottomBarTab
import com.gmail.vanyadubik.homeassistant.featureinverter.screens.battery.BatteryScreen
import com.gmail.vanyadubik.homeassistant.featureinverter.screens.battery.BatteryViewModel
import com.gmail.vanyadubik.homeassistant.featureinverter.screens.generator.GeneratorScreen
import com.gmail.vanyadubik.homeassistant.featureinverter.screens.overview.InverterViewModel
import com.gmail.vanyadubik.homeassistant.featureinverter.screens.stats.StatsScreen
import com.gmail.vanyadubik.homeassistant.featureinverter.screens.stats.StatsViewModel
import com.gmail.vanyadubik.homeassistant.featureinverter.screens.voltage.VoltageScreen
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.inverter_nav_battery
import com.gmail.vanyadubik.homeassistant.resource.inverter_nav_stats
import org.koin.compose.viewmodel.koinViewModel

object InverterRoutes {
    const val BATTERY = "inverter_battery"
    const val STATS = "inverter_stats"
    const val GENERATOR = "inverter_generator"
    const val VOLTAGE = "inverter_voltage"
}

/** Bottom bar destinations of the inverter; the host adds them to its own bottom bar. */
val inverterTabs = listOf(
    BottomBarTab(InverterRoutes.BATTERY, Res.string.inverter_nav_battery, Icons.Default.Battery5Bar),
    BottomBarTab(InverterRoutes.STATS, Res.string.inverter_nav_stats, Icons.Default.BarChart),
)

/** The inverter screens other than the overview and settings sections, which the host places itself. */
fun NavGraphBuilder.inverterGraph(onOpenSettings: () -> Unit, onBack: () -> Unit) {
    composable(InverterRoutes.BATTERY) {
        val inverterViewModel = koinViewModel<InverterViewModel>()
        val batteryViewModel = koinViewModel<BatteryViewModel>()
        val inverterState by inverterViewModel.state.collectAsStateWithLifecycle()
        val batteryState by batteryViewModel.state.collectAsStateWithLifecycle()
        // the battery has two columns in landscape, which need more width than one column of cards
        AdaptiveContent(maxWidth = if (LocalWindowLayout.current.isLandscape) TWO_COLUMNS_MAX_WIDTH else SCREEN_MAX_WIDTH) {
            BatteryScreen(
                state = inverterState,
                battery = batteryState,
                onRefresh = inverterViewModel::refresh,
                onOpenSettings = onOpenSettings,
            )
        }
    }
    composable(InverterRoutes.STATS) {
        val statsViewModel = koinViewModel<StatsViewModel>()
        val statsState by statsViewModel.state.collectAsStateWithLifecycle()
        // two columns in landscape, like the battery
        AdaptiveContent(maxWidth = if (LocalWindowLayout.current.isLandscape) TWO_COLUMNS_MAX_WIDTH else SCREEN_MAX_WIDTH) {
            StatsScreen(state = statsState, onSelectPeriod = statsViewModel::selectPeriod)
        }
    }
    composable(InverterRoutes.VOLTAGE) {
        val inverterViewModel = koinViewModel<InverterViewModel>()
        val inverterState by inverterViewModel.state.collectAsStateWithLifecycle()
        AdaptiveContent(maxWidth = SCREEN_MAX_WIDTH) { VoltageScreen(state = inverterState, onBack = onBack) }
    }
    composable(InverterRoutes.GENERATOR) {
        AdaptiveContent(maxWidth = SCREEN_MAX_WIDTH) { GeneratorScreen(onBack = onBack) }
    }
}

/** The screens are a column of cards, which a wide window would only stretch. */
private val SCREEN_MAX_WIDTH = 600.dp
private val TWO_COLUMNS_MAX_WIDTH = 1000.dp
