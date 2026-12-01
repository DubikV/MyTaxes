package com.gmail.vanyadubik.homeassistant.featurelogin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * Set by the iOS app (see `registerGoogleSignIn` in `composeApp`) once the GoogleSignIn SDK is configured.
 * The starter shows the Google account chooser and calls back with an ID token, an error message,
 * or with both null when the user cancelled.
 */
object GoogleSignInBridge {
    var start: (((String?, String?) -> Unit) -> Unit)? = null
}

@Composable
actual fun rememberGoogleSignIn(onIdToken: (String) -> Unit, onError: (String) -> Unit): (() -> Unit)? {
    val starter = GoogleSignInBridge.start ?: return null
    val currentOnIdToken = rememberUpdatedState(onIdToken)
    val currentOnError = rememberUpdatedState(onError)
    return remember(starter) {
        {
            starter { idToken, error ->
                when {
                    idToken != null -> currentOnIdToken.value(idToken)
                    error != null -> currentOnError.value(error)
                }
            }
        }
    }
}
