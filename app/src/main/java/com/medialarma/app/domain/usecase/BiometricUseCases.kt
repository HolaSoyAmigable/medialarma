package com.medialarma.app.domain.usecase

import com.medialarma.app.domain.hardware.BiometricAvailability
import com.medialarma.app.domain.hardware.BiometricHost
import com.medialarma.app.domain.hardware.BiometricRepository
import com.medialarma.app.domain.hardware.BiometricResult
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

// ---- Biometría (hardware al servicio del acceso seguro a los datos de salud) ----

class GetBiometricAvailabilityUseCase @Inject constructor(private val biometrics: BiometricRepository) {
    operator fun invoke(): BiometricAvailability = biometrics.availability()
}

class AuthenticateWithBiometricsUseCase @Inject constructor(private val biometrics: BiometricRepository) {
    suspend operator fun invoke(host: BiometricHost, title: String, subtitle: String): BiometricResult =
        biometrics.authenticate(host, title, subtitle)
}

class ObserveBiometricLockUseCase @Inject constructor(private val biometrics: BiometricRepository) {
    operator fun invoke(): Flow<Boolean> = biometrics.observeLockEnabled()
}

class SetBiometricLockUseCase @Inject constructor(private val biometrics: BiometricRepository) {
    suspend operator fun invoke(enabled: Boolean) = biometrics.setLockEnabled(enabled)
}
