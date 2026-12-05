package com.medialarma.app.domain.schedule

import com.medialarma.app.domain.model.Dose
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.model.Schedule
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Calcula cuándo toca cada toma a partir de los horarios. Funciones puras: no leen el reloj ni la zona
 * del teléfono, así que se pueden probar con fechas fijas.
 *
 * Un horario solo genera tomas si su medicamento está activo, no es "solo cuando lo necesito" y la fecha cae
 * entre startDate y endDate (ambas incluidas). Si una hora no existe por el cambio de horario de verano, ZonedDateTime la mueve a la
 * siguiente hora válida.
 */
object DoseCalculator {

    /** Tomas de un día, ordenadas por hora y luego por nombre del medicamento. */
    fun dosesOn(
        date: LocalDate,
        medications: List<Medication>,
        schedules: List<Schedule>,
        zone: ZoneId
    ): List<Dose> {
        val byId = medications.associateBy { it.id }
        return schedules.mapNotNull { schedule ->
            val medication = byId[schedule.medicationId] ?: return@mapNotNull null
            if (!appliesOn(medication, schedule, date)) return@mapNotNull null
            Dose(
                scheduleId = schedule.id,
                medication = medication,
                scheduledAt = ZonedDateTime.of(date, schedule.time, zone).toInstant(),
                time = schedule.time
            )
        }.sortedWith(compareBy<Dose>({ it.scheduledAt }, { it.medication.name.lowercase() }))
    }

    /** Siguiente momento estrictamente posterior a [after] en que toca el horario, o null si ya no habrá más. */
    fun nextOccurrence(schedule: Schedule, medication: Medication, after: Instant, zone: ZoneId): Instant? {
        if (!medication.active || medication.asNeeded || schedule.days.isEmpty()) return null
        val start = parseDate(medication.startDate) ?: return null
        val end = medication.endDate?.let { parseDate(it) }
        val firstDay = maxOf(after.atZone(zone).toLocalDate(), start)
        // 8 días bastan: cubren la semana completa más el caso de que hoy ya pasó la hora.
        for (offset in 0L..7L) {
            val date = firstDay.plusDays(offset)
            if (end != null && date.isAfter(end)) return null
            if (date.dayOfWeek !in schedule.days) continue
            val candidate = ZonedDateTime.of(date, schedule.time, zone).toInstant()
            if (candidate.isAfter(after)) return candidate
        }
        return null
    }

    fun appliesOn(medication: Medication, schedule: Schedule, date: LocalDate): Boolean {
        if (!medication.active || medication.asNeeded || date.dayOfWeek !in schedule.days) return false
        val start = parseDate(medication.startDate) ?: return false
        val end = medication.endDate?.let { parseDate(it) }
        return !date.isBefore(start) && (end == null || !date.isAfter(end))
    }

    /** Último momento anterior o igual a [atOrBefore] en que tocó el horario (máximo 8 días atrás), o null. */
    fun previousOccurrence(schedule: Schedule, medication: Medication, atOrBefore: Instant, zone: ZoneId): Instant? {
        if (!medication.active || medication.asNeeded || schedule.days.isEmpty()) return null
        val today = atOrBefore.atZone(zone).toLocalDate()
        for (offset in 0L..7L) {
            val date = today.minusDays(offset)
            if (!appliesOn(medication, schedule, date)) continue
            val candidate = ZonedDateTime.of(date, schedule.time, zone).toInstant()
            if (!candidate.isAfter(atOrBefore)) return candidate
        }
        return null
    }

    /** true si el medicamento está vigente en [date] (activo y dentro de sus fechas), con o sin horario. */
    fun isWithinDates(medication: Medication, date: LocalDate): Boolean {
        if (!medication.active) return false
        val start = parseDate(medication.startDate) ?: return false
        val end = medication.endDate?.let { parseDate(it) }
        return !date.isBefore(start) && (end == null || !date.isAfter(end))
    }

    private fun parseDate(text: String): LocalDate? = runCatching { LocalDate.parse(text.trim()) }.getOrNull()
}
