package com.medialarma.app.presentation.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.domain.model.Role
import com.medialarma.app.domain.usecase.LogoutUseCase
import com.medialarma.app.domain.usecase.ObserveBiometricLockUseCase
import com.medialarma.app.domain.usecase.ObserveRoleUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Estado global de la sesión: el rol decide qué navegación se muestra (null = login) y el bloqueo biométrico
 * decide si antes hay que pasar por la pantalla de huella o rostro.
 */
@HiltViewModel
class SessionViewModel @Inject constructor(
    observeRole: ObserveRoleUseCase,
    observeBiometricLock: ObserveBiometricLockUseCase,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    val role: StateFlow<Role?> = observeRole()

    /** null mientras se lee la preferencia. */
    val lockEnabled: StateFlow<Boolean?> = observeBiometricLock()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Si la app abre sin sesión, quien entra acaba de escribir su contraseña: no se le pide la huella.
    private val _unlocked = MutableStateFlow(role.value == null)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    private var backgroundSince: Long? = null

    fun onUnlocked() {
        _unlocked.value = true
    }

    /** La app pasó a segundo plano. */
    fun onAppStopped(nowMillis: Long = System.currentTimeMillis()) {
        backgroundSince = nowMillis
    }

    /** Al volver tras más de [RELOCK_AFTER_MS] en segundo plano se vuelve a bloquear. */
    fun onAppStarted(nowMillis: Long = System.currentTimeMillis()) {
        val since = backgroundSince ?: return
        backgroundSince = null
        if (nowMillis - since > RELOCK_AFTER_MS && role.value != null) _unlocked.value = false
    }

    fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            _unlocked.value = true
        }
    }

    companion object {
        const val RELOCK_AFTER_MS = 60_000L
    }
}
