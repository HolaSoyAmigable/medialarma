package com.medialarma.app.data.mapper

import com.medialarma.app.data.local.db.MedicationEntity
import com.medialarma.app.data.local.db.SyncState
import com.medialarma.app.data.remote.dto.MedicationDto
import com.medialarma.app.data.remote.dto.MedicationRequestDto
import com.medialarma.app.domain.model.Instruction
import com.medialarma.app.domain.model.Medication

fun MedicationEntity.toDomain() = Medication(
    id = id,
    name = name,
    dosage = dosage,
    notes = notes,
    startDate = startDate,
    endDate = endDate,
    active = active,
    stock = stock,
    refillThreshold = refillThreshold,
    asNeeded = asNeeded,
    maxDailyDoses = maxDailyDoses,
    instructions = Instruction.parseCsv(instructions)
)

/** Normaliza igual que la API: quita espacios en los extremos y guarda las notas vacías como null. */
fun Medication.toEntity(syncState: String, photoUpdatedAt: String? = null) = MedicationEntity(
    id = id,
    name = name.trim(),
    dosage = dosage.trim(),
    notes = notes?.trim()?.takeIf { it.isNotEmpty() },
    startDate = startDate.trim(),
    endDate = endDate?.trim()?.takeIf { it.isNotEmpty() },
    active = active,
    syncState = syncState,
    photoUpdatedAt = photoUpdatedAt,
    stock = stock,
    refillThreshold = refillThreshold,
    asNeeded = asNeeded,
    // Igual que la API: el límite diario solo existe "según necesidad".
    maxDailyDoses = if (asNeeded) maxDailyDoses else null,
    instructions = Instruction.toCsv(instructions)
)

fun MedicationDto.toEntity() = MedicationEntity(
    id = id,
    name = name,
    dosage = dosage,
    notes = notes,
    startDate = startDate,
    endDate = endDate,
    active = active,
    syncState = SyncState.SYNCED,
    photoUpdatedAt = photoUpdatedAt,
    stock = stock,
    refillThreshold = refillThreshold,
    asNeeded = asNeeded,
    maxDailyDoses = maxDailyDoses,
    instructions = Instruction.toCsv(Instruction.parse(instructions))
)

fun MedicationEntity.toRequestDto() = MedicationRequestDto(
    id = id,
    name = name,
    dosage = dosage,
    notes = notes,
    startDate = startDate,
    endDate = endDate,
    active = active,
    stock = stock,
    refillThreshold = refillThreshold,
    asNeeded = asNeeded,
    maxDailyDoses = maxDailyDoses,
    instructions = Instruction.parseCsv(instructions).map { it.name }
)
