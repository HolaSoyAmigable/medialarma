package com.medialarma.app.domain.schedule

import com.medialarma.app.domain.model.Intake
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.model.TodayItem
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object TodayPlanner {
    /** Margen alrededor de la hora programada en el que agitar el teléfono confirma la toma. */
    val SHAKE_WINDOW: Duration = Duration.ofMinutes(60)

    /** Une las tomas programadas del día con los registros por (medicamento, hora programada). */
    fun buildItems(
        date: LocalDate,
        medications: List<Medication>,
        schedules: List<Schedule>,
        intakes: List<Intake>,
        now: Instant,
        zone: ZoneId
    ): List<TodayItem> {
        val bySlot = intakes.associateBy { it.medicationId to it.scheduledAt }
        return DoseCalculator.dosesOn(date, medications, schedules, zone).map { dose ->
            val intake = bySlot[dose.medication.id to dose.scheduledAt]
            TodayItem(dose, intake, isOverdue = intake == null && dose.scheduledAt.isBefore(now))
        }
    }

    /**
     * La toma que se confirma al agitar: la pendiente más cercana a [now] dentro de ±[SHAKE_WINDOW].
     * null si no hay ninguna (así agitar el teléfono por accidente no registra nada).
     */
    fun doseToConfirm(items: List<TodayItem>, now: Instant): TodayItem? =
        items.filter { it.intake == null }
            .map { it to Duration.between(it.dose.scheduledAt, now).abs() }
            .filter { (_, distance) -> distance <= SHAKE_WINDOW }
            .minByOrNull { (_, distance) -> distance }
            ?.first
}
