package com.medialarma.app.domain.model

import java.time.DayOfWeek
import java.time.LocalTime

/** Horario de un medicamento: a qué hora y qué días de la semana se toma. */
data class Schedule(
    val id: String,
    val medicationId: String,
    val time: LocalTime,
    val days: Set<DayOfWeek>
)
