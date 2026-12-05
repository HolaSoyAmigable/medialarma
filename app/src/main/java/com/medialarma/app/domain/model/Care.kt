package com.medialarma.app.domain.model

import java.time.Instant

/** Código que el paciente comparte con su cuidador (6 caracteres, 24 horas, un solo uso). */
data class LinkCode(val code: String, val expiresAt: Instant)

/** Cuenta vinculada: un cuidador (visto por el paciente) o un paciente (visto por el cuidador). */
data class LinkedUser(
    val id: String,
    val displayName: String,
    val email: String,
    val linkedAt: Instant,
    /** Teléfono que compartió en su perfil (botón "Llamar"); null si no tiene. */
    val phone: String? = null
)

/** Toma de un paciente vista por su cuidador. */
data class PatientIntake(
    val id: String,
    val medicationName: String,
    val scheduledAt: Instant,
    val status: IntakeStatus,
    val takenAt: Instant?
)
