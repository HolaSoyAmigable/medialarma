package com.medialarma.app.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.R
import com.medialarma.app.domain.model.Role
import com.medialarma.app.domain.usecase.RegisterUseCase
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

data class RegisterUiState(
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val nameError: UiText? = null,
    val emailError: UiText? = null,
    val passwordError: UiText? = null,
    val confirmError: UiText? = null,
    /** Paciente (toma medicamentos) o cuidador (acompaña a uno o más pacientes). */
    val role: Role = Role.PATIENT,
    val isLoading: Boolean = false,
    val error: UiText? = null
)

@HiltViewModel
class RegisterViewModel @Inject constructor(private val register: RegisterUseCase) : ViewModel() {
    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNameChange(v: String) { _uiState.update { it.copy(displayName = v, nameError = null, error = null) } }
    fun onEmailChange(v: String) { _uiState.update { it.copy(email = v, emailError = null, error = null) } }
    fun onPasswordChange(v: String) { _uiState.update { it.copy(password = v, passwordError = null, error = null) } }
    fun onConfirmChange(v: String) { _uiState.update { it.copy(confirmPassword = v, confirmError = null, error = null) } }
    fun onRoleChange(v: Role) { _uiState.update { it.copy(role = v) } }

    fun onRegisterClick() {
        val s = _uiState.value
        if (s.isLoading) return
        val nameError = if (!Validators.isValidName(s.displayName)) uiText(R.string.error_display_name) else null
        val emailError = if (!Validators.isValidEmail(s.email)) uiText(R.string.error_email) else null
        val passwordError = if (!Validators.isValidPassword(s.password)) uiText(R.string.error_password_length) else null
        val confirmError = if (s.password != s.confirmPassword) uiText(R.string.error_password_mismatch) else null
        if (listOf(nameError, emailError, passwordError, confirmError).any { it != null }) {
            _uiState.update {
                it.copy(nameError = nameError, emailError = emailError, passwordError = passwordError, confirmError = confirmError)
            }
            return
        }
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            register(s.email, s.password, s.displayName, s.role)
                .onSuccess { _uiState.update { it.copy(isLoading = false) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.toUiText()) } }
        }
    }
}
