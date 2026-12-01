package com.gmail.vanyadubik.homeassistant.di

import com.gmail.vanyadubik.homeassistant.network.FirebaseConfig

/**
 * Fill in the values of your Firebase project (Firebase console -> Project settings -> General).
 * The Web API key is not a secret; it only identifies the project for Firebase Authentication.
 */
val firebaseConfig = FirebaseConfig(
    apiKey = "AIzaSyCMEnr9baOneYbQLJrzcmBhgq3k0fdQcug",
    projectId = "mytaxes-53780",
    // the Firestore database created for this app (the history of the inverter is copied there)
    databaseId = "homeassistant",
)
