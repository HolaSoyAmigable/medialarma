package com.medialarma.app.data.push

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.medialarma.app.data.remote.MediAlarmaApi
import com.medialarma.app.data.remote.dto.DeviceRequestDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Registro del teléfono en la API para recibir notificaciones push (POST/DELETE /devices).
 *
 * Firebase solo existe si el proyecto tiene app/google-services.json. Sin él, [isAvailable] es false y todo
 * esto no hace nada: la app funciona igual, solo que el cuidador no recibe avisos.
 * La cuenta de servicio de Firebase NO está en la app: la usa solamente la API para enviar.
 */
class PushDevices(
    private val context: Context,
    private val api: MediAlarmaApi
) {
    fun isAvailable(): Boolean = FirebaseApp.getApps(context).isNotEmpty()

    /** Al iniciar sesión. Los errores se ignoran: el token se vuelve a enviar en el siguiente inicio de sesión. */
    suspend fun register() {
        val token = currentToken() ?: return
        register(token)
    }

    /** Cuando Firebase renueva el token (MediAlarmaMessagingService.onNewToken). */
    suspend fun register(token: String) = quietly { api.registerDevice(DeviceRequestDto(token)) }

    /** Al cerrar sesión, antes de invalidar los tokens: este teléfono deja de recibir avisos de esa cuenta. */
    suspend fun unregister() {
        val token = currentToken() ?: return
        quietly { api.unregisterDevice(token) }
    }

    private suspend fun currentToken(): String? {
        if (!isAvailable()) return null
        return suspendCancellableCoroutine { cont ->
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                cont.resume(if (task.isSuccessful) task.result else null)
            }
        }
    }

    private suspend fun quietly(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo actualizar el registro del dispositivo", e)
        }
    }

    private companion object {
        const val TAG = "MediAlarmaPush"
    }
}
