package com.medialarma.app.data.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.medialarma.app.data.local.db.SyncState
import com.medialarma.app.domain.model.Instruction
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.schedule.ReminderPlanner
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * Suena la alarma de un horario y, si la toma aún no se registró:
 * - paso 0 (a la hora) y pasos 1 y 2 (re-avisos a los 15 y 30 min): muestra la notificación;
 * - paso 3 (a los 45 min): la registra como OLVIDADA. Al sincronizar, la API avisa a los cuidadores.
 * Después programa el siguiente evento del horario.
 */
class DoseAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_DOSE_ALARM) return
        val dose = DoseRef.from(intent) ?: return
        val deps = ReceiverDependencies.from(context)
        val pending = goAsync()
        deps.appScope().launch {
            try {
                val medication = deps.database().medicationDao().getById(dose.medicationId)
                val alreadyRecorded = deps.intakeRepository()
                    .findBySlot(dose.medicationId, Instant.ofEpochMilli(dose.scheduledAtMillis)) != null
                if (medication != null && medication.syncState != SyncState.PENDING_DELETE && !alreadyRecorded) {
                    if (dose.step > ReminderPlanner.REMINDERS) {
                        deps.intakeRepository().recordDose(
                            medicationId = dose.medicationId,
                            scheduleId = dose.scheduleId,
                            scheduledAt = Instant.ofEpochMilli(dose.scheduledAtMillis),
                            status = IntakeStatus.MISSED,
                            takenAt = null
                        )
                        deps.doseNotifier().cancel(dose)
                    } else {
                        deps.doseNotifier().showDose(
                            dose,
                            medication.name,
                            medication.dosage,
                            Instruction.parseCsv(medication.instructions)
                        )
                    }
                }
                deps.alarmScheduler().rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_DOSE_ALARM = "com.medialarma.app.action.DOSE_ALARM"
    }
}
