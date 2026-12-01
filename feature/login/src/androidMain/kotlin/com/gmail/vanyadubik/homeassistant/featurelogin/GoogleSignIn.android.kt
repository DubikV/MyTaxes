package com.gmail.vanyadubik.homeassistant.featurelogin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.error_google_sign_in_failed
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

@Composable
actual fun rememberGoogleSignIn(onIdToken: (String) -> Unit, onError: (String) -> Unit): (() -> Unit)? {
    if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) return null
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnIdToken = rememberUpdatedState(onIdToken)
    val currentOnError = rememberUpdatedState(onError)

    return remember(context) {
        {
            scope.launch {
                val option = GetGoogleIdOption.Builder()
                    .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                    .setFilterByAuthorizedAccounts(false)
                    .build()
                val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                try {
                    val credential = CredentialManager.create(context).getCredential(context, request).credential
                    if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        currentOnIdToken.value(GoogleIdTokenCredential.createFrom(credential.data).idToken)
                    } else {
                        currentOnError.value(getString(Res.string.error_google_sign_in_failed))
                    }
                } catch (e: GetCredentialCancellationException) {
                    // the user closed the account chooser
                } catch (e: GetCredentialException) {
                    currentOnError.value(e.message ?: getString(Res.string.error_google_sign_in_failed))
                } catch (e: GoogleIdTokenParsingException) {
                    currentOnError.value(e.message ?: getString(Res.string.error_google_sign_in_failed))
                }
            }
            Unit
        }
    }
}
