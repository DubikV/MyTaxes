package com.gmail.vanyadubik.homeassistant.domen.model

/**
 * Why a request failed, so that the screen can say it in the language of the user: the data layers know nothing
 * about the resources of the app. A `ResultState.Error` with a code also has an English message, which is only
 * for the log and for an error without a code.
 */
enum class ErrorCode {
    Unknown,
    RequestTimeout,
    NoConnection,

    // the account of the app
    NotSignedIn,
    SessionRefreshFailed,
    SessionExpired,
    AuthFailed,
    AuthEmailExists,
    AuthWrongCredentials,
    AuthInvalidEmail,
    AuthWeakPassword,
    AuthReloginToDelete,
    AuthAccountDisabled,
    AuthGoogleNotEnabled,
    AuthTooManyAttempts,
    AuthInvalidApiKey,

    // the inverter and Deye Cloud
    InverterTimeout,
    InverterConnectionClosed,
    DeyeAppNotConfigured,
    DeyeNoToken,
    DeyeNoStations,
    DeyeStationWithoutId,

    /** args: the reason the cloud gave, if any */
    DeyeRequestFailed,

    // the thermostat and Tuya Cloud
    ThermostatNotConfigured,
    ThermostatDeviceIdMissing,
    ThermostatNoDevice,
    ThermostatReadFailed,

    /** args: the HTTP status */
    ThermostatCommandFailed,

    /** args: the HTTP status */
    TuyaTokenFailed,
    TuyaNoToken,
    TuyaAuthFailed,

    /** args: the message of the cloud, its code */
    TuyaNoPermission,

    /** args: the message of the cloud, its code */
    TuyaCloudError,

    // the smart socket (CozyLife)
    SmartDeviceTimeout,
    SmartDeviceBadReply,

    // the Hikvision recorder
    NvrWrongCredentials,

    /** args: the HTTP status, the reason the recorder gave, if any */
    NvrHttpError,

    /** args: the number of the camera */
    NvrNoPicture,
}
