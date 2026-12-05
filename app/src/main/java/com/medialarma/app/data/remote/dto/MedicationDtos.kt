package com.medialarma.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class MedicationDto(
    val id: String,
    val name: String,
    val dosage: String,
    val notes: String? = null,
    val startDate: String,
    val endDate: String? = null,
    val active: Boolean,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val deletedAt: String? = null,
    /** Cuándo se subió la foto actual; null si no tiene. */
    val photoUpdatedAt: String? = null,
    // Versión 3 de la API (los valores por defecto cubren un servidor anterior).
    val stock: Int? = null,
    val refillThreshold: Int? = null,
    val asNeeded: Boolean = false,
    val maxDailyDoses: Int? = null,
    val instructions: List<String> = emptyList()
)

/** Cuerpo de POST y PUT /medications. */
@Serializable
data class MedicationRequestDto(
    val id: String,
    val name: String,
    val dosage: String,
    val notes: String? = null,
    val startDate: String,
    val endDate: String? = null,
    val active: Boolean,
    val stock: Int? = null,
    val refillThreshold: Int? = null,
    val asNeeded: Boolean = false,
    val maxDailyDoses: Int? = null,
    val instructions: List<String> = emptyList()
)

@Serializable
data class MedicationPageDto(
    val items: List<MedicationDto>,
    val nextCursor: String? = null
)
