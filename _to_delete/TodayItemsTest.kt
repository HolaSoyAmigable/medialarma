package com.medialarma.app.presentation

import com.medialarma.app.domain.model.Intake
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.schedule.DaysOfWeekCodec
import com.medialarma.app.presentation.today.buildTodayItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class TodayItemsTest {
    private val zone = ZoneId.of("America/Mexico_City")
    private val date = LocalDate.of(2026, 11, 25)
    private val med = Medication("m1", "Paracetamol", "500 mg", null, "2026-11-01", null, true)
    private val morning = Schedule("s1", "m1", LocalTime.of(8, 0), DaysOfWeekCodec.ALL_DAYS)
    private val night = Schedule("s2", "m1", LocalTime.of(21, 0), DaysOfWeekCodec.ALL_DAYS)

    private fun at(h: Int) = ZonedDateTime.of(date, LocalTime.of(h, 0), zone).toInstant()

    @Test
    fun uneTomasConRegistrosYMarcaAtrasadas() {
        val taken = Intake("i1", "m1", "s1", at(8), IntakeStatus.TAKEN, at(8))
        val items = buildTodayItems(date, listOf(med), listOf(night, morning), listOf(taken), now = at(22), zone = zone)

        assertEquals(2, items.size)
        assertEquals(taken, items[0].intake)
        assertFalse(items[0].isOverdue)
        assertNull(items[1].intake)
        assertTrue(items[1].isOverdue) // 21:00 pendiente y ya son las 22:00
    }

    @Test
    fun unaTomaFuturaNoEstaAtrasada() {
        val items = buildTodayItems(date, listOf(med), listOf(night), emptyList(), now = at(10), zone = zone)
        assertFalse(items.single().isOverdue)
    }
}
