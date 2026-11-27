package com.medialarma.app.domain.hardware

/**
 * Tipos de hardware que usa MediAlarma, cada uno al servicio de un proceso de negocio:
 * - Cámara: fotografía del medicamento al registrarlo (proceso "gestión de medicamentos").
 * - Biometría: acceso a la app del paciente o cuidador (proceso "acceso seguro a datos de salud").
 * - Acelerómetro: agitar el teléfono para confirmar una toma (proceso "registro de tomas").
 *
 * El dominio solo conoce estas interfaces; las implementaciones con las APIs de Android están en data/hardware.
 */

/** Lo que la pantalla entrega para mostrar la vista previa de la cámara. La capa de datos sabe qué contiene. */
interface CameraSession

interface CameraRepository {
    /** Abre la cámara trasera y muestra la vista previa en [session]. */
    suspend fun open(session: CameraSession): Result<Unit>

    /** Toma la foto y la devuelve como JPEG ya reducido (máx. 1280 px), listo para subir. */
    suspend fun takePhoto(): Result<ByteArray>

    /** Libera la cámara. Se llama al salir de la pantalla. */
    fun close()
}

enum class BiometricAvailability {
    AVAILABLE,

    /** El teléfono tiene sensor pero no hay huella ni rostro registrados: hay que mandar a Ajustes. */
    NONE_ENROLLED,

    /** Sin sensor o no disponible. */
    UNAVAILABLE
}

sealed interface BiometricResult {
    data object Success : BiometricResult
    data object Canceled : BiometricResult
    data class Error(val message: String) : BiometricResult
}

/** La pantalla que muestra el diálogo biométrico. La capa de datos sabe qué contiene (una FragmentActivity). */
interface BiometricHost

interface BiometricRepository {
    fun availability(): BiometricAvailability

    suspend fun authenticate(host: BiometricHost, title: String, subtitle: String): BiometricResult

    /** Preferencia del usuario: pedir huella o rostro al abrir la app. */
    fun observeLockEnabled(): kotlinx.coroutines.flow.Flow<Boolean>

    suspend fun setLockEnabled(enabled: Boolean)
}

interface MotionRepository {
    fun isShakeAvailable(): Boolean

    /**
     * Emite cada vez que el usuario agita el teléfono. El sensor solo está encendido mientras alguien recolecta
     * el flujo: al dejar de hacerlo (salir de la pantalla) se libera.
     */
    fun shakes(): kotlinx.coroutines.flow.Flow<Unit>
}
