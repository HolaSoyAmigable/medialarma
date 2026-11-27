package com.medialarma.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class IntakeDto(
    val id: String,
    val medicationId: String,
    val scheduleId: String? = null,
    /** Instante ISO 8601, por ejemplo 2026-11-25T14:00:00Z */
    val scheduledAt: String,
    /** TAKEN, SKIPPED o MISSED */
    val status: String,
    val takenAt: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val deletedAt: String? = null
)

/** Cuerpo de POST y PUT /intakes. Los campos null no se envían. */
@Serializable
data class IntakeRequestDto(
    val id: String,
    val medicationId: String,
    val scheduleId: String? = null,
    val scheduledAt: String,
    val status: String,
    val takenAt: String? = null
)

@Serializable
data class IntakePageDto(
    val items: List<IntakeDto>,
    val nextCursor: String? = null
)
