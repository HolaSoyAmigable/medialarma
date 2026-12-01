package com.medialarma.app.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.medialarma.app.R
import com.medialarma.app.domain.schedule.DaysOfWeekCodec
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formato regional de México para fechas con nombre de día y mes. */
val APP_LOCALE: Locale = Locale.forLanguageTag("es-MX")

private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")
private val LONG_DATE_FORMAT = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", APP_LOCALE)
private val NUMERIC_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val FULL_DATE_FORMAT = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", APP_LOCALE)
private val SHORT_DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", APP_LOCALE)

fun LocalTime.formatHm(): String = format(TIME_FORMAT)

fun Instant.formatHm(zone: ZoneId = ZoneId.systemDefault()): String = atZone(zone).format(TIME_FORMAT)

/** "miércoles 25 de noviembre" con la primera letra en mayúscula. */
fun LocalDate.formatLong(): String =
    format(LONG_DATE_FORMAT).replaceFirstChar { it.titlecase(APP_LOCALE) }

/** "30/11/2026" (campos de fecha). */
fun LocalDate.formatNumeric(): String = format(NUMERIC_DATE_FORMAT)

/** "1 de noviembre de 2026" */
fun LocalDate.formatFull(): String = format(FULL_DATE_FORMAT)

/** Convierte "AAAA-MM-DD" (como se guarda) en fecha; null si está vacía o no es válida. */
fun String.toLocalDateOrNull(): LocalDate? = runCatching { LocalDate.parse(trim()) }.getOrNull()

/** "AAAA-MM-DD" a "1 de noviembre de 2026"; si no es una fecha válida se deja como está. */
fun String.formatStoredDate(): String = toLocalDateOrNull()?.formatFull() ?: this

/** "mié 25 nov, 08:00" */
fun Instant.formatShortDateTime(zone: ZoneId = ZoneId.systemDefault()): String =
    atZone(zone).format(SHORT_DATE_TIME_FORMAT)

/** "Todos los días", "Lunes a viernes" o la lista corta ("L, X, V"). */
@Composable
fun daysSummary(days: Set<DayOfWeek>): String {
    val shortNames = stringArrayResource(R.array.days_short)
    return when (days) {
        DaysOfWeekCodec.ALL_DAYS -> stringResource(R.string.days_every_day)
        DaysOfWeekCodec.WEEKDAYS -> stringResource(R.string.days_weekdays)
        else -> days.sortedBy { it.value }.joinToString(", ") { shortNames[it.value - 1] }
    }
}
