package com.medialarma.app.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.R
import com.medialarma.app.domain.hardware.BiometricAvailability
import com.medialarma.app.domain.hardware.BiometricHost
import com.medialarma.app.domain.hardware.BiometricResult
import com.medialarma.app.domain.model.Role
import com.medialarma.app.domain.usecase.AuthenticateWithBiometricsUseCase
import com.medialarma.app.domain.usecase.DeleteAccountUseCase
import com.medialarma.app.domain.usecase.GetBiometricAvailabilityUseCase
import com.medialarma.app.domain.usecase.GetProfileUseCase
import com.medialarma.app.domain.usecase.ObserveBiometricLockUseCase
import com.medialarma.app.domain.usecase.ObserveRoleUseCase
import com.medialarma.app.domain.usecase.RequestSyncUseCase
import com.medialarma.app.domain.usecase.SetBiometricLockUseCase
import com.medialarma.app.domain.usecase.UpdateProfileUseCase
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

data class ProfileUiState(
    val isLoading: Boolean = true,
    val loadError: UiText? = null,
    val email: String = "",
    val displayName: String = "",
    val timezone: String = "",
    /** Opcional: con él, sus cuidadores pueden llamarle desde la app. */
    val phone: String = "",
    val nameError: UiText? = null,
    val timezoneError: UiText? = null,
    val phoneError: UiText? = null,
    val isSaving: Boolean = false,
    /** Mensaje breve tras una acción (guardado, sincronización pedida). */
    val message: UiText? = null,
    val error: UiText? = null,
    val showDeleteConfirm: Boolean = false,
    val isDeleting: Boolean = false,
    val role: Role? = null,
    /** Pedir huella o rostro al abrir la app. */
    val biometricLock: Boolean = false,
    /** Hay sensor pero nada registrado: se ofrece ir a Ajustes para registrar una huella. */
    val showBiometricEnroll: Boolean = false
)

/** El perfil vive en la API: cargar, guardar y borrar la cuenta necesitan conexión. */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val getProfile: GetProfileUseCase,
    private val updateProfile: UpdateProfileUseCase,
    private val deleteAccount: DeleteAccountUseCase,
    private val requestSync: RequestSyncUseCase,
    private val biometricAvailability: GetBiometricAvailabilityUseCase,
    private val authenticate: AuthenticateWithBiometricsUseCase,
    private val setBiometricLock: SetBiometricLockUseCase,
    observeBiometricLock: ObserveBiometricLockUseCase,
    observeRole: ObserveRoleUseCase
) : ViewModel() {

    private val deviceTimezone: () -> String? = { Validators.deviceTimezone() }

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        load()
        viewModelScope.launch { observeRole().collect { role -> _uiState.update { it.copy(role = role) } } }
        viewModelScope.launch {
            observeBiometricLock().collect { enabled -> _uiState.update { it.copy(biometricLock = enabled) } }
        }
    }

    /**
     * Activar el bloqueo exige pasar una vez la huella o el rostro (así se comprueba que funciona y que quien
     * lo activa es el dueño). Desactivarlo no lo exige: ya se pasó el bloqueo para llegar aquí.
     */
    fun onBiometricLockChange(enabled: Boolean, host: BiometricHost, title: String, subtitle: String) {
        viewModelScope.launch {
            if (!enabled) {
                setBiometricLock(false)
                return@launch
            }
            when (biometricAvailability()) {
                BiometricAvailability.UNAVAILABLE ->
                    _uiState.update { it.copy(error = uiText(R.string.biometric_unavailable)) }
                BiometricAvailability.NONE_ENROLLED -> _uiState.update { it.copy(showBiometricEnroll = true) }
                BiometricAvailability.AVAILABLE -> when (val result = authenticate(host, title, subtitle)) {
                    BiometricResult.Success -> {
                        setBiometricLock(true)
                        _uiState.update { it.copy(message = uiText(R.string.biometric_enabled), error = null) }
                    }
                    BiometricResult.Canceled -> Unit
                    is BiometricResult.Error -> _uiState.update { it.copy(error = UiText.Raw(result.message)) }
                }
            }
        }
    }

    fun onBiometricEnrollDismiss() = _uiState.update { it.copy(showBiometricEnroll = false) }

    fun load() {
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            getProfile()
                .onSuccess { user ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            email = user.email,
                            displayName = user.displayName,
                            timezone = user.timezone,
                            phone = user.phone.orEmpty()
                        )
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, loadError = e.toUiText()) } }
        }
    }

    fun onNameChange(v: String) = _uiState.update { it.copy(displayName = v, nameError = null, message = null) }
    fun onTimezoneChange(v: String) = _uiState.update { it.copy(timezone = v, timezoneError = null, message = null) }
    fun onPhoneChange(v: String) = _uiState.update { it.copy(phone = v, phoneError = null, message = null) }

    fun onUseDeviceTimezone() {
        val zone = deviceTimezone()
        _uiState.update {
            if (zone != null) it.copy(timezone = zone, timezoneError = null)
            else it.copy(timezoneError = uiText(R.string.error_timezone_device))
        }
    }

    fun onSaveClick() {
        val s = _uiState.value
        if (s.isSaving) return
        val nameError = if (!Validators.isValidName(s.displayName)) uiText(R.string.error_display_name) else null
        val timezoneError = if (Validators.deviceTimezone(s.timezone.trim()) == null) uiText(R.string.error_timezone) else null
        val phoneError = if (!Validators.isValidPhone(s.phone)) uiText(R.string.error_phone) else null
        if (nameError != null || timezoneError != null || phoneError != null) {
            _uiState.update { it.copy(nameError = nameError, timezoneError = timezoneError, phoneError = phoneError) }
            return
        }
        _uiState.update { it.copy(isSaving = true, error = null, message = null) }
        viewModelScope.launch {
            updateProfile(s.displayName, s.timezone, s.phone)
                .onSuccess { user ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            displayName = user.displayName,
                            timezone = user.timezone,
                            phone = user.phone.orEmpty(),
                            message = uiText(R.string.profile_saved)
                        )
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, error = e.toUiText()) } }
        }
    }

    fun onSyncNow() {
        requestSync()
        _uiState.update { it.copy(message = uiText(R.string.profile_sync_requested)) }
    }

    fun onDeleteClick() = _uiState.update { it.copy(showDeleteConfirm = true) }

    fun onDeleteDismiss() = _uiState.update { it.copy(showDeleteConfirm = false) }

    /** Si sale bien, la sesión se cierra y la app vuelve sola al inicio de sesión. */
    fun onDeleteConfirm() {
        _uiState.update { it.copy(showDeleteConfirm = false, isDeleting = true, error = null) }
        viewModelScope.launch {
            deleteAccount()
                .onFailure { e -> _uiState.update { it.copy(isDeleting = false, error = e.toUiText()) } }
        }
    }
}
