package com.medialarma.app.domain.schedule

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek

class DaysOfWeekCodecTest {
    @Test
    fun convierteEntreIsoYTexto() {
        val days = setOf(DayOfWeek.FRIDAY, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        assertEquals(listOf(1, 3, 5), DaysOfWeekCodec.toIso(days))
        assertEquals("1,3,5", DaysOfWeekCodec.toStorage(days))
        assertEquals(days, DaysOfWeekCodec.fromStorage("1,3,5"))
    }

    @Test
    fun ignoraValoresInvalidos() {
        assertEquals(setOf(DayOfWeek.SUNDAY), DaysOfWeekCodec.fromIso(listOf(0, 7, 8)))
        assertEquals(emptySet<DayOfWeek>(), DaysOfWeekCodec.fromStorage(""))
    }
}
