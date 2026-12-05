package com.medialarma.app.domain.usecase

import com.medialarma.app.domain.hardware.CameraRepository
import com.medialarma.app.domain.hardware.CameraSession
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.repository.MedicationPhotoRepository
import com.medialarma.app.domain.repository.MedicationRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveMedicationsUseCase @Inject constructor(private val medications: MedicationRepository) {
    operator fun invoke(): Flow<List<Medication>> = medications.observeMedications()
}

class ObserveMedicationUseCase @Inject constructor(private val medications: MedicationRepository) {
    operator fun invoke(id: String): Flow<Medication?> = medications.observeMedication(id)
}

class GetMedicationUseCase @Inject constructor(private val medications: MedicationRepository) {
    suspend operator fun invoke(id: String): Medication? = medications.getMedication(id)
}

/** Crea o actualiza. Se guarda en el teléfono (funciona sin conexión) y se envía a la API al sincronizar. */
class SaveMedicationUseCase @Inject constructor(private val medications: MedicationRepository) {
    suspend operator fun invoke(medication: Medication) = medications.saveMedication(medication)
}

class DeleteMedicationUseCase @Inject constructor(private val medications: MedicationRepository) {
    suspend operator fun invoke(id: String) = medications.deleteMedication(id)
}

class LoadMedicationPhotoUseCase @Inject constructor(private val photos: MedicationPhotoRepository) {
    suspend operator fun invoke(medicationId: String): ByteArray? = photos.loadPhoto(medicationId)
}

// ---- Cámara (hardware al servicio del registro de medicamentos) ----

class OpenCameraUseCase @Inject constructor(private val camera: CameraRepository) {
    suspend operator fun invoke(session: CameraSession): Result<Unit> = camera.open(session)
}

/** Toma la foto y la guarda como la foto del medicamento (se sube al servidor al sincronizar). */
class CaptureMedicationPhotoUseCase @Inject constructor(
    private val camera: CameraRepository,
    private val photos: MedicationPhotoRepository
) {
    suspend operator fun invoke(medicationId: String): Result<Unit> =
        camera.takePhoto().map { jpeg -> photos.savePhoto(medicationId, jpeg) }
}

class CloseCameraUseCase @Inject constructor(private val camera: CameraRepository) {
    operator fun invoke() = camera.close()
}

/** "Compré más": suma pastillas al inventario (si no llevaba cuenta, empieza a llevarla). */
class RestockMedicationUseCase @Inject constructor(private val medications: MedicationRepository) {
    suspend operator fun invoke(medicationId: String, units: Int) {
        if (units <= 0) return
        val medication = medications.getMedication(medicationId) ?: return
        val stock = ((medication.stock ?: 0) + units).coerceAtMost(Medication.STOCK_MAX)
        medications.saveMedication(medication.copy(stock = stock))
    }
}
