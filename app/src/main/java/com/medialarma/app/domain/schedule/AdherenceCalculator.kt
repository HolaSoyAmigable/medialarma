package com.medialarma.app.domain.schedule

import com.medialarma.app.domain.model.Adherence
import com.medialarma.app.domain.model.Intake
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.MedicationAdherence
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Misma fórmula que la API (GET /stats/adherence): tomadas / total * 100, redondeado a un decimal
 * (mitad hacia arriba) y null cuando no hay tomas. Se usa cuando no hay conexión.
 */
object AdherenceCalculator {

    fun calculate(intakes: List<Intake>, medicationNames: Map<String, String>): Adherence {
        val byMedication = intakes.groupBy { it.medicationId }.map { (medicationId, list) ->
            val taken = list.count { it.status == IntakeStatus.TAKEN }.toLong()
            val total = list.size.toLong()
            MedicationAdherence(medicationId, medicationNames[medicationId], total, taken, percent(taken, total))
        }.sortedWith(compareBy<MedicationAdherence>({ it.name?.lowercase() ?: "￿" }, { it.medicationId }))

        val taken = intakes.count { it.status == IntakeStatus.TAKEN }.toLong()
        val total = intakes.size.toLong()
        return Adherence(
            total = total,
            taken = taken,
            skipped = intakes.count { it.status == IntakeStatus.SKIPPED }.toLong(),
            missed = intakes.count { it.status == IntakeStatus.MISSED }.toLong(),
            percent = percent(taken, total),
            byMedication = byMedication,
            calculatedOffline = true
        )
    }

    fun percent(taken: Long, total: Long): Double? {
        if (total == 0L) return null
        return BigDecimal(taken)
            .multiply(BigDecimal(100))
            .divide(BigDecimal(total), 1, RoundingMode.HALF_UP)
            .toDouble()
    }
}
