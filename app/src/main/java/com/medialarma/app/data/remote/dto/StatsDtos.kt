package com.medialarma.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class AdherenceDto(
    val from: String,
    val to: String,
    val total: Long,
    val taken: Long,
    val skipped: Long,
    val missed: Long,
    val adherencePercent: Double? = null,
    val byMedication: List<MedicationAdherenceDto> = emptyList()
)

@Serializable
data class MedicationAdherenceDto(
    val medicationId: String,
    val name: String,
    val total: Long,
    val taken: Long,
    val adherencePercent: Double? = null
)
