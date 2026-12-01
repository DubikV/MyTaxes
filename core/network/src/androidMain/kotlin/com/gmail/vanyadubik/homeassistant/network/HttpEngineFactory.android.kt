package com.gmail.vanyadubik.homeassistant.network

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp

actual class HttpEngineFactory {
    actual fun createEngine(): HttpClientEngine = OkHttp.create()
}