package com.medialarma.app.presentation.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.domain.hardware.BiometricAvailability
import com.medialarma.app.domain.hardware.BiometricHost
import com.medialarma.app.domain.hardware.BiometricResult
import com.medialarma.app.domain.usecase.AuthenticateWithBiometricsUseCase
import com.medialarma.app.domain.usecase.GetBiometricAvailabilityUseCase
import com.medialarma.app.presentation.common.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LockUiState(
    val isAuthenticating: Boolean = false,
    val error: UiText? = null,
    val unlocked: Boolean = false
)

@HiltViewModel
class LockViewModel @Inject constructor(
    private val availability: GetBiometricAvailabilityUseCase,
    private val authenticate: AuthenticateWithBiometricsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(LockUiState())
    val uiState: StateFlow<LockUiState> = _uiState.asStateFlow()

    fun onUnlockClick(host: BiometricHost, title: String, subtitle: String) {
        if (_uiState.value.isAuthenticating) return
        // Si el usuario quitó la huella y el bloqueo de pantalla del teléfono, no hay con qué comprobar:
        // no se le deja fuera de su propia app (puede volver a activarlo en Perfil).
        if (availability() != BiometricAvailability.AVAILABLE) {
            _uiState.update { it.copy(unlocked = true) }
            return
        }
        _uiState.update { it.copy(isAuthenticating = true, error = null) }
        viewModelScope.launch {
            val result = authenticate(host, title, subtitle)
            _uiState.update {
                when (result) {
                    BiometricResult.Success -> it.copy(isAuthenticating = false, unlocked = true)
                    BiometricResult.Canceled -> it.copy(isAuthenticating = false)
                    is BiometricResult.Error -> it.copy(isAuthenticating = false, error = UiText.Raw(result.message))
                }
            }
        }
    }
}
