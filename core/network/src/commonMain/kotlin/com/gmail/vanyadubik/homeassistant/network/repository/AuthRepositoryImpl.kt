package com.gmail.vanyadubik.homeassistant.network.repository

import com.gmail.vanyadubik.homeassistant.domen.model.AuthSession
import com.gmail.vanyadubik.homeassistant.domen.model.ErrorCode
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.repository.AuthRepository
import com.gmail.vanyadubik.homeassistant.domen.usecase.AuthUseCase
import com.gmail.vanyadubik.homeassistant.network.ApiException
import com.gmail.vanyadubik.homeassistant.network.FirebaseConfig
import com.gmail.vanyadubik.homeassistant.network.apiCall
import com.gmail.vanyadubik.homeassistant.network.bodyOrThrow
import com.gmail.vanyadubik.homeassistant.network.dto.AuthResponse
import com.gmail.vanyadubik.homeassistant.network.dto.DeleteAccountRequest
import com.gmail.vanyadubik.homeassistant.network.dto.EmailPasswordRequest
import com.gmail.vanyadubik.homeassistant.network.dto.IdpSignInRequest
import com.gmail.vanyadubik.homeassistant.network.dto.RefreshResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.parameters
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** Firebase Authentication through the Identity Toolkit REST API. */
@OptIn(ExperimentalTime::class)
class AuthRepositoryImpl(
    private val httpClient: HttpClient,
    private val json: Json,
    private val config: FirebaseConfig,
) : AuthRepository {

    override suspend fun signIn(email: String, password: String): ResultState<AuthSession> =
        authenticate("accounts:signInWithPassword", email, password)

    override suspend fun signUp(email: String, password: String): ResultState<AuthSession> =
        authenticate("accounts:signUp", email, password)

    override suspend fun signInWithGoogle(googleIdToken: String): ResultState<AuthSession> = apiCall {
        val request = IdpSignInRequest(postBody = "id_token=$googleIdToken&providerId=google.com")
        val text = httpClient.post("$IDENTITY_URL/accounts:signInWithIdp") {
            parameter("key", config.apiKey)
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(IdpSignInRequest.serializer(), request))
        }.bodyOrThrow(json) { code -> authException(code) }
        val response = json.decodeFromString<AuthResponse>(text)
        AuthSession(
            userId = response.localId,
            email = response.email.orEmpty(),
            idToken = response.idToken,
            refreshToken = response.refreshToken,
            expiresAtMillis = expiresAt(response.expiresIn),
        )
    }

    override suspend fun refresh(refreshToken: String): ResultState<AuthSession> = apiCall {
        val text = httpClient.submitForm(
            url = "$SECURE_TOKEN_URL/token",
            formParameters = parameters {
                append("grant_type", "refresh_token")
                append("refresh_token", refreshToken)
            }
        ) {
            parameter("key", config.apiKey)
        }.bodyOrThrow(json) { code ->
            if (code in SESSION_ERRORS) {
                ApiException(
                    title = AuthUseCase.SESSION_EXPIRED,
                    message = "Session expired. Please sign in again.",
                    code = ErrorCode.SessionExpired,
                )
            } else {
                authException(code)
            }
        }
        val response = json.decodeFromString<RefreshResponse>(text)
        AuthSession(
            userId = response.userId,
            email = "",
            idToken = response.idToken,
            refreshToken = response.refreshToken,
            expiresAtMillis = expiresAt(response.expiresIn),
        )
    }

    override suspend fun deleteAccount(idToken: String): ResultState<Unit> = apiCall {
        httpClient.post("$IDENTITY_URL/accounts:delete") {
            parameter("key", config.apiKey)
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(DeleteAccountRequest.serializer(), DeleteAccountRequest(idToken)))
        }.bodyOrThrow(json) { code -> authException(code) }
        Unit
    }

    private suspend fun authenticate(path: String, email: String, password: String): ResultState<AuthSession> =
        apiCall {
            val text = httpClient.post("$IDENTITY_URL/$path") {
                parameter("key", config.apiKey)
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(EmailPasswordRequest.serializer(), EmailPasswordRequest(email, password)))
            }.bodyOrThrow(json) { code -> authException(code) }
            val response = json.decodeFromString<AuthResponse>(text)
            AuthSession(
                userId = response.localId,
                email = response.email ?: email,
                idToken = response.idToken,
                refreshToken = response.refreshToken,
                expiresAtMillis = expiresAt(response.expiresIn),
            )
        }

    private fun expiresAt(expiresInSeconds: String) =
        Clock.System.now().toEpochMilliseconds() + (expiresInSeconds.toLongOrNull() ?: 3600L) * 1000

    /** The error of Firebase as an exception the screen can translate; a code that is not known is shown as it came. */
    private fun authException(code: String?): ApiException = when {
        code == null -> ApiException(message = "Authentication failed", code = ErrorCode.AuthFailed)
        code.startsWith("EMAIL_EXISTS") ->
            ApiException(message = "An account with this email already exists", code = ErrorCode.AuthEmailExists)
        code.startsWith("INVALID_LOGIN_CREDENTIALS") ||
            code.startsWith("INVALID_PASSWORD") ||
            code.startsWith("EMAIL_NOT_FOUND") -> ApiException(message = "Wrong email or password", code = ErrorCode.AuthWrongCredentials)
        code.startsWith("INVALID_EMAIL") ->
            ApiException(message = "Invalid email address", code = ErrorCode.AuthInvalidEmail)
        code.startsWith("WEAK_PASSWORD") ->
            ApiException(message = "Password must be at least 6 characters", code = ErrorCode.AuthWeakPassword)
        code.startsWith("CREDENTIAL_TOO_OLD_LOGIN_AGAIN") || code.startsWith("TOKEN_EXPIRED") ->
            ApiException(message = "Please sign in again to delete the account", code = ErrorCode.AuthReloginToDelete)
        code.startsWith("USER_DISABLED") ->
            ApiException(message = "This account has been disabled", code = ErrorCode.AuthAccountDisabled)
        code.startsWith("INVALID_IDP_RESPONSE") || code.startsWith("OPERATION_NOT_ALLOWED") ->
            ApiException(message = "Google sign-in is not enabled for this Firebase project", code = ErrorCode.AuthGoogleNotEnabled)
        code.startsWith("TOO_MANY_ATTEMPTS") ->
            ApiException(message = "Too many attempts. Try again later", code = ErrorCode.AuthTooManyAttempts)
        code.startsWith("API_KEY") || code.contains("API key") ->
            ApiException(message = "Invalid Firebase API key. Check FirebaseSettings", code = ErrorCode.AuthInvalidApiKey)
        else -> ApiException(message = code)
    }

    private companion object {
        const val IDENTITY_URL = "https://identitytoolkit.googleapis.com/v1"
        const val SECURE_TOKEN_URL = "https://securetoken.googleapis.com/v1"
        val SESSION_ERRORS = listOf("TOKEN_EXPIRED", "USER_DISABLED", "USER_NOT_FOUND", "INVALID_REFRESH_TOKEN")
    }
}
