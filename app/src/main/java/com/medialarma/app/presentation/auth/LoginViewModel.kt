package com.medialarma.app.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.R
import com.medialarma.app.domain.model.AppException
import com.medialarma.app.domain.usecase.GetTesterAccountUseCase
import com.medialarma.app.domain.usecase.LoginAsTesterUseCase
import com.medialarma.app.domain.usecase.LoginUseCase
import com.medialarma.app.domain.validation.Validators
import com.medialarma.app.presentation.common.UiText
import com.medialarma.app.presentation.common.toUiText
import com.medialarma.app.presentation.common.uiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: UiText? = null,
    val passwordError: UiText? = null,
    val isLoading: Boolean = false,
    val error: UiText? = null,
    /** Muestra el botón "Entrar como tester" (solo debug). */
    val canUseTester: Boolean = false
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val login: LoginUseCase,
    private val loginAsTester: LoginAsTesterUseCase,
    getTesterAccount: GetTesterAccountUseCase
) : ViewModel() {
    private val testerAccount = getTesterAccount()
    private val _uiState = MutableStateFlow(LoginUiState(canUseTester = testerAccount != null))
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, error = null) }
    }

    fun onLoginClick() {
        val s = _uiState.value
        if (s.isLoading) return
        val emailError = if (!Validators.isValidEmail(s.email)) uiText(R.string.error_email) else null
        val passwordError = if (s.password.isEmpty()) uiText(R.string.error_password_required) else null
        if (emailError != null || passwordError != null) {
            _uiState.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            login(s.email, s.password)
                .onSuccess { _uiState.update { it.copy(isLoading = false) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.toUiText()) } }
        }
    }

    /** Entra con la cuenta de tester (paciente) sin escribir credenciales; si no existe, la registra. */
    fun onTesterClick() {
        val tester = testerAccount ?: return
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, error = null, emailError = null, passwordError = null) }
        viewModelScope.launch {
            loginAsTester(tester)
                .onSuccess { _uiState.update { it.copy(isLoading = false) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = testerError(e)) } }
        }
    }

    private fun testerError(e: Throwable): UiText =
        if ((e as? AppException)?.code == EMAIL_ALREADY_EXISTS) uiText(R.string.error_tester_password) else e.toUiText()

    private companion object {
        const val EMAIL_ALREADY_EXISTS = "EMAIL_ALREADY_EXISTS"
    }
}
