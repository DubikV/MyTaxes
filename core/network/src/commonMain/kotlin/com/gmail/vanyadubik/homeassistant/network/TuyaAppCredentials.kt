package com.gmail.vanyadubik.homeassistant.network

/**
 * Client ID (Access Key) and Client Secret (Access Secret) of the Tuya/Engo developer application.
 * They belong to this app (project level), not to the user's account, and are set at build time.
 */
internal expect fun tuyaClientId(): String

internal expect fun tuyaClientSecret(): String
