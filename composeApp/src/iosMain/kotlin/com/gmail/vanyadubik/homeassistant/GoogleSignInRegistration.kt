package com.gmail.vanyadubik.homeassistant

import com.gmail.vanyadubik.homeassistant.featurelogin.GoogleSignInBridge

/** Receives the result of the native Google sign-in: an ID token, an error message, or both null when cancelled. */
interface GoogleSignInCallback {
    fun onResult(idToken: String?, error: String?)
}

/** Implemented in Swift with the GoogleSignIn SDK. */
interface GoogleSignInHandler {
    fun signIn(callback: GoogleSignInCallback)
}

/** Called from the iOS app at start-up when Google sign-in is configured; without it the button stays hidden. */
fun registerGoogleSignIn(handler: GoogleSignInHandler) {
    GoogleSignInBridge.start = { report ->
        handler.signIn(
            object : GoogleSignInCallback {
                override fun onResult(idToken: String?, error: String?) = report(idToken, error)
            },
        )
    }
}
