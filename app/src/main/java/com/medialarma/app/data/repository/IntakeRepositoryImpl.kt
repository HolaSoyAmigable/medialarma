package com.medialarma.app.data.repository

import androidx.room.withTransaction
import com.medialarma.app.data.alarm.LowStockNotifier
import com.medialarma.app.data.local.db.AppDatabase
import com.medialarma.app.data.local.db.IntakeEntity
import com.medialarma.app.data.local.db.MedicationEntity
import com.medialarma.app.data.local.db.SyncState
import com.medialarma.app.data.mapper.toDomain
import com.medialarma.app.data.sync.LocalChangeListener
import com.medialarma.app.domain.model.Intake
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.repository.IntakeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID

/**
 * Tomas guardadas en el teléfono. Además lleva el inventario: cada toma TOMADA descuenta una pastilla del
 * medicamento (si tiene inventario) y deshacerla la devuelve, en la misma transacción que la toma.
 */
class IntakeRepositoryImpl(
    private val database: AppDatabase,
    private val changes: LocalChangeListener,
    private val lowStock: LowStockNotifier = LowStockNotifier { _, _, _ -> }
) : IntakeRepository {

    private val intakes = database.intakeDao()
    private val medications = database.medicationDao()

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
        val lowAfter = database.withTransaction {
            val existing = intakes.findBySlot(medicationId, scheduledAt.toEpochMilli())
            // Lo que ya estaba registrado (una fila marcada para borrar cuenta como "sin registrar").
            val wasTaken = existing != null && existing.syncState != SyncState.PENDING_DELETE &&
                existing.status == IntakeStatus.TAKEN.name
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

            val isTaken = status == IntakeStatus.TAKEN
            when {
                isTaken && !wasTaken -> adjustStock(medicationId, -1)
                !isTaken && wasTaken -> adjustStock(medicationId, +1)
                else -> null
            }
        }
        lowAfter?.let { lowStock.onLowStock(it.id, it.name, it.stock ?: 0) }
        changes.onLocalChange()
    }

    override suspend fun deleteIntake(id: String) {
        val current = intakes.getById(id) ?: return
        database.withTransaction {
            if (current.syncState == SyncState.PENDING_CREATE) {
                intakes.deleteById(id)
            } else {
                intakes.upsert(current.copy(syncState = SyncState.PENDING_DELETE))
            }
            // Deshacer una toma TOMADA devuelve la pastilla a la caja.
            if (current.syncState != SyncState.PENDING_DELETE && current.status == IntakeStatus.TAKEN.name) {
                adjustStock(current.medicationId, +1)
            }
        }
        changes.onLocalChange()
    }

    override suspend fun hasPendingChanges(): Boolean = intakes.countPending() > 0

    /**
     * Suma [delta] al inventario (sin bajar de 0). Devuelve el medicamento si, tras descontar, quedó en su
     * umbral de resurtido o por debajo; null si no lleva inventario o no hay que avisar.
     */
    private suspend fun adjustStock(medicationId: String, delta: Int): MedicationEntity? {
        val medication = medications.getById(medicationId) ?: return null
        val stock = medication.stock ?: return null
        if (medication.syncState == SyncState.PENDING_DELETE) return null
        val updated = medication.copy(
            stock = (stock + delta).coerceIn(0, Medication.STOCK_MAX),
            syncState = SyncState.afterLocalEdit(medication.syncState)
        )
        medications.upsert(updated)
        val threshold = updated.refillThreshold ?: Medication.DEFAULT_REFILL_THRESHOLD
        return updated.takeIf { delta < 0 && (it.stock ?: 0) <= threshold }
    }
}
