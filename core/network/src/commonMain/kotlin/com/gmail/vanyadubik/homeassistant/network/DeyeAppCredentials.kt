package com.gmail.vanyadubik.homeassistant.network

/**
 * App ID and App Secret of the Deye developer application (developer.deyecloud.com).
 * They belong to this app, not to the user's account, and are set at build time:
 * Android reads `deye.appId` / `deye.appSecret` from local.properties, iOS reads DEYE_APP_ID / DEYE_APP_SECRET
 * from iosApp/Configuration/Secrets.xcconfig. Empty when not set.
 */
internal expect fun deyeAppId(): String

internal expect fun deyeAppSecret(): String
