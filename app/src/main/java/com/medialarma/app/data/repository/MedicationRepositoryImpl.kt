package com.medialarma.app.data.repository

import androidx.room.withTransaction
import com.medialarma.app.data.local.db.AppDatabase
import com.medialarma.app.data.local.db.SyncState
import com.medialarma.app.data.mapper.toDomain
import com.medialarma.app.data.mapper.toEntity
import com.medialarma.app.data.sync.LocalChangeListener
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.repository.MedicationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MedicationRepositoryImpl(
    private val database: AppDatabase,
    private val changes: LocalChangeListener
) : MedicationRepository {

    private val medications = database.medicationDao()
    private val schedules = database.scheduleDao()

    override fun observeMedications(): Flow<List<Medication>> =
        medications.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeMedication(id: String): Flow<Medication?> =
        medications.observeById(id).map { it?.toDomain() }

    override suspend fun getMedication(id: String): Medication? =
        medications.getById(id)?.takeIf { it.syncState != SyncState.PENDING_DELETE }?.toDomain()

    override suspend fun saveMedication(medication: Medication) {
        val current = medications.getById(medication.id)
        medications.upsert(medication.toEntity(SyncState.afterLocalEdit(current?.syncState), current?.photoUpdatedAt))
        changes.onLocalChange()
    }

    override suspend fun deleteMedication(id: String) {
        val current = medications.getById(id) ?: return
        database.withTransaction {
            if (current.syncState == SyncState.PENDING_CREATE) {
                medications.deleteById(id) // nunca llegó a la API: basta con olvidarlo
            } else {
                medications.upsert(current.copy(syncState = SyncState.PENDING_DELETE))
            }
            // La API borra sus horarios en cascada; aquí se quitan ya para que no suenen más alarmas.
            schedules.deleteByMedication(id)
        }
        changes.onLocalChange()
    }
}
