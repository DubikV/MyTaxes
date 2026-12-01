package com.gmail.vanyadubik.homeassistant.domen.model

data class AuthSession(
    val userId: String,
    val email: String,
    val idToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long,
)
