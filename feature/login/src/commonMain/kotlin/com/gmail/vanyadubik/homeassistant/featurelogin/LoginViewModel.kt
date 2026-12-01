package com.gmail.vanyadubik.homeassistant.featurelogin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gmail.vanyadubik.homeassistant.commonui.utils.localizedMessage
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.usecase.AuthUseCase
import com.gmail.vanyadubik.homeassistant.featurelogin.model.LoginUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.error
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

class LoginViewModel(
    private val authUseCase: AuthUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    private var lastAction: (() -> Unit)? = null

    fun toggleMode() = _state.update { it.copy(isRegister = !it.isRegister, actionError = null) }

    fun submit(email: String, password: String) {
        if (_state.value.isLoading) return
        val emailEmpty = email.isBlank()
        val passwordEmpty = password.isEmpty()
        if (emailEmpty || passwordEmpty) {
            _state.update { it.copy(emailError = emailEmpty, passwordError = passwordEmpty) }
            return
        }
        lastAction = { submit(email, password) }
        _state.update { it.copy(isLoading = true, actionError = null) }
        viewModelScope.launch {
            val result = if (_state.value.isRegister) authUseCase.signUp(email, password) else authUseCase.signIn(email, password)
            val error = errorText(result)
            _state.update { it.copy(isLoading = false, actionError = error) }
        }
    }

    fun signInWithGoogle(idToken: String) {
        if (_state.value.isLoading) return
        lastAction = null
        _state.update { it.copy(isLoading = true, actionError = null) }
        viewModelScope.launch {
            val result = authUseCase.signInWithGoogle(idToken)
            val error = errorText(result)
            _state.update { it.copy(isLoading = false, errorMessage = error) }
        }
    }

    /** The error of a request in the language of the user, null when it succeeded. */
    private suspend fun errorText(result: ResultState<*>): String? =
        (result as? ResultState.Error)?.let { it.localizedMessage() ?: getString(Res.string.error) }

    fun onGoogleError(message: String) = _state.update { it.copy(errorMessage = message) }

    fun onEmailChanged() = _state.update { it.copy(emailError = false, actionError = null) }

    fun onPasswordChanged() = _state.update { it.copy(passwordError = false, actionError = null) }

    fun retryLastAction() {
        dismissActionError()
        lastAction?.invoke()
    }

    fun dismissActionError() = _state.update { it.copy(actionError = null) }

    fun dismissError() = _state.update { it.copy(errorMessage = null) }
}
