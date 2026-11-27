package com.medialarma.app.domain.repository

import java.time.Instant
import java.time.ZoneId

/** Recordatorios en el teléfono (alarmas y notificaciones locales). */
interface ReminderRepository {
    /** Quita la notificación de una toma si sigue visible (por ejemplo, al registrarla desde la pantalla Hoy). */
    fun dismissDose(medicationId: String, scheduleId: String?, scheduledAt: Instant)
}

/** Sincronización con la API en segundo plano. */
interface SyncRepository {
    fun requestSync()
}

/** Reloj y zona horaria; en las pruebas se reemplaza por uno fijo. */
interface TimeProvider {
    fun now(): Instant
    fun zone(): ZoneId
}
