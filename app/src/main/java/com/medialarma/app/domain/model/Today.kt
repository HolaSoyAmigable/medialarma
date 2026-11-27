package com.medialarma.app.domain.model

/** Una toma del día con lo que se registró de ella (null = pendiente). */
data class TodayItem(
    val dose: Dose,
    val intake: Intake?,
    /** Pendiente y ya pasó su hora. */
    val isOverdue: Boolean
)

/** Toma registrada con el nombre de su medicamento; null si el medicamento ya se borró (el historial se conserva). */
data class IntakeRecord(val intake: Intake, val medicationName: String?)
