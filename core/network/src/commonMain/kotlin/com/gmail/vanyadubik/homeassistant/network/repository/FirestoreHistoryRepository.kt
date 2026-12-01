package com.gmail.vanyadubik.homeassistant.network.repository

import com.gmail.vanyadubik.homeassistant.domen.model.DailyEnergy
import com.gmail.vanyadubik.homeassistant.domen.model.HourlyDay
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.SocDay
import com.gmail.vanyadubik.homeassistant.domen.model.TodayTrace
import com.gmail.vanyadubik.homeassistant.domen.repository.HistoryBackupRepository
import com.gmail.vanyadubik.homeassistant.network.ApiException
import com.gmail.vanyadubik.homeassistant.network.FirebaseConfig
import com.gmail.vanyadubik.homeassistant.network.apiCall
import com.gmail.vanyadubik.homeassistant.network.bodyOrThrow
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * Keeps the history in the Firestore documents `users/{uid}/inverter/history` (days) and `users/{uid}/inverter/today`
 * (hourly readings and battery charge of the day) through the REST API, authorized with
 * the id token of the user. The security rules (`firestore.rules`) let a user reach only the documents under their own uid.
 */
class FirestoreHistoryRepository(
    private val httpClient: HttpClient,
    private val json: Json,
    private val config: FirebaseConfig,
) : HistoryBackupRepository {

    private val documentUrl: String
        get() = "https://firestore.googleapis.com/v1/projects/${config.projectId}/databases/${config.databaseId}/documents"

    override suspend fun load(userId: String, idToken: String): ResultState<List<DailyEnergy>> = apiCall {
        val response = httpClient.get("$documentUrl/users/$userId/inverter/history") { bearerAuth(idToken) }
        // a user who has never saved has no document yet
        if (response.status == HttpStatusCode.NotFound) return@apiCall emptyList()
        val text = response.bodyOrThrow(json) { message -> ApiException(message = "History backup failed: $message") }
        val days = json.parseToJsonElement(text).jsonObject["fields"]?.jsonObject
            ?.get(DAYS_FIELD)?.jsonObject?.get("stringValue")?.jsonPrimitive?.contentOrNull
        if (days.isNullOrBlank()) emptyList() else json.decodeFromString(ListSerializer(DailyEnergy.serializer()), days)
    }

    override suspend fun save(userId: String, idToken: String, days: List<DailyEnergy>): ResultState<Unit> = apiCall {
        val body = buildJsonObject {
            putJsonObject("fields") {
                putJsonObject(DAYS_FIELD) {
                    put("stringValue", json.encodeToString(ListSerializer(DailyEnergy.serializer()), days))
                }
            }
        }
        httpClient.patch("$documentUrl/users/$userId/inverter/history") {
            bearerAuth(idToken)
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }.bodyOrThrow(json) { message -> ApiException(message = "History backup failed: $message") }
        Unit
    }

    override suspend fun loadToday(userId: String, idToken: String): ResultState<TodayTrace> = apiCall {
        val response = httpClient.get("$documentUrl/users/$userId/inverter/today") { bearerAuth(idToken) }
        if (response.status == HttpStatusCode.NotFound) return@apiCall TodayTrace(hourly = null, soc = null)
        val text = response.bodyOrThrow(json) { message -> ApiException(message = "History backup failed: $message") }
        val fields = json.parseToJsonElement(text).jsonObject["fields"]?.jsonObject
        fun field(name: String) = fields?.get(name)?.jsonObject?.get("stringValue")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        // a part that cannot be read is dropped, the local data stays
        TodayTrace(
            hourly = field(HOURLY_FIELD)?.let { runCatching { json.decodeFromString<HourlyDay>(it) }.getOrNull() },
            soc = field(SOC_FIELD)?.let { runCatching { json.decodeFromString<SocDay>(it) }.getOrNull() },
        )
    }

    override suspend fun saveToday(userId: String, idToken: String, trace: TodayTrace): ResultState<Unit> = apiCall {
        val body = buildJsonObject {
            putJsonObject("fields") {
                trace.hourly?.let { putJsonObject(HOURLY_FIELD) { put("stringValue", json.encodeToString(it)) } }
                trace.soc?.let { putJsonObject(SOC_FIELD) { put("stringValue", json.encodeToString(it)) } }
            }
        }
        httpClient.patch("$documentUrl/users/$userId/inverter/today") {
            bearerAuth(idToken)
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }.bodyOrThrow(json) { message -> ApiException(message = "History backup failed: $message") }
        Unit
    }

    private companion object {
        const val DAYS_FIELD = "days"
        const val HOURLY_FIELD = "hourly"
        const val SOC_FIELD = "soc"
    }
}
