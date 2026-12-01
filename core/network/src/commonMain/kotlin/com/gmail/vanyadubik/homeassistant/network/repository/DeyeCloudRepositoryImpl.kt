package com.gmail.vanyadubik.homeassistant.network.repository

import com.gmail.vanyadubik.homeassistant.domen.model.CloudConnection
import com.gmail.vanyadubik.homeassistant.domen.model.ErrorCode
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSnapshot
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.repository.DeyeCloudRepository
import com.gmail.vanyadubik.homeassistant.network.ApiException
import com.gmail.vanyadubik.homeassistant.network.apiCall
import com.gmail.vanyadubik.homeassistant.network.deyeAppId
import com.gmail.vanyadubik.homeassistant.network.deyeAppSecret
import com.gmail.vanyadubik.homeassistant.network.bodyOrThrow
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Deye Cloud OpenAPI client. It reads the first station of the account:
 * `station/latest` for the powers and the battery charge, `station/history` for the energy of the day.
 * The field names follow the community integration hass-deyecloud and were not checked against the official documentation.
 */
@OptIn(ExperimentalTime::class)
class DeyeCloudRepositoryImpl(
    private val httpClient: HttpClient,
    private val json: Json,
) : DeyeCloudRepository {

    private class Session(val key: String, val token: String, val expiresAtMs: Long, val stationId: Long)

    private class DailyEnergy(val date: String, val fetchedAtMs: Long, val pv: Double, val load: Double, val importKwh: Double, val exportKwh: Double)

    private val mutex = Mutex()
    private var session: Session? = null
    private var daily: DailyEnergy? = null

    override val isAppConfigured: Boolean get() = deyeAppId().isNotBlank() && deyeAppSecret().isNotBlank()

    override suspend fun readSnapshot(connection: CloudConnection): ResultState<InverterSnapshot> = mutex.withLock {
        if (!isAppConfigured) {
            return@withLock ResultState.Error(
                message = "Deye Cloud App ID and App Secret are not set in this build",
                code = ErrorCode.DeyeAppNotConfigured,
            )
        }
        apiCall {
            try {
                read(connection, forceNewSession = false)
            } catch (e: ApiException) {
                // an expired or revoked token looks like any other API error, so log in again once
                if (session == null) throw e
                session = null
                read(connection, forceNewSession = true)
            }
        }
    }

    private suspend fun read(connection: CloudConnection, forceNewSession: Boolean): InverterSnapshot {
        val current = session?.takeIf { !forceNewSession && it.isValidFor(connection) } ?: login(connection)
        val latest = post(connection, "station/latest", current.token, buildJsonObject { put("stationId", current.stationId) })
        val energy = dailyEnergy(connection, current)

        val purchase = latest.number("purchasePower") ?: 0.0
        val feedIn = abs(latest.number("gridPower") ?: 0.0)
        val charge = latest.number("chargePower") ?: 0.0
        val discharge = latest.number("dischargePower") ?: 0.0
        return InverterSnapshot(
            pvPowerW = (latest.number("generationPower") ?: 0.0).toInt(),
            gridPowerW = (if (purchase > 0) purchase else -feedIn).toInt(),
            loadPowerW = (latest.number("consumptionPower") ?: 0.0).toInt(),
            batteryPowerW = (charge - discharge).toInt(),
            batterySoc = (latest.number("batterySOC", "batterySoc") ?: 0.0).toInt().coerceIn(0, 100),
            batteryVoltage = null,
            batteryCurrent = null,
            batteryTempC = null,
            gridVoltages = emptyList(),
            dailyPvKwh = energy.pv,
            dailyLoadKwh = energy.load,
            dailyImportKwh = energy.importKwh,
            dailyExportKwh = energy.exportKwh,
        )
    }

    private suspend fun login(connection: CloudConnection): Session {
        val tokenResponse = request(connection, "account/token", token = null, appId = deyeAppId(), body = buildJsonObject {
            put("appSecret", deyeAppSecret())
            put("email", connection.email)
            put("password", connection.passwordHash)
        })
        val token = tokenResponse.string("accessToken") ?: throw ApiException(message = "Deye Cloud did not return an access token", code = ErrorCode.DeyeNoToken)
        val stations = post(connection, "station/list", token, buildJsonObject {
            put("page", 1)
            put("size", 20)
        })
        val station = (stations["stationList"] as? JsonArray)?.firstOrNull()?.jsonObject
            ?: throw ApiException(message = "No stations found in this Deye Cloud account", code = ErrorCode.DeyeNoStations)
        val stationId = station["id"]?.jsonPrimitive?.longOrNull ?: station["stationId"]?.jsonPrimitive?.longOrNull
            ?: throw ApiException(message = "Station without an id in the Deye Cloud response", code = ErrorCode.DeyeStationWithoutId)
        return Session(sessionKey(connection), token, nowMs() + TOKEN_LIFETIME_MS, stationId).also { session = it }
    }

    private suspend fun dailyEnergy(connection: CloudConnection, session: Session): DailyEnergy {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault()).toString()
        val cached = daily
        if (cached != null && cached.date == today && nowMs() - cached.fetchedAtMs < DAILY_CACHE_MS) return cached
        val fresh = runCatching {
            val history = post(connection, "station/history", session.token, buildJsonObject {
                put("stationId", session.stationId)
                put("granularity", DAILY_GRANULARITY)
                put("startAt", today)
                put("endAt", today)
            })
            val item = (history["stationDataItems"] as? JsonArray)?.firstOrNull()?.jsonObject
            DailyEnergy(
                date = today,
                fetchedAtMs = nowMs(),
                pv = item?.number("generationValue") ?: 0.0,
                load = item?.number("consumptionValue") ?: 0.0,
                importKwh = item?.number("purchaseValue") ?: 0.0,
                exportKwh = item?.number("gridValue") ?: 0.0,
            )
        }.getOrNull()
        // a failed history request must not zero the totals of today
        return (fresh ?: cached?.takeIf { it.date == today } ?: DailyEnergy(today, nowMs(), 0.0, 0.0, 0.0, 0.0)).also { daily = it }
    }

    private suspend fun post(connection: CloudConnection, path: String, token: String, body: JsonObject): JsonObject =
        request(connection, path, token, appId = null, body = body)

    private suspend fun request(connection: CloudConnection, path: String, token: String?, appId: String?, body: JsonObject): JsonObject {
        val text = httpClient.post("${connection.region.baseUrl}/$path") {
            if (appId != null) parameter("appId", appId)
            if (token != null) header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }.bodyOrThrow(json) { reason ->
            ApiException(
                message = "Deye Cloud: ${reason ?: "request failed"}",
                code = ErrorCode.DeyeRequestFailed,
                args = listOfNotNull(reason),
            )
        }
        val response = json.parseToJsonElement(text).jsonObject
        if (response["success"]?.jsonPrimitive?.booleanOrNull != true) {
            val reason = response.string("msg")
            throw ApiException(
                message = reason ?: "Deye Cloud request failed",
                code = ErrorCode.DeyeRequestFailed,
                args = listOfNotNull(reason),
            )
        }
        return response
    }

    private fun Session.isValidFor(connection: CloudConnection) = key == sessionKey(connection) && expiresAtMs > nowMs()

    private fun sessionKey(c: CloudConnection) = "${c.region}|${c.email}|${c.passwordHash}"

    private fun nowMs() = Clock.System.now().toEpochMilliseconds()

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

    /** The first of [keys] present as a number; the API sends numbers either as JSON numbers or as strings. */
    private fun JsonObject.number(vararg keys: String): Double? =
        keys.firstNotNullOfOrNull { key -> (this[key] as? JsonPrimitive)?.doubleOrNull }

    private companion object {
        const val TOKEN_LIFETIME_MS = 25 * 60 * 1000L
        const val DAILY_CACHE_MS = 10 * 60 * 1000L
        const val DAILY_GRANULARITY = 2
    }
}
