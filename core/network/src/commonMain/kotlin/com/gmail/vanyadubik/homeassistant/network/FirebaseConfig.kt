package com.gmail.vanyadubik.homeassistant.network

/** Firebase Web API key, project id (Firebase console -> Project settings) and the Firestore database of the app. */
data class FirebaseConfig(
    val apiKey: String,
    val projectId: String,
    val databaseId: String = DEFAULT_DATABASE_ID,
) {
    companion object {
        const val DEFAULT_DATABASE_ID = "(default)"
    }
}
