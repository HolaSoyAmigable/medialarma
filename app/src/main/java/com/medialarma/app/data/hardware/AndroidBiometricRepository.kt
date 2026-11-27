package com.medialarma.app.data.hardware

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.medialarma.app.data.local.SettingsStore
import com.medialarma.app.domain.hardware.BiometricAvailability
import com.medialarma.app.domain.hardware.BiometricHost
import com.medialarma.app.domain.hardware.BiometricRepository
import com.medialarma.app.domain.hardware.BiometricResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/** La actividad que muestra el diálogo del sistema (BiometricPrompt necesita una FragmentActivity). */
class ActivityBiometricHost(val activity: FragmentActivity) : BiometricHost

/**
 * Huella o rostro, con el PIN/patrón del teléfono como alternativa. No necesita permiso en tiempo de
 * ejecución (USE_BIOMETRIC es un permiso normal); si no hay nada registrado se manda a Ajustes.
 */
class AndroidBiometricRepository(
    private val context: Context,
    private val settings: SettingsStore
) : BiometricRepository {

    override fun availability(): BiometricAvailability =
        when (BiometricManager.from(context).canAuthenticate(AUTHENTICATORS)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            else -> BiometricAvailability.UNAVAILABLE
        }

    override suspend fun authenticate(host: BiometricHost, title: String, subtitle: String): BiometricResult {
        val activity = (host as? ActivityBiometricHost)?.activity
            ?: return BiometricResult.Error("Pantalla no válida para la biometría")
        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                val prompt = BiometricPrompt(
                    activity,
                    ContextCompat.getMainExecutor(activity),
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            if (cont.isActive) cont.resume(BiometricResult.Success)
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            if (!cont.isActive) return
                            val canceled = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                                errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                                errorCode == BiometricPrompt.ERROR_CANCELED
                            cont.resume(if (canceled) BiometricResult.Canceled else BiometricResult.Error(errString.toString()))
                        }
                        // onAuthenticationFailed (huella no reconocida): el diálogo sigue abierto y deja reintentar.
                    }
                )
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setAllowedAuthenticators(AUTHENTICATORS)
                    .build()
                prompt.authenticate(info)
                cont.invokeOnCancellation { prompt.cancelAuthentication() }
            }
        }
    }

    override fun observeLockEnabled(): Flow<Boolean> = settings.biometricLock

    override suspend fun setLockEnabled(enabled: Boolean) = settings.setBiometricLock(enabled)

    private companion object {
        const val AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL
    }
}
