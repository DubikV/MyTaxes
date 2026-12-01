package com.gmail.vanyadubik.homeassistant.featurelogin.model

data class LoginUiState(
    val isRegister: Boolean = false,
    val isLoading: Boolean = false,
    val emailError: Boolean = false,
    val passwordError: Boolean = false,
    val actionError: String? = null,
    val errorMessage: String? = null,
)
