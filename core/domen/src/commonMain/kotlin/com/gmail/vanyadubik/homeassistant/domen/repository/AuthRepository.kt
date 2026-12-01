package com.gmail.vanyadubik.homeassistant.domen.repository

import com.gmail.vanyadubik.homeassistant.domen.model.AuthSession
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState

interface AuthRepository {
    suspend fun signIn(email: String, password: String): ResultState<AuthSession>
    suspend fun signUp(email: String, password: String): ResultState<AuthSession>
    /** Exchanges a Google ID token for a Firebase session. */
    suspend fun signInWithGoogle(googleIdToken: String): ResultState<AuthSession>
    suspend fun refresh(refreshToken: String): ResultState<AuthSession>
    suspend fun deleteAccount(idToken: String): ResultState<Unit>
}
