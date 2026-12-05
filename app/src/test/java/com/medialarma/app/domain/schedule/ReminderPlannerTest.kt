package com.medialarma.app.domain.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

/** Re-aviso: a los 15 y 30 minutos vuelve a sonar; a los 45 la toma se marca como olvidada. */
class ReminderPlannerTest {
    private val dose = Instant.parse("2026-12-01T14:00:00Z")

    @Test
    fun aLaHoraTocaElPrimerReAvisoALos15() {
        val step = ReminderPlanner.nextStep(dose, dose)!!
        assertEquals(ReminderPlanner.Kind.REMINDER, step.kind)
        assertEquals(1, step.attempt)
        assertEquals(dose.plusSeconds(15 * 60), step.at)
    }

    @Test
    fun despuesDelPrimerReAvisoTocaElSegundo() {
        val step = ReminderPlanner.nextStep(dose, dose.plusSeconds(15 * 60))!!
        assertEquals(2, step.attempt)
        assertEquals(dose.plusSeconds(30 * 60), step.at)
    }

    @Test
    fun despuesDelSegundoSeMarcaOlvidadaALos45() {
        val step = ReminderPlanner.nextStep(dose, dose.plusSeconds(31 * 60))!!
        assertEquals(ReminderPlanner.Kind.MARK_MISSED, step.kind)
        assertEquals(3, step.attempt)
        assertEquals(dose.plusSeconds(45 * 60), step.at)
    }

    @Test
    fun pasados45MinutosYaNoHayPasos() {
        assertNull(ReminderPlanner.nextStep(dose, dose.plusSeconds(45 * 60)))
        assertNull(ReminderPlanner.nextStep(dose, dose.plusSeconds(3 * 3600)))
    }

    @Test
    fun laVentanaEsDe45Minutos() {
        assertEquals(45L, ReminderPlanner.MISSED_AFTER.toMinutes())
    }
}
