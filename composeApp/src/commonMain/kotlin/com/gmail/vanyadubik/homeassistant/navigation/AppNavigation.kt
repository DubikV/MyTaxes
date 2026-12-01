package com.gmail.vanyadubik.homeassistant.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.AdaptiveContent
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.LocalWindowLayout
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.WindowLayout
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.BottomBarTab
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignBottomBar
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignNavigationRail
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignTheme
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.NavigationRailWidth
import com.gmail.vanyadubik.homeassistant.commonui.ui.fullscreen.FullscreenController
import com.gmail.vanyadubik.homeassistant.commonui.ui.fullscreen.FullscreenEffect
import com.gmail.vanyadubik.homeassistant.commonui.ui.fullscreen.LocalFullscreenController
import com.gmail.vanyadubik.homeassistant.featurecameras.CamerasRoutes
import com.gmail.vanyadubik.homeassistant.featurecameras.camerasGraph
import com.gmail.vanyadubik.homeassistant.featurecameras.camerasTab
import com.gmail.vanyadubik.homeassistant.featurehome.model.HomeRoutes
import com.gmail.vanyadubik.homeassistant.featurehome.model.homeOverviewTab
import com.gmail.vanyadubik.homeassistant.featurehome.model.homeSettingsTab
import com.gmail.vanyadubik.homeassistant.featurehome.screens.overview.OverviewScreen
import com.gmail.vanyadubik.homeassistant.featurehome.screens.settings.SettingsScreen
import com.gmail.vanyadubik.homeassistant.featureinverter.InverterRoutes
import com.gmail.vanyadubik.homeassistant.featureinverter.inverterGraph
import com.gmail.vanyadubik.homeassistant.featureinverter.inverterTabs
import com.gmail.vanyadubik.homeassistant.featurelogin.LoginScreen
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.smartDeviceGraph
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.SmartDeviceRoutes
import com.gmail.vanyadubik.homeassistant.featurethermostat.ThermostatRoutes
import com.gmail.vanyadubik.homeassistant.featurethermostat.thermostatGraph
import com.gmail.vanyadubik.homeassistant.viewmodel.MainViewModel

/** Signed out users only see the login; signed in users get the app with its bottom bar. */
@Composable
fun AppNavigation(viewModel: MainViewModel) {
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    // The session is read from the data store asynchronously, the splash screen covers this time
    val loggedIn = isLoggedIn ?: return

    if (loggedIn) {
        SignedInNavigation()
    } else {
        LoginScreen()
    }
}

/**
 * The one NavHost and the tabs of the signed in app: a bar at the bottom in portrait, a rail at the side in landscape
 * (where a bar would take the little height there is). The device features offer their screens (`inverterGraph`,
 * `thermostatGraph`, `camerasGraph`); the overview and settings screens come from `feature:home`, which puts the
 * composables of the device features together.
 */
@Composable
private fun SignedInNavigation() {
    val navController = rememberNavController()
    val tabs = remember { listOf(homeOverviewTab) + inverterTabs + camerasTab + homeSettingsTab }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    // the screens below the route of a tab (cameras/live) keep the tab highlighted;
    // a screen that is not in a tab (the generator, the thermostat) keeps the overview highlighted
    val selectedTab = tabs.firstOrNull { currentRoute == it.route || currentRoute?.startsWith(it.route + "/") == true }
        ?: homeOverviewTab
    val onSelectTab: (BottomBarTab) -> Unit = { tab ->
        // on a screen below the tab, the tab returns to its first screen
        if (tab == selectedTab && currentRoute != tab.route && navController.popBackStack(tab.route, inclusive = false)) Unit
        else navController.navigateToTab(tab)
    }

    // A screen with a video that fills the screen asks for it: no bars of the app and no bars of the system.
    val fullscreenController = remember { FullscreenController() }
    val fullscreen = fullscreenController.isActive
    FullscreenEffect(fullscreen)

    CompositionLocalProvider(LocalFullscreenController provides fullscreenController) {
        DesignTheme {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val landscape = maxWidth > maxHeight
                val showRail = landscape && !fullscreen
                CompositionLocalProvider(LocalWindowLayout provides WindowLayout(isLandscape = landscape)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (fullscreen) {
                                    Modifier
                                } else {
                                    // a notch at the side, and the bar of the system at the side in landscape
                                    Modifier.displayCutoutPadding().statusBarsPadding()
                                        .then(if (landscape) Modifier.navigationBarsPadding() else Modifier)
                                },
                            ),
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // the NavHost stays in the same place when the tabs move, so that its screens keep what they remember
                            NavHost(
                                navController = navController,
                                startDestination = HomeRoutes.OVERVIEW,
                                modifier = Modifier
                                    .weight(1f)
                                    .then(if (showRail) Modifier.padding(start = NavigationRailWidth + RAIL_GAP) else Modifier),
                            ) {
                                composable(HomeRoutes.OVERVIEW) {
                                    AdaptiveContent(maxWidth = OVERVIEW_MAX_WIDTH) {
                                        OverviewScreen(
                                            onOpenGenerator = { navController.navigate(InverterRoutes.GENERATOR) },
                                            onOpenVoltage = { navController.navigate(InverterRoutes.VOLTAGE) },
                                            onOpenThermostat = { navController.navigate(ThermostatRoutes.THERMOSTAT) },
                                            onOpenSmartDevices = { navController.navigate(SmartDeviceRoutes.DEVICES) },
                                            onOpenCameras = { navController.navigateToTab(camerasTab) },
                                            onOpenCameraLive = { navController.navigate(CamerasRoutes.LIVE) },
                                            onOpenCameraFullscreen = { navController.navigate(CamerasRoutes.LIVE_FULLSCREEN) },
                                            onOpenSettings = { navController.navigateToTab(homeSettingsTab) },
                                        )
                                    }
                                }
                                composable(HomeRoutes.SETTINGS) {
                                    AdaptiveContent(maxWidth = SETTINGS_MAX_WIDTH) { SettingsScreen() }
                                }
                                inverterGraph(
                                    onOpenSettings = { navController.navigateToTab(homeSettingsTab) },
                                    onBack = { navController.popBackStack() },
                                )
                                thermostatGraph(
                                    onBack = { navController.popBackStack() },
                                    onOpenSettings = { navController.navigateToTab(homeSettingsTab) },
                                )
                                smartDeviceGraph(onBack = { navController.popBackStack() })
                                camerasGraph(
                                    onOpenSettings = { navController.navigateToTab(homeSettingsTab) },
                                    onOpenLive = { navController.navigate(CamerasRoutes.LIVE) },
                                    onOpenPlayback = { navController.navigate(CamerasRoutes.PLAYBACK) },
                                    onBack = { navController.popBackStack() },
                                )
                            }
                            if (!fullscreen && !landscape) {
                                DesignBottomBar(
                                    tabs = tabs,
                                    selected = selectedTab,
                                    onSelect = onSelectTab,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp).navigationBarsPadding(),
                                )
                            }
                        }
                        if (showRail) {
                            DesignNavigationRail(
                                tabs = tabs,
                                selected = selectedTab,
                                onSelect = onSelectTab,
                                modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun NavHostController.navigateToTab(tab: BottomBarTab) {
    navigate(tab.route) {
        popUpTo(HomeRoutes.OVERVIEW) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** The overview puts the devices in two columns in landscape, so it may use the width there is. */
private val OVERVIEW_MAX_WIDTH = 1000.dp
private val SETTINGS_MAX_WIDTH = 600.dp

/** What is between the rail and the screens. */
private val RAIL_GAP = 12.dp
