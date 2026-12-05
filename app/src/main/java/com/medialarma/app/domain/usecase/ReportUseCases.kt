package com.medialarma.app.domain.usecase

import com.medialarma.app.domain.model.DoctorReport
import com.medialarma.app.domain.model.IntakeRecord
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.ReportExporter
import com.medialarma.app.domain.model.ReportMedication
import com.medialarma.app.domain.repository.IntakeRepository
import com.medialarma.app.domain.repository.MedicationRepository
import com.medialarma.app.domain.repository.ProfileRepository
import com.medialarma.app.domain.repository.ScheduleRepository
import com.medialarma.app.domain.repository.TimeProvider
import com.medialarma.app.domain.schedule.AdherenceCalculator
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Arma el reporte para el médico de los últimos [days] días con los datos del teléfono. El cumplimiento se
 * calcula aquí (misma fórmula que la API) para que el reporte salga igual con o sin conexión.
 */
class BuildDoctorReportUseCase @Inject constructor(
    private val medications: MedicationRepository,
    private val schedules: ScheduleRepository,
    private val intakes: IntakeRepository,
    private val profile: ProfileRepository,
    private val time: TimeProvider
) {
    suspend operator fun invoke(days: Long): DoctorReport {
        val zone = time.zone()
        val now = time.now()
        val today = now.atZone(zone).toLocalDate()
        val firstDay = today.minusDays(days - 1)
        val from = firstDay.atStartOfDay(zone).toInstant()
        val to = today.plusDays(1).atStartOfDay(zone).toInstant()

        val meds = medications.observeMedications().first()
        val allSchedules = schedules.observeAllSchedules().first()
        val recorded = intakes.getIntakes(from, to)
        val names = meds.associate { it.id to it.name }
        val asNeededIds = meds.filter { it.asNeeded }.map { it.id }.toSet()

        val reportMedications = meds.map { med ->
            ReportMedication(
                medication = med,
                schedules = if (med.asNeeded) emptyList() else allSchedules.filter { it.medicationId == med.id }.sortedBy { it.time },
                asNeededCount = if (med.asNeeded) recorded.count { it.medicationId == med.id && it.status == IntakeStatus.TAKEN } else 0
            )
        }
        val notTaken = recorded
            .filter { it.status != IntakeStatus.TAKEN && it.medicationId !in asNeededIds }
            .sortedByDescending { it.scheduledAt }
            .map { IntakeRecord(it, names[it.medicationId]) }

        return DoctorReport(
            patientName = profile.getProfile().getOrNull()?.displayName,
            from = firstDay,
            to = today,
            generatedAt = now,
            zone = zone,
            medications = reportMedications,
            adherence = AdherenceCalculator.calculate(recorded, names, asNeededIds).copy(calculatedOffline = false),
            notTaken = notTaken
        )
    }
}

/** Genera el PDF del reporte. Devuelve la dirección del archivo para compartirlo. */
class ExportDoctorReportUseCase @Inject constructor(private val exporter: ReportExporter) {
    suspend operator fun invoke(report: DoctorReport): Result<String> = runCatching { exporter.export(report) }
}
