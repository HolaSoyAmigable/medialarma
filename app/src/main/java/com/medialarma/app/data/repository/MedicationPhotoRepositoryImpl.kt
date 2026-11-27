package com.medialarma.app.data.repository

import com.medialarma.app.data.local.db.AppDatabase
import com.medialarma.app.data.photo.PhotoFiles
import com.medialarma.app.data.remote.MediAlarmaApi
import com.medialarma.app.data.sync.LocalChangeListener
import com.medialarma.app.domain.repository.MedicationPhotoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class MedicationPhotoRepositoryImpl(
    private val files: PhotoFiles,
    private val api: MediAlarmaApi,
    private val database: AppDatabase,
    private val changes: LocalChangeListener
) : MedicationPhotoRepository {

    /** Se guarda en el teléfono y se sube al sincronizar (funciona sin conexión). */
    override suspend fun savePhoto(medicationId: String, jpeg: ByteArray) {
        withContext(Dispatchers.IO) { files.write(medicationId, jpeg, pending = true) }
        changes.onLocalChange()
    }

    override suspend fun loadPhoto(medicationId: String): ByteArray? = withContext(Dispatchers.IO) {
        files.read(medicationId)?.let { return@withContext it }
        // No está en el teléfono: si el servidor tiene una, se descarga y se guarda.
        val medication = database.medicationDao().getById(medicationId) ?: return@withContext null
        if (medication.photoUpdatedAt == null) return@withContext null
        try {
            val bytes = api.downloadPhoto(medicationId).use { it.bytes() }
            files.write(medicationId, bytes, pending = false)
            bytes
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            null
        } catch (_: HttpException) {
            null
        }
    }
}
