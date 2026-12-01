package com.gmail.vanyadubik.homeassistant.domen.model

import kotlin.reflect.KType
import kotlin.reflect.typeOf

sealed class PreferenceKey<T>(
    val name: String,
    val type: KType
) {
    data object Theme : PreferenceKey<Int>("THEME_PREFERENCE", typeOf<Int>())
    data object Language : PreferenceKey<String>("LANGUAGE_PREFERENCE", typeOf<String>())
    data object IdToken : PreferenceKey<String>("ID_TOKEN_PREFERENCE", typeOf<String>())
    data object RefreshToken : PreferenceKey<String>("REFRESH_TOKEN_PREFERENCE", typeOf<String>())
    data object TokenExpiresAt : PreferenceKey<Long>("TOKEN_EXPIRES_AT_PREFERENCE", typeOf<Long>())
    data object UserId : PreferenceKey<String>("USER_ID_PREFERENCE", typeOf<String>())
    data object UserEmail : PreferenceKey<String>("USER_EMAIL_PREFERENCE", typeOf<String>())
    data object InverterHost : PreferenceKey<String>("INVERTER_HOST_PREFERENCE", typeOf<String>())
    data object InverterLoggerSerial : PreferenceKey<String>("INVERTER_LOGGER_SERIAL_PREFERENCE", typeOf<String>())
    data object InverterTariff : PreferenceKey<Double>("INVERTER_TARIFF_PREFERENCE", typeOf<Double>())
    data object InverterHistory : PreferenceKey<String>("INVERTER_HISTORY_PREFERENCE", typeOf<String>())
    data object InverterBatteryCapacity : PreferenceKey<Double>("INVERTER_BATTERY_CAPACITY_PREFERENCE", typeOf<Double>())
    data object InverterSocHistory : PreferenceKey<String>("INVERTER_SOC_HISTORY_PREFERENCE", typeOf<String>())
    data object InverterHourlyHistory : PreferenceKey<String>("INVERTER_HOURLY_HISTORY_PREFERENCE", typeOf<String>())
    data object InverterMinGridVoltage : PreferenceKey<Double>("INVERTER_MIN_GRID_VOLTAGE_PREFERENCE", typeOf<Double>())
    data object InverterSourceKey : PreferenceKey<String>("INVERTER_SOURCE_PREFERENCE", typeOf<String>())
    data object CloudRegionKey : PreferenceKey<String>("CLOUD_REGION_PREFERENCE", typeOf<String>())
    data object CloudEmail : PreferenceKey<String>("CLOUD_EMAIL_PREFERENCE", typeOf<String>())
    data object CloudPasswordHash : PreferenceKey<String>("CLOUD_PASSWORD_HASH_PREFERENCE", typeOf<String>())
    data object ThermostatCloudRegionKey : PreferenceKey<String>("THERMOSTAT_CLOUD_REGION_PREFERENCE", typeOf<String>())
    data object ThermostatClientId : PreferenceKey<String>("THERMOSTAT_CLIENT_ID_PREFERENCE", typeOf<String>())
    data object ThermostatClientSecret : PreferenceKey<String>("THERMOSTAT_CLIENT_SECRET_PREFERENCE", typeOf<String>())
    data object ThermostatDeviceId : PreferenceKey<String>("THERMOSTAT_DEVICE_ID_PREFERENCE", typeOf<String>())
    data object ThermostatCloudEmail : PreferenceKey<String>("THERMOSTAT_CLOUD_EMAIL_PREFERENCE", typeOf<String>())
    data object ThermostatCloudPasswordHash : PreferenceKey<String>("THERMOSTAT_CLOUD_PASSWORD_HASH_PREFERENCE", typeOf<String>())
    /** The smart devices the user added, as JSON */
    data object SmartDevices : PreferenceKey<String>("SMART_DEVICES_PREFERENCE", typeOf<String>())
    data object NvrHost : PreferenceKey<String>("NVR_HOST_PREFERENCE", typeOf<String>())
    data object NvrHttpPort : PreferenceKey<Int>("NVR_HTTP_PORT_PREFERENCE", typeOf<Int>())
    data object NvrRtspPort : PreferenceKey<Int>("NVR_RTSP_PORT_PREFERENCE", typeOf<Int>())
    data object NvrUsername : PreferenceKey<String>("NVR_USERNAME_PREFERENCE", typeOf<String>())
    data object NvrPassword : PreferenceKey<String>("NVR_PASSWORD_PREFERENCE", typeOf<String>())
    data object NvrSelectedChannel : PreferenceKey<Int>("NVR_SELECTED_CHANNEL_PREFERENCE", typeOf<Int>())

    companion object {
        fun getAllKeys() = listOf(
            Theme, Language, IdToken, RefreshToken, TokenExpiresAt, UserId, UserEmail,
            InverterHost, InverterLoggerSerial, InverterTariff, InverterHistory,
            InverterBatteryCapacity, InverterSocHistory, InverterHourlyHistory, InverterMinGridVoltage,
            InverterSourceKey, CloudRegionKey, CloudEmail, CloudPasswordHash,
            ThermostatCloudRegionKey, ThermostatClientId, ThermostatClientSecret,
            ThermostatDeviceId, ThermostatCloudEmail, ThermostatCloudPasswordHash,
            SmartDevices,
            NvrHost, NvrHttpPort, NvrRtspPort, NvrUsername, NvrPassword, NvrSelectedChannel,
        )

        /** Kept when the user logs out */
        fun getSavedKeys() = listOf(
            Theme, Language, InverterHost, InverterLoggerSerial, InverterTariff, InverterHistory,
            InverterBatteryCapacity, InverterSocHistory, InverterHourlyHistory, InverterMinGridVoltage,
            InverterSourceKey, CloudRegionKey, CloudEmail, CloudPasswordHash,
            ThermostatCloudRegionKey, ThermostatClientId, ThermostatClientSecret,
            ThermostatDeviceId, ThermostatCloudEmail, ThermostatCloudPasswordHash,
            SmartDevices,
            NvrHost, NvrHttpPort, NvrRtspPort, NvrUsername, NvrPassword, NvrSelectedChannel,
        )
    }
}
