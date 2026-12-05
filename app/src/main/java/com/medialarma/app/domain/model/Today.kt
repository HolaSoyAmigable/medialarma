package com.medialarma.app.domain.model

/** Una toma del día con lo que se registró de ella (null = pendiente). */
data class TodayItem(
    val dose: Dose,
    val intake: Intake?,
    /** Pendiente y ya pasó su hora. */
    val isOverdue: Boolean
)

/**
 * Medicamento "solo cuando lo necesito" en la pantalla Hoy: las tomas que ya se registraron hoy y si todavía
 * se puede tomar otra (según su máximo diario).
 */
data class AsNeededItem(
    val medication: Medication,
    /** Tomas de hoy, de la más reciente a la más antigua. */
    val takenToday: List<Intake>
) {
    val count: Int get() = takenToday.size
    val limitReached: Boolean get() = medication.maxDailyDoses?.let { count >= it } ?: false
}

/** Toma registrada con el nombre de su medicamento; null si el medicamento ya se borró (el historial se conserva). */
data class IntakeRecord(val intake: Intake, val medicationName: String?)
