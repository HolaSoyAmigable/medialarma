package com.medialarma.app.domain.validation

import java.text.ParseException
import java.text.SimpleDateFormat
import java.time.ZoneId
import java.util.Locale

object Validators {
    const val PASSWORD_MIN_BYTES = 8
    const val PASSWORD_MAX_BYTES = 72

    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    private val DATE = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun isValidEmail(value: String): Boolean {
        val v = value.trim()
        return v.length <= 254 && EMAIL.matches(v)
    }

    /**
     * Igual que la API: de 8 a 72 bytes en UTF-8 (límite de BCrypt). Se cuentan bytes, no caracteres:
     * la ñ y las letras con acento ocupan 2, así que "ñandú12" (7 caracteres, 9 bytes) es válida.
     */
    fun isValidPassword(value: String): Boolean =
        value.toByteArray(Charsets.UTF_8).size in PASSWORD_MIN_BYTES..PASSWORD_MAX_BYTES

    /**
     * Zona horaria para el registro: la del teléfono si es un identificador IANA que la API reconoce
     * (por ejemplo America/Mexico_City). Si no lo es (algunos equipos devuelven "GMT+05:30"), null:
     * así no se envía y la API usa su zona por defecto en lugar de rechazar el registro.
     */
    fun deviceTimezone(id: String = ZoneId.systemDefault().id): String? =
        id.takeIf { it.contains('/') && it in ZoneId.getAvailableZoneIds() }

    fun isValidName(value: String): Boolean = value.trim().length in 1..60

    /**
     * Teléfono opcional (mismas reglas que la API): vacío es válido; si no, dígitos, espacios, paréntesis,
     * guiones y un + inicial, con 7 a 15 dígitos y máximo 20 caracteres.
     */
    fun isValidPhone(value: String): Boolean {
        val phone = value.trim()
        if (phone.isEmpty()) return true
        val digits = phone.count { it.isDigit() }
        return phone.length <= 20 && PHONE_CHARS.matches(phone) && digits in 7..15
    }

    private val PHONE_CHARS = Regex("^\\+?[0-9 ()-]+$")

    /** Fecha yyyy-MM-dd real (rechaza 2026-02-30). */
    fun isValidDate(value: String): Boolean {
        val v = value.trim()
        if (!DATE.matches(v)) return false
        return try {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            format.isLenient = false
            format.parse(v) != null
        } catch (e: ParseException) {
            false
        }
    }
}
