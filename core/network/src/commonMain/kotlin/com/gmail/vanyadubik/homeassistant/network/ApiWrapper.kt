package com.gmail.vanyadubik.homeassistant.network

import com.gmail.vanyadubik.homeassistant.common.logger.LogE
import com.gmail.vanyadubik.homeassistant.common.utils.PlatformConfig.isDebugBuild
import com.gmail.vanyadubik.homeassistant.domen.model.ErrorCode
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** [message] is in English, for the log; the screen says what [code] stands for (with [args]) in the language of the user. */
class ApiException(
    val title: String? = null,
    message: String,
    val code: ErrorCode? = null,
    val args: List<String> = emptyList(),
) : Exception(message)

suspend fun <T> apiCall(block: suspend () -> T): ResultState<T> = withContext(Dispatchers.IO) {
    try {
        ResultState.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: ApiException) {
        if (isDebugBuild()) {
            LogE("ApiCall", "ApiException: ${e.message}", e)
        }
        ResultState.Error(title = e.title, message = e.message, throwable = e, code = e.code, args = e.args)
    } catch (e: HttpRequestTimeoutException) {
        if (isDebugBuild()) {
            LogE("ApiCall", "HttpRequestTimeoutException: ${e.message}", e)
        }
        ResultState.Error(message = "Request timed out. Please try again.", throwable = e, code = ErrorCode.RequestTimeout)
    } catch (e: IOException) {
        if (isDebugBuild()) {
            LogE("ApiCall", "IOException: ${e.message}", e)
        }
        ResultState.Error(message = "Network connection failed. Check your internet.", throwable = e, code = ErrorCode.NoConnection)
    } catch (e: Exception) {
        if (isDebugBuild()) {
            LogE("ApiCall", "Exception: ${e.message}", e)
        }
        ResultState.Error(
            message = e.message ?: "Unknown error occurred",
            throwable = e,
            code = if (e.message == null) ErrorCode.Unknown else null,
        )
    }
}

/** Returns the body of a successful response or throws [ApiException] with the server message. */
suspend fun HttpResponse.bodyOrThrow(json: Json, errorMapper: (String?) -> ApiException): String {
    val text = bodyAsText()
    if (status.isSuccess()) return text
    val serverMessage = runCatching {
        json.parseToJsonElement(text).jsonObject["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
    }.getOrNull()
    throw errorMapper(serverMessage ?: "HTTP ${status.value}")
}

fun JsonObject.string(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull
