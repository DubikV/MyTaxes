package com.gmail.vanyadubik.homeassistant.network.thermostat

import com.gmail.vanyadubik.homeassistant.common.logger.LogI
import com.gmail.vanyadubik.homeassistant.common.utils.PlatformConfig.isDebugBuild
import com.gmail.vanyadubik.homeassistant.common.utils.hmacSha256Hex
import com.gmail.vanyadubik.homeassistant.common.utils.sha256Hex
import com.gmail.vanyadubik.homeassistant.domen.model.CloudRegion
import com.gmail.vanyadubik.homeassistant.domen.model.ErrorCode
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.ThermostatMode
import com.gmail.vanyadubik.homeassistant.domen.model.ThermostatSnapshot
import com.gmail.vanyadubik.homeassistant.network.ApiException
import com.gmail.vanyadubik.homeassistant.network.apiCall
import com.gmail.vanyadubik.homeassistant.network.string
import com.gmail.vanyadubik.homeassistant.network.tuyaClientId
import com.gmail.vanyadubik.homeassistant.network.tuyaClientSecret
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private const val EMPTY_BODY_SHA256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"

/**
 * Engo / Tuya Cloud OpenAPI client.
 * Connects to Tuya Cloud REST API endpoints for Engo Smart / Smart Life accounts,
 * fetches thermostat status (current temp, set temp, heating state, mode),
 * and issues temperature / mode control commands.
 */
@OptIn(ExperimentalTime::class)
class TuyaCloudClient(
    private val httpClient: HttpClient,
    private val json: Json,
) {
    private class Session(
        val clientId: String,
        val secret: String,
        val email: String,
        val token: String,
        val uid: String?,
        val expiresAtMs: Long,
        val deviceId: String?,
    )

    private val mutex = Mutex()
    private var session: Session? = null

    private fun getBaseUrl(region: CloudRegion): String = when (region) {
        CloudRegion.Eu -> "https://openapi.tuyaeu.com"
        CloudRegion.Us -> "https://openapi.tuyaus.com"
    }

    private fun calcSign(
        clientId: String,
        secret: String,
        token: String = "",
        t: String,
        method: String = "GET",
        pathAndQuery: String,
        bodySha256: String = EMPTY_BODY_SHA256,
    ): String {
        val stringToSign = "$method\n$bodySha256\n\n$pathAndQuery"
        val signStr = clientId + token + t + stringToSign
        return hmacSha256Hex(secret, signStr).uppercase()
    }

    suspend fun getThermostatStatus(
        region: CloudRegion,
        clientId: String,
        clientSecret: String,
        deviceId: String = "",
        email: String,
        passwordHash: String,
    ): ResultState<ThermostatSnapshot> = mutex.withLock {
        apiCall {
            val currentSession = getOrRefreshToken(region, clientId, clientSecret, deviceId, email, passwordHash)
            fetchDeviceStatus(region, currentSession)
        }
    }

    suspend fun setTargetTemperature(
        region: CloudRegion,
        clientId: String,
        clientSecret: String,
        deviceId: String = "",
        email: String,
        passwordHash: String,
        temperature: Double,
    ): ResultState<Boolean> = mutex.withLock {
        apiCall {
            val currentSession = getOrRefreshToken(region, clientId, clientSecret, deviceId, email, passwordHash)
            sendDeviceCommand(
                region = region,
                session = currentSession,
                code = "temp_set",
                value = (temperature * 10).toInt(),
            )
        }
    }

    suspend fun setHvacMode(
        region: CloudRegion,
        clientId: String,
        clientSecret: String,
        deviceId: String = "",
        email: String,
        passwordHash: String,
        mode: ThermostatMode,
    ): ResultState<Boolean> = mutex.withLock {
        apiCall {
            val currentSession = getOrRefreshToken(region, clientId, clientSecret, deviceId, email, passwordHash)
            val modeStr = when (mode) {
                ThermostatMode.Heat -> "heat"
                ThermostatMode.Auto -> "auto"
                ThermostatMode.Eco -> "eco"
                ThermostatMode.Off -> "off"
            }
            sendDeviceCommand(
                region = region,
                session = currentSession,
                code = "mode",
                value = modeStr,
            )
        }
    }

    private suspend fun getOrRefreshToken(
        region: CloudRegion,
        clientIdInput: String,
        clientSecretInput: String,
        deviceIdInput: String,
        email: String,
        passwordHash: String,
    ): Session {
        val s = session
        val now = Clock.System.now().toEpochMilliseconds()
        if (s != null && s.email == email && s.expiresAtMs > now + 60_000L) {
            return s
        }

        val baseUrl = getBaseUrl(region)
        val t = now.toString()

        val activeClientId = if (clientIdInput.isNotBlank()) clientIdInput.trim() else tuyaClientId()
        val activeSecret = if (clientSecretInput.isNotBlank()) clientSecretInput.trim() else tuyaClientSecret()
        val pathAndQuery = "/v1.0/token?grant_type=1"
        val sign = calcSign(
            clientId = activeClientId,
            secret = activeSecret,
            t = t,
            method = "GET",
            pathAndQuery = pathAndQuery,
        )

        val url = "$baseUrl$pathAndQuery"
        val response = httpClient.get(url) {
            header("client_id", activeClientId)
            header("sign", sign)
            header("t", t)
            header("sign_method", "HMAC-SHA256")
            header("Content-Type", "application/json")
        }

        val text = response.bodyAsText()
        if (isDebugBuild()) {
            LogI("TuyaCloudClient", "Token response: $text")
        }

        if (!response.status.isSuccess()) {
            throw ApiException(
                message = "Engo Cloud token request failed: HTTP ${response.status.value}",
                code = ErrorCode.TuyaTokenFailed,
                args = listOf(response.status.value.toString()),
            )
        }

        val jsonElement = json.parseToJsonElement(text).jsonObject
        val success = jsonElement["success"]?.jsonPrimitive?.booleanOrNull ?: false
        if (!success) {
            val msg = jsonElement["msg"]?.jsonPrimitive?.contentOrNull
            // a message of the cloud is shown as it came; without one the screen says it itself
            throw ApiException(
                message = msg ?: "Failed to authenticate with Engo Cloud",
                code = if (msg == null) ErrorCode.TuyaAuthFailed else null,
            )
        }

        val resultObj = jsonElement["result"]?.jsonObject
        val token = resultObj?.string("access_token") ?: throw ApiException(message = "Engo Cloud did not return access token", code = ErrorCode.TuyaNoToken)
        val uid = resultObj.string("uid")
        val expireTime = (resultObj["expire_time"]?.jsonPrimitive?.doubleOrNull ?: 7200.0).toLong() * 1000L
        val expiresAtMs = now + expireTime

        // Fetch device list or use explicit deviceId
        val deviceId = if (deviceIdInput.isNotBlank()) {
            deviceIdInput.trim()
        } else {
            fetchFirstThermostatDeviceId(baseUrl, activeClientId, activeSecret, token, uid)
        }

        val newSession = Session(
            clientId = activeClientId,
            secret = activeSecret,
            email = email,
            token = token,
            uid = uid,
            expiresAtMs = expiresAtMs,
            deviceId = deviceId,
        )
        session = newSession
        return newSession
    }

    private suspend fun fetchFirstThermostatDeviceId(
        baseUrl: String,
        clientId: String,
        secret: String,
        token: String,
        uid: String?,
    ): String? {
        val endpoints = listOfNotNull(
            if (!uid.isNullOrBlank()) "/v1.0/users/$uid/devices" else null,
            "/v1.0/devices",
            "/v1.0/iot-03/devices",
        )

        for (pathAndQuery in endpoints) {
            val url = "$baseUrl$pathAndQuery"
            val t = Clock.System.now().toEpochMilliseconds().toString()
            val sign = calcSign(
                clientId = clientId,
                secret = secret,
                token = token,
                t = t,
                method = "GET",
                pathAndQuery = pathAndQuery,
            )

            val response = runCatching {
                httpClient.get(url) {
                    header("client_id", clientId)
                    header("access_token", token)
                    header("sign", sign)
                    header("t", t)
                    header("sign_method", "HMAC-SHA256")
                }
            }.getOrNull() ?: continue

            if (!response.status.isSuccess()) continue
            val text = response.bodyAsText()
            if (isDebugBuild()) {
                LogI("TuyaCloudClient", "Device list response ($pathAndQuery): $text")
            }

            val jsonElement = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: continue
            val resultEl = jsonElement["result"] ?: continue

            val devicesArray: JsonArray? = when (resultEl) {
                is JsonArray -> resultEl
                is JsonObject -> (resultEl["list"] as? JsonArray)
                    ?: (resultEl["devices"] as? JsonArray)
                    ?: (resultEl["result"] as? JsonArray)
                else -> null
            }

            if (devicesArray.isNullOrEmpty()) continue

            // First pass: try finding category matching thermostat ('wk' or containing 'thermo'/'climate')
            for (dev in devicesArray) {
                val devObj = dev.jsonObject
                val id = devObj.string("id") ?: devObj.string("device_id")
                val category = devObj.string("category")?.lowercase()
                if (id != null && (category == "wk" || category?.contains("thermo") == true || category?.contains("climate") == true)) {
                    return id
                }
            }

            // Second pass: return first device in the list
            val firstId = devicesArray.firstOrNull()?.jsonObject?.let { it.string("id") ?: it.string("device_id") }
            if (firstId != null) return firstId
        }

        return null
    }

    private suspend fun fetchDeviceStatus(
        region: CloudRegion,
        session: Session,
    ): ThermostatSnapshot {
        val deviceId = session.deviceId
        if (deviceId.isNullOrBlank()) {
            throw ApiException(
                message = "Enter the Device ID in the thermostat settings (from the Engo Smart app or iot.tuya.com)",
                code = ErrorCode.ThermostatDeviceIdMissing,
            )
        }
        val baseUrl = getBaseUrl(region)
        val statusEndpoints = listOf(
            "/v2.0/cloud/thing/$deviceId/shadow/properties",
            "/v2.0/cloud/thing/$deviceId",
            "/v1.0/devices/$deviceId/status",
            "/v1.0/devices/$deviceId",
        )

        var lastError: ApiException? = null

        for (pathAndQuery in statusEndpoints) {
            val url = "$baseUrl$pathAndQuery"
            val t = Clock.System.now().toEpochMilliseconds().toString()
            val sign = calcSign(
                clientId = session.clientId,
                secret = session.secret,
                token = session.token,
                t = t,
                method = "GET",
                pathAndQuery = pathAndQuery,
            )

            val response = runCatching {
                httpClient.get(url) {
                    header("client_id", session.clientId)
                    header("access_token", session.token)
                    header("sign", sign)
                    header("t", t)
                    header("sign_method", "HMAC-SHA256")
                }
            }.getOrNull() ?: continue

            if (!response.status.isSuccess()) continue
            val text = response.bodyAsText()
            if (isDebugBuild()) {
                LogI("TuyaCloudClient", "Device status response ($pathAndQuery): $text")
            }

            val jsonElement = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: continue
            val success = jsonElement["success"]?.jsonPrimitive?.booleanOrNull ?: false
            if (!success) {
                val code = jsonElement["code"]?.jsonPrimitive?.contentOrNull ?: ""
                val msg = jsonElement["msg"]?.jsonPrimitive?.contentOrNull ?: "Error $code"
                lastError = when (code) {
                    // the device does not belong to the Cloud project
                    "40001900", "1106" -> ApiException(
                        message = "Tuya API ($msg / code $code): the device is not linked to the Cloud project",
                        code = ErrorCode.TuyaNoPermission,
                        args = listOf(msg, code),
                    )
                    else -> ApiException(
                        message = "Tuya Cloud: $msg (code $code)",
                        code = ErrorCode.TuyaCloudError,
                        args = listOf(msg, code),
                    )
                }
                continue
            }

            val resultEl = jsonElement["result"] ?: continue
            val statusList: JsonArray? = when (resultEl) {
                is JsonArray -> resultEl
                is JsonObject -> (resultEl["properties"] as? JsonArray)
                    ?: (resultEl["status"] as? JsonArray)
                    ?: (resultEl["result"] as? JsonArray)
                else -> null
            }

            if (statusList.isNullOrEmpty()) continue

            var currentTemp = 21.5
            var targetTemp = 22.0
            var isHeating = false
            var mode = ThermostatMode.Heat

            for (item in statusList) {
                val dp = item.jsonObject
                val dpCode = dp.string("code")?.lowercase() ?: continue
                val valPrim = dp["value"]?.jsonPrimitive

                when {
                    dpCode == "temp_current" || dpCode == "current_temp" || dpCode == "16" -> {
                        val raw = valPrim?.doubleOrNull ?: continue
                        currentTemp = if (raw > 100) raw / 10.0 else raw
                    }
                    dpCode == "temp_set" || dpCode == "target_temp" || dpCode == "18" -> {
                        val raw = valPrim?.doubleOrNull ?: continue
                        targetTemp = if (raw > 100) raw / 10.0 else raw
                    }
                    dpCode == "work_state" || dpCode == "heating" || dpCode == "is_heating" -> {
                        val rawStr = valPrim?.contentOrNull?.lowercase()
                        val rawBool = valPrim?.booleanOrNull ?: false
                        isHeating = rawBool || rawStr == "heating" || rawStr == "heat"
                    }
                    dpCode == "mode" || dpCode == "work_mode" -> {
                        val modeStr = valPrim?.contentOrNull?.lowercase() ?: ""
                        mode = when (modeStr) {
                            "heat" -> ThermostatMode.Heat
                            "auto" -> ThermostatMode.Auto
                            "eco" -> ThermostatMode.Eco
                            else -> ThermostatMode.Off
                        }
                    }
                }
            }

            return ThermostatSnapshot(
                currentTemperature = currentTemp,
                targetTemperature = targetTemp,
                isHeating = isHeating,
                mode = mode,
            )
        }

        throw lastError ?: ApiException(message = "Failed to read thermostat status from Engo Cloud", code = ErrorCode.ThermostatReadFailed)
    }

    private suspend fun sendDeviceCommand(
        region: CloudRegion,
        session: Session,
        code: String,
        value: Any,
    ): Boolean {
        val deviceId = session.deviceId
            ?: throw ApiException(message = "No thermostat device found in this Engo Cloud account", code = ErrorCode.ThermostatNoDevice)
        val baseUrl = getBaseUrl(region)
        val pathAndQuery = "/v1.0/devices/$deviceId/commands"
        val url = "$baseUrl$pathAndQuery"
        val t = Clock.System.now().toEpochMilliseconds().toString()

        val bodyJson = buildJsonObject {
            put("commands", buildJsonObject {
                put("code", code)
                put("value", value.toString())
            })
        }
        val bodySha256 = sha256Hex(bodyJson.toString())
        val sign = calcSign(
            clientId = session.clientId,
            secret = session.secret,
            token = session.token,
            t = t,
            method = "POST",
            pathAndQuery = pathAndQuery,
            bodySha256 = bodySha256,
        )

        val response = httpClient.post(url) {
            header("client_id", session.clientId)
            header("access_token", session.token)
            header("sign", sign)
            header("t", t)
            header("sign_method", "HMAC-SHA256")
            contentType(ContentType.Application.Json)
            setBody(bodyJson.toString())
        }
        if (!response.status.isSuccess()) {
            throw ApiException(
                message = "HTTP ${response.status.value} sending thermostat command",
                code = ErrorCode.ThermostatCommandFailed,
                args = listOf(response.status.value.toString()),
            )
        }
        return true
    }
}
