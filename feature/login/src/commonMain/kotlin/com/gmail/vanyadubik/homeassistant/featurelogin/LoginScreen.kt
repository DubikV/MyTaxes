package com.gmail.vanyadubik.homeassistant.featurelogin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gmail.vanyadubik.homeassistant.commonui.language.LanguageSwitchButton
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignButton
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignTextField
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignTheme
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.commonui.ui.dialog.ConfirmBottomSheet
import com.gmail.vanyadubik.homeassistant.commonui.ui.dialog.ErrorAppDialog
import com.gmail.vanyadubik.homeassistant.featurelogin.model.LoginUiState
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.app_title
import com.gmail.vanyadubik.homeassistant.resource.email
import com.gmail.vanyadubik.homeassistant.resource.email_empty
import com.gmail.vanyadubik.homeassistant.resource.have_account
import com.gmail.vanyadubik.homeassistant.resource.inverter_brand
import com.gmail.vanyadubik.homeassistant.resource.loading
import com.gmail.vanyadubik.homeassistant.resource.login_title
import com.gmail.vanyadubik.homeassistant.resource.no_account
import com.gmail.vanyadubik.homeassistant.resource.oops_error_title
import com.gmail.vanyadubik.homeassistant.resource.or_divider
import com.gmail.vanyadubik.homeassistant.resource.password
import com.gmail.vanyadubik.homeassistant.resource.password_empty
import com.gmail.vanyadubik.homeassistant.resource.register_title
import com.gmail.vanyadubik.homeassistant.resource.retry
import com.gmail.vanyadubik.homeassistant.resource.sign_in
import com.gmail.vanyadubik.homeassistant.resource.sign_in_google
import com.gmail.vanyadubik.homeassistant.resource.sign_up
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LoginScreen(viewModel: LoginViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsState()
    val googleSignIn = rememberGoogleSignIn(
        onIdToken = viewModel::signInWithGoogle,
        onError = viewModel::onGoogleError,
    )
    DesignTheme {
        LoginContent(
            state = state,
            onEmailChanged = viewModel::onEmailChanged,
            onPasswordChanged = viewModel::onPasswordChanged,
            onSubmit = viewModel::submit,
            onToggleMode = viewModel::toggleMode,
            onGoogleSignIn = googleSignIn,
        )

        if (state.actionError != null) {
            ConfirmBottomSheet(
                title = stringResource(Res.string.oops_error_title),
                message = state.actionError,
                confirmText = stringResource(Res.string.retry),
                onConfirm = viewModel::retryLastAction,
                onDismiss = viewModel::dismissActionError,
            )
        }

        state.errorMessage?.let {
            ErrorAppDialog(message = it, onDismiss = viewModel::dismissError)
        }
    }
}

@Composable
private fun LoginContent(
    state: LoginUiState,
    onEmailChanged: () -> Unit,
    onPasswordChanged: () -> Unit,
    onSubmit: (String, String) -> Unit,
    onToggleMode: () -> Unit,
    onGoogleSignIn: (() -> Unit)?,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
        Box(modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) {
            CompositionLocalProvider(LocalContentColor provides DesignColors.textSecondary) {
                LanguageSwitchButton()
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.inverter_brand),
                color = DesignColors.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp,
            )
            Text(
                text = stringResource(Res.string.app_title),
                color = DesignColors.text,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = stringResource(if (state.isRegister) Res.string.register_title else Res.string.login_title),
                color = DesignColors.textMuted,
                fontSize = 14.sp,
            )

            GlassCard(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), shape = RoundedCornerShape(28.dp)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DesignTextField(
                        value = email,
                        onValueChange = { email = it; onEmailChanged() },
                        label = stringResource(Res.string.email),
                        keyboardType = KeyboardType.Email,
                        errorText = if (state.emailError) stringResource(Res.string.email_empty) else null,
                    )
                    DesignTextField(
                        value = password,
                        onValueChange = { password = it; onPasswordChanged() },
                        label = stringResource(Res.string.password),
                        keyboardType = KeyboardType.Password,
                        visualTransformation = PasswordVisualTransformation(),
                        errorText = if (state.passwordError) stringResource(Res.string.password_empty) else null,
                    )
                    DesignButton(
                        text = stringResource(
                            when {
                                state.isLoading -> Res.string.loading
                                state.isRegister -> Res.string.sign_up
                                else -> Res.string.sign_in
                            },
                        ),
                        onClick = { onSubmit(email, password) },
                        enabled = !state.isLoading,
                    )
                    if (onGoogleSignIn != null) {
                        Text(
                            text = stringResource(Res.string.or_divider),
                            color = DesignColors.textMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                        DesignButton(
                            text = stringResource(Res.string.sign_in_google),
                            onClick = onGoogleSignIn,
                            enabled = !state.isLoading,
                            outlined = true,
                        )
                    }
                }
            }
            TextButton(onClick = onToggleMode, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(
                    text = stringResource(if (state.isRegister) Res.string.have_account else Res.string.no_account),
                    color = DesignColors.accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
