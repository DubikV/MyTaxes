package com.gmail.vanyadubik.homeassistant.featurelogin

import androidx.compose.runtime.Composable

/**
 * Returns an action that shows the Google account chooser and reports the Google ID token,
 * or null when Google sign-in is not available on this platform or not configured.
 * A cancelled chooser reports nothing.
 */
@Composable
expect fun rememberGoogleSignIn(onIdToken: (String) -> Unit, onError: (String) -> Unit): (() -> Unit)?
