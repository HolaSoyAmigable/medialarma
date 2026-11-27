package com.medialarma.app.domain.schedule

import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.model.Schedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class DoseCalculatorTest {
    private val zone = ZoneId.of("America/Mexico_City")

    // 2026-11-25 es miércoles
    private val wednesday = LocalDate.of(2026, 11, 25)

    private fun med(
        id: String = "m1",
        active: Boolean = true,
        start: String = "2026-11-01",
        end: String? = null,
        name: String = "Paracetamol"
    ) = Medication(id, name, "500 mg", null, start, end, active)

    private fun schedule(
        id: String = "s1",
        medicationId: String = "m1",
        time: LocalTime = LocalTime.of(8, 0),
        days: Set<DayOfWeek> = DaysOfWeekCodec.ALL_DAYS
    ) = Schedule(id, medicationId, time, days)

    private fun at(date: LocalDate, h: Int, m: Int = 0): Instant = ZonedDateTime.of(date, LocalTime.of(h, m), zone).toInstant()

    @Test
    fun dosesOnOrdenaPorHoraYUsaLaZona() {
        val doses = DoseCalculator.dosesOn(
            wednesday,
            listOf(med()),
            listOf(schedule("s2", time = LocalTime.of(21, 0)), schedule("s1", time = LocalTime.of(8, 0))),
            zone
        )
        assertEquals(listOf("s1", "s2"), doses.map { it.scheduleId })
        assertEquals(at(wednesday, 8), doses[0].scheduledAt)
    }

    @Test
    fun dosesOnRespetaDiasActivoYFechas() {
        val onlyMonday = schedule(days = setOf(DayOfWeek.MONDAY))
        assertTrue(DoseCalculator.dosesOn(wednesday, listOf(med()), listOf(onlyMonday), zone).isEmpty())
        assertTrue(DoseCalculator.dosesOn(wednesday, listOf(med(active = false)), listOf(schedule()), zone).isEmpty())
        assertTrue(DoseCalculator.dosesOn(wednesday, listOf(med(start = "2026-11-26")), listOf(schedule()), zone).isEmpty())
        assertTrue(DoseCalculator.dosesOn(wednesday, listOf(med(end = "2026-11-24")), listOf(schedule()), zone).isEmpty())
        // Las fechas de inicio y fin están incluidas
        assertEquals(1, DoseCalculator.dosesOn(wednesday, listOf(med(start = "2026-11-25", end = "2026-11-25")), listOf(schedule()), zone).size)
    }

    @Test
    fun dosesOnIgnoraHorariosDeMedicamentosQueNoEstan() {
        assertTrue(DoseCalculator.dosesOn(wednesday, listOf(med()), listOf(schedule(medicationId = "otro")), zone).isEmpty())
    }

    @Test
    fun nextOccurrenceHoyMasTardeOMananaSiYaPaso() {
        val s = schedule(time = LocalTime.of(20, 0))
        assertEquals(at(wednesday, 20), DoseCalculator.nextOccurrence(s, med(), at(wednesday, 10), zone))
        assertEquals(at(wednesday.plusDays(1), 20), DoseCalculator.nextOccurrence(s, med(), at(wednesday, 20), zone))
    }

    @Test
    fun nextOccurrenceSaltaAlSiguienteDiaPermitido() {
        val s = schedule(days = setOf(DayOfWeek.MONDAY))
        // Del miércoles 25 al lunes 30
        assertEquals(at(LocalDate.of(2026, 11, 30), 8), DoseCalculator.nextOccurrence(s, med(), at(wednesday, 9), zone))
    }

    @Test
    fun nextOccurrenceEmpiezaEnLaFechaDeInicioYTerminaEnLaDeFin() {
        assertEquals(
            at(LocalDate.of(2026, 12, 10), 8),
            DoseCalculator.nextOccurrence(schedule(), med(start = "2026-12-10"), at(wednesday, 9), zone)
        )
        assertNull(DoseCalculator.nextOccurrence(schedule(), med(end = "2026-11-25"), at(wednesday, 9), zone))
        assertNull(DoseCalculator.nextOccurrence(schedule(), med(active = false), at(wednesday, 7), zone))
    }
}
