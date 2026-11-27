package com.medialarma.app.domain.repository

/**
 * Foto de cada medicamento. Se guarda primero en el teléfono y se sube a la API al sincronizar
 * (PUT /medications/{id}/photo); si solo existe en el servidor, se descarga al mostrarla.
 */
interface MedicationPhotoRepository {
    suspend fun savePhoto(medicationId: String, jpeg: ByteArray)

    /** null si el medicamento no tiene foto o no se pudo descargar. */
    suspend fun loadPhoto(medicationId: String): ByteArray?
}
