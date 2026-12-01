package com.gmail.vanyadubik.homeassistant.featurehome.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.BottomBarTab
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.home_nav_overview
import com.gmail.vanyadubik.homeassistant.resource.home_nav_settings
import com.gmail.vanyadubik.homeassistant.resource.settings_tab_cameras
import com.gmail.vanyadubik.homeassistant.resource.settings_tab_general
import com.gmail.vanyadubik.homeassistant.resource.settings_tab_inverter
import com.gmail.vanyadubik.homeassistant.resource.settings_tab_thermostat
import org.jetbrains.compose.resources.StringResource

object HomeRoutes {
    const val OVERVIEW = "home_overview"
    const val SETTINGS = "home_settings"
}

/** Bottom bar destinations of the screens of this feature; the host adds them to its own bottom bar. */
val homeOverviewTab = BottomBarTab(HomeRoutes.OVERVIEW, Res.string.home_nav_overview, Icons.Default.Home)
val homeSettingsTab = BottomBarTab(HomeRoutes.SETTINGS, Res.string.home_nav_settings, Icons.Default.Settings)

enum class SettingsTab(val title: StringResource) {
    General(Res.string.settings_tab_general),
    Inverter(Res.string.settings_tab_inverter),
    Thermostat(Res.string.settings_tab_thermostat),
    Cameras(Res.string.settings_tab_cameras),
}

data class SettingsUiState(
    val selectedTab: SettingsTab = SettingsTab.General,
)
