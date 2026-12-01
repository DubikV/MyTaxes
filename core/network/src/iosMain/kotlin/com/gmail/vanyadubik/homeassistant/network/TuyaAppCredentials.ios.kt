package com.gmail.vanyadubik.homeassistant.network

import platform.Foundation.NSBundle

private fun infoValue(key: String): String = (NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String).orEmpty().trim()

internal actual fun tuyaClientId(): String = infoValue("TuyaClientId")

internal actual fun tuyaClientSecret(): String = infoValue("TuyaClientSecret")
