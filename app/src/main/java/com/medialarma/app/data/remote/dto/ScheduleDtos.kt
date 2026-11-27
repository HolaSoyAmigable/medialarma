package com.medialarma.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ScheduleDto(
    val id: String,
    val medicationId: String,
    /** HH:mm de 24 horas */
    val timeOfDay: String,
    /** ISO: 1 = lunes ... 7 = domingo */
    val daysOfWeek: List<Int>,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val deletedAt: String? = null
)

/** Cuerpo de POST y PUT /schedules. */
@Serializable
data class ScheduleRequestDto(
    val id: String,
    val medicationId: String,
    val timeOfDay: String,
    val daysOfWeek: List<Int>
)

@Serializable
data class SchedulePageDto(
    val items: List<ScheduleDto>,
    val nextCursor: String? = null
)
