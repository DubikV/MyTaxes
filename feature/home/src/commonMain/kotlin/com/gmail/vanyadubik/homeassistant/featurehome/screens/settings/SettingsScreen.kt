package com.gmail.vanyadubik.homeassistant.featurehome.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gmail.vanyadubik.homeassistant.commonui.language.LanguageHandler
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignButton
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignChipGroup
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignSegmentedControl
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.domen.model.AppLanguage
import com.gmail.vanyadubik.homeassistant.featurecameras.screens.settings.CamerasSettingsSection
import com.gmail.vanyadubik.homeassistant.featurehome.components.HomeHeader
import com.gmail.vanyadubik.homeassistant.featurehome.model.SettingsTab
import com.gmail.vanyadubik.homeassistant.featureinverter.screens.settings.InverterSettingsSection
import com.gmail.vanyadubik.homeassistant.featurethermostat.screens.settings.ThermostatSettingsSection
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.home_account_section
import com.gmail.vanyadubik.homeassistant.resource.home_settings_title
import com.gmail.vanyadubik.homeassistant.resource.language
import com.gmail.vanyadubik.homeassistant.resource.language_system
import com.gmail.vanyadubik.homeassistant.resource.logout
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** The general settings (language, account) and the settings of every device (inverter, thermostat, cameras), one tab each. */
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HomeHeader(title = stringResource(Res.string.home_settings_title))

        // the kinds of settings wrap onto the next line when they do not fit
        DesignChipGroup(
            options = SettingsTab.entries.map { it to stringResource(it.title) },
            selected = state.selectedTab,
            onSelect = viewModel::onTabSelected,
        )

        when (state.selectedTab) {
            SettingsTab.General -> GeneralSettings(onLogout = viewModel::logout)
            SettingsTab.Inverter -> InverterSettingsSection()
            SettingsTab.Thermostat -> ThermostatSettingsSection()
            SettingsTab.Cameras -> CamerasSettingsSection()
        }

        Column(modifier = Modifier.padding(bottom = 8.dp)) {}
    }
}

@Composable
private fun GeneralSettings(onLogout: () -> Unit, handler: LanguageHandler = koinInject()) {
    SectionTitle(stringResource(Res.string.language))
    DesignSegmentedControl(
        options = AppLanguage.entries.map { it to (it.nativeName ?: stringResource(Res.string.language_system)) },
        selected = handler.language,
        onSelect = handler::changeLanguage,
    )

    SectionTitle(stringResource(Res.string.home_account_section))
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            DesignButton(
                text = stringResource(Res.string.logout),
                onClick = onLogout,
                outlined = true,
                color = DesignColors.danger,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = DesignColors.textSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
    )
}
