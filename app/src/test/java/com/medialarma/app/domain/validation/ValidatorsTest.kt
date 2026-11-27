package com.medialarma.app.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsTest {
    @Test
    fun correoValido() {
        assertTrue(Validators.isValidEmail("ana@correo.com"))
    }

    @Test
    fun correoInvalido() {
        assertFalse(Validators.isValidEmail("ana"))
        assertFalse(Validators.isValidEmail("ana@correo"))
    }

    @Test
    fun contrasenaDebeTenerOchoBytes() {
        assertFalse(Validators.isValidPassword("1234567"))
        assertTrue(Validators.isValidPassword("12345678"))
    }

    @Test
    fun contrasenaCuentaBytesComoLaApi() {
        // 7 caracteres pero 9 bytes: la API la acepta, así que la app también.
        assertTrue(Validators.isValidPassword("ñandú12"))
        assertTrue(Validators.isValidPassword("a".repeat(72)))
        assertFalse(Validators.isValidPassword("a".repeat(73)))
        // 37 ñ = 74 bytes: supera el límite de BCrypt aunque sean menos de 72 caracteres.
        assertFalse(Validators.isValidPassword("ñ".repeat(37)))
    }

    @Test
    fun zonaHorariaSoloSiEsIana() {
        assertEquals("America/Mexico_City", Validators.deviceTimezone("America/Mexico_City"))
        assertNull(Validators.deviceTimezone("GMT+05:30"))
        assertNull(Validators.deviceTimezone("Zona/Inventada"))
    }

    @Test
    fun fechaDebeExistirEnElCalendario() {
        assertTrue(Validators.isValidDate("2026-11-08"))
        assertFalse(Validators.isValidDate("2026-02-30"))
        assertFalse(Validators.isValidDate("08/11/2026"))
    }
}