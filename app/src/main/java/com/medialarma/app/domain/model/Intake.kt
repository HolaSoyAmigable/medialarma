package com.medialarma.app.domain.model

import java.time.Instant

/** Estados de una toma; los mismos valores que usa la API. */
enum class IntakeStatus { TAKEN, SKIPPED, MISSED }

/** Registro de una toma. [scheduledAt] es la hora programada; [takenAt] solo existe si se tomó. */
data class Intake(
    val id: String,
    val medicationId: String,
    val scheduleId: String?,
    val scheduledAt: Instant,
    val status: IntakeStatus,
    val takenAt: Instant?
)
