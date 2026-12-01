package com.gmail.vanyadubik.homeassistant.network

import platform.Foundation.NSBundle

private fun infoValue(key: String): String = (NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String).orEmpty().trim()

internal actual fun deyeAppId(): String = infoValue("DeyeAppId")

internal actual fun deyeAppSecret(): String = infoValue("DeyeAppSecret")
