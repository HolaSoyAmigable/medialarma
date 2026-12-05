package com.medialarma.app.domain.schedule

import com.medialarma.app.domain.model.Instruction
import com.medialarma.app.domain.model.Intake
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.model.Schedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Inventario, "solo cuando lo necesito" e instrucciones. */
class AsNeededAndStockTest {
    private val zone = ZoneId.of("America/Mexico_City")
    private val date = LocalDate.of(2026, 12, 1)
    private val scheduled = Medication("m1", "Losartán", "50 mg", null, "2026-11-01", null, true)
    private val prn = Medication("m2", "Paracetamol", "500 mg", null, "2026-11-01", null, true, asNeeded = true, maxDailyDoses = 2)

    private fun intake(id: String, med: String, at: String, status: IntakeStatus = IntakeStatus.TAKEN) =
        Intake(id, med, null, Instant.parse(at), status, if (status == IntakeStatus.TAKEN) Instant.parse(at) else null)

    @Test
    fun unMedicamentoSegunNecesidadNoGeneraTomasNiAlarmas() {
        val schedule = Schedule("s1", "m2", LocalTime.of(8, 0), DayOfWeek.entries.toSet())
        assertTrue(DoseCalculator.dosesOn(date, listOf(prn), listOf(schedule), zone).isEmpty())
        assertNull(DoseCalculator.nextOccurrence(schedule, prn, Instant.parse("2026-12-01T00:00:00Z"), zone))
    }

    @Test
    fun segunNecesidadCuentaLasTomasDeHoyYDetectaElMaximo() {
        val items = TodayPlanner.buildAsNeeded(
            date,
            listOf(scheduled, prn),
            listOf(
                intake("a", "m2", "2026-12-01T15:00:00Z"),
                intake("b", "m2", "2026-12-01T18:00:00Z"),
                intake("c", "m1", "2026-12-01T14:00:00Z")
            )
        )
        val item = items.single()
        assertEquals("m2", item.medication.id)
        assertEquals(2, item.count)
        assertEquals("b", item.takenToday.first().id) // la más reciente primero
        assertTrue(item.limitReached)
    }

    @Test
    fun elCumplimientoNoCuentaLosMedicamentosSegunNecesidad() {
        val result = AdherenceCalculator.calculate(
            listOf(
                intake("1", "m1", "2026-12-01T14:00:00Z"),
                intake("2", "m1", "2026-12-01T20:00:00Z", IntakeStatus.MISSED),
                intake("3", "m2", "2026-12-01T15:00:00Z")
            ),
            mapOf("m1" to "Losartán", "m2" to "Paracetamol"),
            asNeededIds = setOf("m2")
        )
        assertEquals(2L, result.total)
        assertEquals(50.0, result.percent!!, 0.0)
        assertEquals(listOf("m1"), result.byMedication.map { it.medicationId })
    }

    @Test
    fun pocasPastillasSegunElUmbral() {
        assertFalse(scheduled.isLowStock) // sin inventario
        assertTrue(scheduled.copy(stock = 5).isLowStock) // umbral por defecto: 5
        assertFalse(scheduled.copy(stock = 6).isLowStock)
        assertTrue(scheduled.copy(stock = 10, refillThreshold = 10).isLowStock)
    }

    @Test
    fun instruccionesIdaYVueltaEnTexto() {
        val set = setOf(Instruction.BEFORE_BED, Instruction.WITH_FOOD)
        val csv = Instruction.toCsv(set)
        assertEquals("WITH_FOOD,BEFORE_BED", csv)
        assertEquals(set, Instruction.parseCsv(csv))
        assertEquals(setOf(Instruction.NO_DAIRY), Instruction.parse(listOf("NO_DAIRY", "DESCONOCIDA")))
        assertTrue(Instruction.parseCsv("").isEmpty())
    }
}
