package com.medialarma.app.data.mapper

import com.medialarma.app.data.remote.dto.AdherenceDto
import com.medialarma.app.data.remote.dto.LinkCodeDto
import com.medialarma.app.data.remote.dto.LinkedUserDto
import com.medialarma.app.data.remote.dto.PatientIntakeDto
import com.medialarma.app.domain.model.Adherence
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.LinkCode
import com.medialarma.app.domain.model.LinkedUser
import com.medialarma.app.domain.model.MedicationAdherence
import com.medialarma.app.domain.model.PatientIntake
import java.time.Instant

fun LinkCodeDto.toDomain() = LinkCode(code, Instant.parse(expiresAt))

fun LinkedUserDto.toDomain() = LinkedUser(id, displayName, email, Instant.parse(linkedAt), phone)

/** null si la API envía un estado desconocido (se ignora esa fila). */
fun PatientIntakeDto.toDomainOrNull(): PatientIntake? {
    val parsed = IntakeStatus.entries.firstOrNull { it.name == status } ?: return null
    return PatientIntake(
        id = id,
        medicationName = medicationName,
        scheduledAt = Instant.parse(scheduledAt),
        status = parsed,
        takenAt = takenAt?.let { Instant.parse(it) }
    )
}

fun AdherenceDto.toDomain() = Adherence(
    total = total,
    taken = taken,
    skipped = skipped,
    missed = missed,
    percent = adherencePercent,
    byMedication = byMedication.map {
        MedicationAdherence(it.medicationId, it.name, it.total, it.taken, it.adherencePercent)
    },
    calculatedOffline = false
)
