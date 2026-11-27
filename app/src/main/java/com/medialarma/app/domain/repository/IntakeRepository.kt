package com.medialarma.app.domain.repository

import com.medialarma.app.domain.model.Intake
import com.medialarma.app.domain.model.IntakeStatus
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface IntakeRepository {
    /** Tomas con hora programada en [from, to). */
    fun observeIntakes(from: Instant, to: Instant): Flow<List<Intake>>
    suspend fun getIntakes(from: Instant, to: Instant): List<Intake>
    suspend fun findBySlot(medicationId: String, scheduledAt: Instant): Intake?

    /**
     * Registra lo que pasó con una toma programada. Si ya había un registro para ese medicamento y esa hora,
     * lo actualiza (la API no admite dos tomas en la misma ranura).
     */
    suspend fun recordDose(
        medicationId: String,
        scheduleId: String?,
        scheduledAt: Instant,
        status: IntakeStatus,
        takenAt: Instant?
    )

    suspend fun deleteIntake(id: String)

    /** true si hay tomas guardadas en el teléfono que aún no llegan a la API. */
    suspend fun hasPendingChanges(): Boolean
}
