package com.medialarma.app.data.mapper

import com.medialarma.app.data.local.db.IntakeEntity
import com.medialarma.app.data.local.db.SyncState
import com.medialarma.app.data.remote.dto.IntakeDto
import com.medialarma.app.data.remote.dto.IntakeRequestDto
import com.medialarma.app.domain.model.Intake
import com.medialarma.app.domain.model.IntakeStatus
import java.time.Instant

fun IntakeEntity.toDomain() = Intake(
    id = id,
    medicationId = medicationId,
    scheduleId = scheduleId,
    scheduledAt = Instant.ofEpochMilli(scheduledAt),
    status = runCatching { IntakeStatus.valueOf(status) }.getOrDefault(IntakeStatus.MISSED),
    takenAt = takenAt?.let { Instant.ofEpochMilli(it) }
)

/** null si la API mandara un instante ilegible (la fila se ignora en vez de cerrar la app). */
fun IntakeDto.toEntityOrNull(): IntakeEntity? {
    val scheduled = runCatching { Instant.parse(scheduledAt) }.getOrNull() ?: return null
    return IntakeEntity(
        id = id,
        medicationId = medicationId,
        scheduleId = scheduleId,
        scheduledAt = scheduled.toEpochMilli(),
        status = status,
        takenAt = takenAt?.let { runCatching { Instant.parse(it) }.getOrNull() }?.toEpochMilli(),
        syncState = SyncState.SYNCED
    )
}

fun IntakeEntity.toRequestDto() = IntakeRequestDto(
    id = id,
    medicationId = medicationId,
    scheduleId = scheduleId,
    scheduledAt = Instant.ofEpochMilli(scheduledAt).toString(),
    status = status,
    takenAt = takenAt?.let { Instant.ofEpochMilli(it).toString() }
)
