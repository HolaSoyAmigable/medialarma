package com.medialarma.app.domain.schedule

import com.medialarma.app.domain.model.Intake
import com.medialarma.app.domain.model.IntakeStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class AdherenceCalculatorTest {
    private fun intake(id: String, med: String, status: IntakeStatus) =
        Intake(id, med, null, Instant.parse("2026-11-25T14:00:00Z"), status, null)

    @Test
    fun porcentajeRedondeaMitadHaciaArribaComoLaApi() {
        assertEquals(6.3, AdherenceCalculator.percent(1, 16)!!, 0.0) // 6.25 -> 6.3
        assertEquals(66.7, AdherenceCalculator.percent(2, 3)!!, 0.0)
        assertEquals(100.0, AdherenceCalculator.percent(4, 4)!!, 0.0)
        assertNull(AdherenceCalculator.percent(0, 0))
    }

    @Test
    fun calculaTotalesYPorMedicamento() {
        val result = AdherenceCalculator.calculate(
            listOf(
                intake("1", "a", IntakeStatus.TAKEN),
                intake("2", "a", IntakeStatus.SKIPPED),
                intake("3", "b", IntakeStatus.MISSED),
                intake("4", "b", IntakeStatus.TAKEN)
            ),
            mapOf("a" to "Ibuprofeno", "b" to "Amoxicilina")
        )
        assertEquals(4L, result.total)
        assertEquals(2L, result.taken)
        assertEquals(1L, result.skipped)
        assertEquals(1L, result.missed)
        assertEquals(50.0, result.percent!!, 0.0)
        assertEquals(listOf("Amoxicilina", "Ibuprofeno"), result.byMedication.map { it.name })
        assertTrue(result.calculatedOffline)
    }

    @Test
    fun sinTomasElPorcentajeEsNull() {
        val result = AdherenceCalculator.calculate(emptyList(), emptyMap())
        assertEquals(0L, result.total)
        assertNull(result.percent)
    }
}
