package com.gmail.vanyadubik.homeassistant.network.di

import com.gmail.vanyadubik.homeassistant.common.logger.LogI
import com.gmail.vanyadubik.homeassistant.common.utils.PlatformConfig.isDebugBuild
import com.gmail.vanyadubik.homeassistant.domen.repository.AuthRepository
import com.gmail.vanyadubik.homeassistant.domen.repository.DeyeCloudRepository
import com.gmail.vanyadubik.homeassistant.domen.repository.InverterRepository
import com.gmail.vanyadubik.homeassistant.network.FirebaseConfig
import com.gmail.vanyadubik.homeassistant.network.HttpEngineFactory
import com.gmail.vanyadubik.homeassistant.network.repository.AuthRepositoryImpl
import com.gmail.vanyadubik.homeassistant.network.repository.DeyeCloudRepositoryImpl
import com.gmail.vanyadubik.homeassistant.network.repository.InverterRepositoryImpl
import io.ktor.client.HttpClient
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.SIMPLE
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

import com.gmail.vanyadubik.homeassistant.domen.repository.ThermostatRepository
import com.gmail.vanyadubik.homeassistant.network.repository.ThermostatRepositoryImpl
import com.gmail.vanyadubik.homeassistant.network.thermostat.TuyaCloudClient
import com.gmail.vanyadubik.homeassistant.domen.repository.NvrRepository
import com.gmail.vanyadubik.homeassistant.domen.repository.SmartDeviceRepository
import com.gmail.vanyadubik.homeassistant.network.repository.SmartDeviceRepositoryImpl
import com.gmail.vanyadubik.homeassistant.network.smartdevice.CozyLifeClient
import com.gmail.vanyadubik.homeassistant.network.nvr.HikvisionIsapiClient
import com.gmail.vanyadubik.homeassistant.network.repository.NvrRepositoryImpl
import com.gmail.vanyadubik.homeassistant.domen.repository.HistoryBackupRepository
import com.gmail.vanyadubik.homeassistant.network.repository.FirestoreHistoryRepository

fun networkModule(
    firebaseConfig: FirebaseConfig,
    enableNetworkLogs: Boolean = isDebugBuild(),
) = module {

    single { createJson() }
    single { firebaseConfig }
    single { createHttpClient(enableNetworkLogs = enableNetworkLogs, json = get()) }
    singleOf(::TuyaCloudClient)
    singleOf(::HikvisionIsapiClient)
    singleOf(::CozyLifeClient)

    singleOf(::AuthRepositoryImpl).bind(AuthRepository::class)
    singleOf(::InverterRepositoryImpl).bind(InverterRepository::class)
    singleOf(::DeyeCloudRepositoryImpl).bind(DeyeCloudRepository::class)
    singleOf(::ThermostatRepositoryImpl).bind(ThermostatRepository::class)
    singleOf(::NvrRepositoryImpl).bind(NvrRepository::class)
    singleOf(::SmartDeviceRepositoryImpl).bind(SmartDeviceRepository::class)
    singleOf(::FirestoreHistoryRepository).bind(HistoryBackupRepository::class)
}

fun createHttpClient(
    enableNetworkLogs: Boolean,
    json: Json,
) = HttpClient(HttpEngineFactory().createEngine()) {
    install(ContentNegotiation) {
        json(json, contentType = ContentType.Any)
    }

    HttpResponseValidator {
        handleResponseExceptionWithRequest { cause, request ->
            if (isDebugBuild()) {
                LogI("HttpClient", "Request error on ${request.url}: ${cause.message}")
            }
        }
    }

    install(DefaultRequest) {
        header("Accept", "application/json")
    }

    if (enableNetworkLogs) {
        install(Logging) {
            logger = Logger.SIMPLE
            level = LogLevel.HEADERS
        }
    }

    install(HttpTimeout) {
        requestTimeoutMillis = 30000
        connectTimeoutMillis = 15000
        socketTimeoutMillis = 30000
    }
}

fun createJson() = Json {
    isLenient = true
    ignoreUnknownKeys = true
    coerceInputValues = true
    encodeDefaults = true
}
