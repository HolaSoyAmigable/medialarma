package com.medialarma.app.domain.model

import java.time.Instant
import java.time.LocalTime

/** Una toma programada en un momento concreto (resultado de combinar un horario con una fecha). */
data class Dose(
    val scheduleId: String,
    val medication: Medication,
    val scheduledAt: Instant,
    val time: LocalTime
)
