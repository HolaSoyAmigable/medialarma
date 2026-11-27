package com.medialarma.app.domain.model

/** Cumplimiento en un rango de fechas. [percent] es null cuando no hay tomas. */
data class Adherence(
    val total: Long,
    val taken: Long,
    val skipped: Long,
    val missed: Long,
    val percent: Double?,
    val byMedication: List<MedicationAdherence>,
    /** true si se calculó con los datos del teléfono (sin conexión o con cambios sin sincronizar). */
    val calculatedOffline: Boolean = false
)

data class MedicationAdherence(
    val medicationId: String,
    /** null si el medicamento ya no existe en el teléfono. */
    val name: String?,
    val total: Long,
    val taken: Long,
    val percent: Double?
)
