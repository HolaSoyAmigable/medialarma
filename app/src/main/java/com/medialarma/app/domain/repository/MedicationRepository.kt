package com.medialarma.app.domain.repository

import com.medialarma.app.domain.model.Medication
import kotlinx.coroutines.flow.Flow

/**
 * Los datos se leen de la base local y los cambios se guardan ahí primero (funciona sin conexión);
 * la sincronización con la API ocurre en segundo plano.
 */
interface MedicationRepository {
    fun observeMedications(): Flow<List<Medication>>
    fun observeMedication(id: String): Flow<Medication?>
    suspend fun getMedication(id: String): Medication?

    /** Crea o actualiza (según exista o no el id). */
    suspend fun saveMedication(medication: Medication)

    /** También borra sus horarios; el historial de tomas se conserva. */
    suspend fun deleteMedication(id: String)
}
