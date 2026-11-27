package com.medialarma.app.domain.schedule

import java.time.DayOfWeek

/**
 * Conversión de los días de la semana. La API usa enteros ISO (1 = lunes ... 7 = domingo);
 * la base local los guarda como texto "1,3,5".
 */
object DaysOfWeekCodec {
    val ALL_DAYS: Set<DayOfWeek> = DayOfWeek.entries.toSet()
    val WEEKDAYS: Set<DayOfWeek> = setOf(
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
    )

    fun toIso(days: Set<DayOfWeek>): List<Int> = days.map { it.value }.sorted()

    /** Ignora valores fuera de 1..7 en lugar de fallar. */
    fun fromIso(values: List<Int>): Set<DayOfWeek> =
        values.filter { it in 1..7 }.map { DayOfWeek.of(it) }.toSet()

    fun toStorage(days: Set<DayOfWeek>): String = toIso(days).joinToString(",")

    fun fromStorage(text: String): Set<DayOfWeek> =
        fromIso(text.split(',').mapNotNull { it.trim().toIntOrNull() })
}
