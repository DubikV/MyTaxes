package com.gmail.vanyadubik.homeassistant.commonui.utils

import com.gmail.vanyadubik.homeassistant.domen.model.ErrorCode
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.error_auth_account_disabled
import com.gmail.vanyadubik.homeassistant.resource.error_auth_email_exists
import com.gmail.vanyadubik.homeassistant.resource.error_auth_failed
import com.gmail.vanyadubik.homeassistant.resource.error_auth_google_not_enabled
import com.gmail.vanyadubik.homeassistant.resource.error_auth_invalid_api_key
import com.gmail.vanyadubik.homeassistant.resource.error_auth_invalid_email
import com.gmail.vanyadubik.homeassistant.resource.error_auth_relogin_to_delete
import com.gmail.vanyadubik.homeassistant.resource.error_auth_too_many_attempts
import com.gmail.vanyadubik.homeassistant.resource.error_auth_weak_password
import com.gmail.vanyadubik.homeassistant.resource.error_auth_wrong_credentials
import com.gmail.vanyadubik.homeassistant.resource.error_deye_app_not_configured
import com.gmail.vanyadubik.homeassistant.resource.error_deye_no_stations
import com.gmail.vanyadubik.homeassistant.resource.error_deye_no_token
import com.gmail.vanyadubik.homeassistant.resource.error_deye_request
import com.gmail.vanyadubik.homeassistant.resource.error_deye_request_plain
import com.gmail.vanyadubik.homeassistant.resource.error_deye_station_no_id
import com.gmail.vanyadubik.homeassistant.resource.error_inverter_closed
import com.gmail.vanyadubik.homeassistant.resource.error_inverter_timeout
import com.gmail.vanyadubik.homeassistant.resource.error_no_connection
import com.gmail.vanyadubik.homeassistant.resource.error_not_signed_in
import com.gmail.vanyadubik.homeassistant.resource.error_nvr_http
import com.gmail.vanyadubik.homeassistant.resource.error_nvr_http_reason
import com.gmail.vanyadubik.homeassistant.resource.error_nvr_no_picture
import com.gmail.vanyadubik.homeassistant.resource.error_nvr_wrong_credentials
import com.gmail.vanyadubik.homeassistant.resource.error_request_timeout
import com.gmail.vanyadubik.homeassistant.resource.error_session_expired
import com.gmail.vanyadubik.homeassistant.resource.error_session_refresh
import com.gmail.vanyadubik.homeassistant.resource.error_smartdevice_bad_reply
import com.gmail.vanyadubik.homeassistant.resource.error_smartdevice_timeout
import com.gmail.vanyadubik.homeassistant.resource.error_thermostat_command_failed
import com.gmail.vanyadubik.homeassistant.resource.error_thermostat_device_id_missing
import com.gmail.vanyadubik.homeassistant.resource.error_thermostat_no_device
import com.gmail.vanyadubik.homeassistant.resource.error_thermostat_not_configured
import com.gmail.vanyadubik.homeassistant.resource.error_thermostat_read_failed
import com.gmail.vanyadubik.homeassistant.resource.error_tuya_auth_failed
import com.gmail.vanyadubik.homeassistant.resource.error_tuya_cloud
import com.gmail.vanyadubik.homeassistant.resource.error_tuya_no_permission
import com.gmail.vanyadubik.homeassistant.resource.error_tuya_no_token
import com.gmail.vanyadubik.homeassistant.resource.error_tuya_token_failed
import com.gmail.vanyadubik.homeassistant.resource.error_unknown
import org.jetbrains.compose.resources.getString

/**
 * The text of an error in the language of the user. The data layers only give a [ErrorCode] (and what its text needs);
 * an error without a code (a message of a server, for example) is shown as it came.
 */
suspend fun ResultState.Error.localizedMessage(): String? {
    fun arg(index: Int) = args.getOrNull(index).orEmpty()
    return when (code) {
        null -> message
        ErrorCode.Unknown -> getString(Res.string.error_unknown)
        ErrorCode.RequestTimeout -> getString(Res.string.error_request_timeout)
        ErrorCode.NoConnection -> getString(Res.string.error_no_connection)
        ErrorCode.NotSignedIn -> getString(Res.string.error_not_signed_in)
        ErrorCode.SessionRefreshFailed -> getString(Res.string.error_session_refresh)
        ErrorCode.SessionExpired -> getString(Res.string.error_session_expired)
        ErrorCode.AuthFailed -> getString(Res.string.error_auth_failed)
        ErrorCode.AuthEmailExists -> getString(Res.string.error_auth_email_exists)
        ErrorCode.AuthWrongCredentials -> getString(Res.string.error_auth_wrong_credentials)
        ErrorCode.AuthInvalidEmail -> getString(Res.string.error_auth_invalid_email)
        ErrorCode.AuthWeakPassword -> getString(Res.string.error_auth_weak_password)
        ErrorCode.AuthReloginToDelete -> getString(Res.string.error_auth_relogin_to_delete)
        ErrorCode.AuthAccountDisabled -> getString(Res.string.error_auth_account_disabled)
        ErrorCode.AuthGoogleNotEnabled -> getString(Res.string.error_auth_google_not_enabled)
        ErrorCode.AuthTooManyAttempts -> getString(Res.string.error_auth_too_many_attempts)
        ErrorCode.AuthInvalidApiKey -> getString(Res.string.error_auth_invalid_api_key)
        ErrorCode.InverterTimeout -> getString(Res.string.error_inverter_timeout)
        ErrorCode.InverterConnectionClosed -> getString(Res.string.error_inverter_closed)
        ErrorCode.DeyeAppNotConfigured -> getString(Res.string.error_deye_app_not_configured)
        ErrorCode.DeyeNoToken -> getString(Res.string.error_deye_no_token)
        ErrorCode.DeyeNoStations -> getString(Res.string.error_deye_no_stations)
        ErrorCode.DeyeStationWithoutId -> getString(Res.string.error_deye_station_no_id)
        ErrorCode.DeyeRequestFailed ->
            if (args.isEmpty()) getString(Res.string.error_deye_request_plain) else getString(Res.string.error_deye_request, arg(0))
        ErrorCode.ThermostatNotConfigured -> getString(Res.string.error_thermostat_not_configured)
        ErrorCode.ThermostatDeviceIdMissing -> getString(Res.string.error_thermostat_device_id_missing)
        ErrorCode.ThermostatNoDevice -> getString(Res.string.error_thermostat_no_device)
        ErrorCode.ThermostatReadFailed -> getString(Res.string.error_thermostat_read_failed)
        ErrorCode.ThermostatCommandFailed -> getString(Res.string.error_thermostat_command_failed, arg(0))
        ErrorCode.TuyaTokenFailed -> getString(Res.string.error_tuya_token_failed, arg(0))
        ErrorCode.TuyaNoToken -> getString(Res.string.error_tuya_no_token)
        ErrorCode.TuyaAuthFailed -> getString(Res.string.error_tuya_auth_failed)
        ErrorCode.TuyaNoPermission -> getString(Res.string.error_tuya_no_permission, arg(0), arg(1))
        ErrorCode.TuyaCloudError -> getString(Res.string.error_tuya_cloud, arg(0), arg(1))
        ErrorCode.SmartDeviceTimeout -> getString(Res.string.error_smartdevice_timeout)
        ErrorCode.SmartDeviceBadReply -> getString(Res.string.error_smartdevice_bad_reply)
        ErrorCode.NvrWrongCredentials -> getString(Res.string.error_nvr_wrong_credentials)
        ErrorCode.NvrHttpError ->
            if (args.size > 1) getString(Res.string.error_nvr_http_reason, arg(0), arg(1)) else getString(Res.string.error_nvr_http, arg(0))
        ErrorCode.NvrNoPicture -> getString(Res.string.error_nvr_no_picture, arg(0))
    }
}
