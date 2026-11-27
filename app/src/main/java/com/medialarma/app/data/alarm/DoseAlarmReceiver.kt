package com.medialarma.app.data.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.medialarma.app.data.local.db.SyncState
import kotlinx.coroutines.launch
import java.time.Instant

/** Suena la alarma de un horario: muestra la notificación (si la toma no se registró ya) y programa la siguiente. */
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
                    deps.doseNotifier().showDose(dose, medication.name, medication.dosage)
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
