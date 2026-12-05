package com.medialarma.app.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Datos del reporte para el médico. Se arma con lo guardado en el teléfono: funciona sin conexión. */
data class DoctorReport(
    /** Nombre del paciente si se pudo consultar el perfil; null sin conexión. */
    val patientName: String?,
    val from: LocalDate,
    /** Último día incluido. */
    val to: LocalDate,
    val generatedAt: Instant,
    val zone: ZoneId,
    val medications: List<ReportMedication>,
    val adherence: Adherence,
    /** Tomas omitidas u olvidadas del periodo, de la más reciente a la más antigua. */
    val notTaken: List<IntakeRecord>
)

/** Medicamento con sus horarios y, si es "según necesidad", cuántas veces se tomó en el periodo. */
data class ReportMedication(
    val medication: Medication,
    val schedules: List<Schedule>,
    val asNeededCount: Int = 0
)

/** Convierte el reporte en un archivo para compartir (PDF). Devuelve la dirección (content://) del archivo. */
interface ReportExporter {
    suspend fun export(report: DoctorReport): String
}
