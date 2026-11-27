package com.medialarma.app.data.repository

import com.medialarma.app.data.local.db.AppDatabase
import com.medialarma.app.data.local.db.IntakeEntity
import com.medialarma.app.data.local.db.SyncState
import com.medialarma.app.data.mapper.toDomain
import com.medialarma.app.data.sync.LocalChangeListener
import com.medialarma.app.domain.model.Intake
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.repository.IntakeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID

class IntakeRepositoryImpl(
    database: AppDatabase,
    private val changes: LocalChangeListener
) : IntakeRepository {

    private val intakes = database.intakeDao()

    override fun observeIntakes(from: Instant, to: Instant): Flow<List<Intake>> =
        intakes.observeBetween(from.toEpochMilli(), to.toEpochMilli()).map { list -> list.map { it.toDomain() } }

    override suspend fun getIntakes(from: Instant, to: Instant): List<Intake> =
        intakes.getBetween(from.toEpochMilli(), to.toEpochMilli()).map { it.toDomain() }

    override suspend fun findBySlot(medicationId: String, scheduledAt: Instant): Intake? =
        intakes.findBySlot(medicationId, scheduledAt.toEpochMilli())
            ?.takeIf { it.syncState != SyncState.PENDING_DELETE }
            ?.toDomain()

    override suspend fun recordDose(
        medicationId: String,
        scheduleId: String?,
        scheduledAt: Instant,
        status: IntakeStatus,
        takenAt: Instant?
    ) {
        // La API exige takenAt solo cuando la toma es TAKEN.
        val taken = if (status == IntakeStatus.TAKEN) (takenAt ?: Instant.now()).toEpochMilli() else null
        val existing = intakes.findBySlot(medicationId, scheduledAt.toEpochMilli())
        val entity = if (existing != null) {
            // Se reutiliza la fila (aunque estuviera marcada para borrar): una sola toma por ranura.
            val state = when (existing.syncState) {
                SyncState.PENDING_CREATE -> SyncState.PENDING_CREATE
                else -> SyncState.PENDING_UPDATE
            }
            existing.copy(status = status.name, takenAt = taken, syncState = state)
        } else {
            IntakeEntity(
                id = UUID.randomUUID().toString(),
                medicationId = medicationId,
                scheduleId = scheduleId,
                scheduledAt = scheduledAt.toEpochMilli(),
                status = status.name,
                takenAt = taken,
                syncState = SyncState.PENDING_CREATE
            )
        }
        intakes.upsert(entity)
        changes.onLocalChange()
    }

    override suspend fun deleteIntake(id: String) {
        val current = intakes.getById(id) ?: return
        if (current.syncState == SyncState.PENDING_CREATE) {
            intakes.deleteById(id)
        } else {
            intakes.upsert(current.copy(syncState = SyncState.PENDING_DELETE))
        }
        changes.onLocalChange()
    }

    override suspend fun hasPendingChanges(): Boolean = intakes.countPending() > 0
}
