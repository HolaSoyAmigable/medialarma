package com.medialarma.app.presentation

import com.medialarma.app.domain.hardware.BiometricAvailability
import com.medialarma.app.domain.hardware.BiometricHost
import com.medialarma.app.domain.hardware.BiometricRepository
import com.medialarma.app.domain.hardware.BiometricResult
import com.medialarma.app.domain.model.Role
import com.medialarma.app.domain.repository.SessionRepository
import com.medialarma.app.domain.usecase.LogoutUseCase
import com.medialarma.app.domain.usecase.ObserveBiometricLockUseCase
import com.medialarma.app.domain.usecase.ObserveRoleUseCase
import com.medialarma.app.presentation.session.SessionViewModel
import com.medialarma.app.testutil.FakeAuthRepository
import com.medialarma.app.testutil.MainDispatcherRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SessionViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private class FakeSession(role: Role?) : SessionRepository {
        override val role: StateFlow<Role?> = MutableStateFlow(role)
    }

    private class FakeBiometrics(lock: Boolean) : BiometricRepository {
        private val enabled = MutableStateFlow(lock)
        override fun availability() = BiometricAvailability.AVAILABLE
        override suspend fun authenticate(host: BiometricHost, title: String, subtitle: String) = BiometricResult.Success
        override fun observeLockEnabled(): Flow<Boolean> = enabled
        override suspend fun setLockEnabled(enabled: Boolean) {
            this.enabled.value = enabled
        }
    }

    private val auth = FakeAuthRepository()

    private fun viewModel(role: Role?, lock: Boolean = true) = SessionViewModel(
        ObserveRoleUseCase(FakeSession(role)),
        ObserveBiometricLockUseCase(FakeBiometrics(lock)),
        LogoutUseCase(auth)
    )

    @Test
    fun conSesionGuardadaPideDesbloquearAlAbrir() {
        val vm = viewModel(Role.PATIENT)
        assertEquals(true, vm.lockEnabled.value)
        assertFalse(vm.unlocked.value)
    }

    @Test
    fun quienAcabaDeIniciarSesionNoPasaPorElBloqueo() {
        assertTrue(viewModel(role = null).unlocked.value)
    }

    @Test
    fun vuelveABloquearseTrasUnMinutoEnSegundoPlano() {
        val vm = viewModel(Role.CAREGIVER)
        vm.onUnlocked()

        vm.onAppStopped(nowMillis = 0)
        vm.onAppStarted(nowMillis = 30_000)
        assertTrue(vm.unlocked.value) // 30 s: sigue desbloqueada

        vm.onAppStopped(nowMillis = 40_000)
        vm.onAppStarted(nowMillis = 40_000 + SessionViewModel.RELOCK_AFTER_MS + 1)
        assertFalse(vm.unlocked.value)
    }

    @Test
    fun cerrarSesionLlamaAlCasoDeUso() {
        viewModel(Role.PATIENT).logout()
        assertEquals(1, auth.logoutCalls)
    }
}
