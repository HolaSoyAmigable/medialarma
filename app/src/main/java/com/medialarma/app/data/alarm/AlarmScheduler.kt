package com.medialarma.app.data.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.medialarma.app.data.local.db.AppDatabase
import com.medialarma.app.data.mapper.toDomain
import com.medialarma.app.data.local.db.SyncState
import com.medialarma.app.domain.schedule.DoseCalculator
import com.medialarma.app.domain.schedule.ReminderPlanner
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

/**
 * Programa una alarma por horario: la de su siguiente evento. Cuando suena (DoseAlarmReceiver) se muestra la
 * notificación y se vuelve a llamar a [rescheduleAll], que programa la siguiente.
 *
 * El siguiente evento de un horario es el más próximo entre:
 * - la siguiente toma (a su hora), y
 * - si la última toma sigue pendiente, su re-aviso (a los 15 y 30 min) o el momento de marcarla como olvidada
 *   (a los 45 min). Ver [ReminderPlanner].
 *
 * Se llama también al arrancar la app, tras cada cambio local, tras sincronizar y al reiniciar el teléfono
 * o cambiar la hora (BootReceiver), porque Android borra las alarmas al reiniciar.
 *
 * Si el usuario no concedió "Alarmas y recordatorios" (Android 12+), se usa una alarma inexacta: suena,
 * pero puede retrasarse unos minutos.
 */
class AlarmScheduler(
    private val context: Context,
    private val database: AppDatabase,
    private val now: () -> Instant = { Instant.now() }
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val mutex = Mutex()

    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    suspend fun rescheduleAll() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val medications = database.medicationDao().getAll().map { it.toDomain() }.associateBy { it.id }
            val intakes = database.intakeDao()
            val schedules = database.scheduleDao().getAll().map { it.toDomain() }
            val zone = ZoneId.systemDefault()
            val instant = now()

            val scheduled = mutableSetOf<String>()
            for (schedule in schedules) {
                val medication = medications[schedule.medicationId] ?: continue
                var event: Pair<DoseRef, Instant>? = null

                // ¿La última toma sigue pendiente y aún está dentro de los 45 minutos? Entonces toca su re-aviso.
                val previous = DoseCalculator.previousOccurrence(schedule, medication, instant, zone)
                if (previous != null && Duration.between(previous, instant) < ReminderPlanner.MISSED_AFTER) {
                    val recorded = intakes.findBySlot(medication.id, previous.toEpochMilli())
                        ?.takeIf { it.syncState != SyncState.PENDING_DELETE } != null
                    if (!recorded) {
                        ReminderPlanner.nextStep(previous, instant)?.let { step ->
                            event = DoseRef(medication.id, schedule.id, previous.toEpochMilli(), step.attempt) to step.at
                        }
                    }
                }

                val next = DoseCalculator.nextOccurrence(schedule, medication, instant, zone)
                val current = event
                if (next != null && (current == null || next.isBefore(current.second))) {
                    event = DoseRef(medication.id, schedule.id, next.toEpochMilli()) to next
                }

                val (dose, at) = event ?: continue
                setAlarm(dose, at, schedule.id)
                scheduled += schedule.id
            }

            // Cancela las alarmas de horarios que ya no existen o que ya no tienen próximas tomas.
            val previous = prefs.getStringSet(KEY_SCHEDULED, emptySet()).orEmpty()
            (previous - scheduled).forEach { cancelAlarm(it) }
            prefs.edit().putStringSet(KEY_SCHEDULED, scheduled).apply()
        }
    }

    suspend fun cancelAll() = withContext(Dispatchers.IO) {
        mutex.withLock {
            prefs.getStringSet(KEY_SCHEDULED, emptySet()).orEmpty().forEach { cancelAlarm(it) }
            prefs.edit().remove(KEY_SCHEDULED).apply()
        }
    }

    private fun setAlarm(dose: DoseRef, atInstant: Instant, scheduleId: String) {
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            dose.putInto(alarmIntent(scheduleId)),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val at = atInstant.toEpochMilli()
        try {
            if (canScheduleExact()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent)
            }
        } catch (e: SecurityException) {
            // El permiso de alarmas exactas se retiró justo ahora: alarma inexacta.
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent)
        }
    }

    private fun cancelAlarm(scheduleId: String) {
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            alarmIntent(scheduleId),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    /** Un Intent por horario (la data lo identifica): reprogramar reemplaza la alarma anterior del mismo horario. */
    private fun alarmIntent(scheduleId: String): Intent =
        Intent(context, DoseAlarmReceiver::class.java)
            .setAction(DoseAlarmReceiver.ACTION_DOSE_ALARM)
            .setData(Uri.parse("medialarma://alarm/$scheduleId"))

    private companion object {
        const val PREFS = "alarms"
        const val KEY_SCHEDULED = "scheduledIds"
    }
}
