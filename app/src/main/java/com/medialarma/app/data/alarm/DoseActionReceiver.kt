package com.medialarma.app.data.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.medialarma.app.domain.model.IntakeStatus
import kotlinx.coroutines.launch
import java.time.Instant

/** Botones "Tomada" y "Omitir" de la notificación: registran la toma sin abrir la app. */
class DoseActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = when (intent.action) {
            ACTION_TAKEN -> IntakeStatus.TAKEN
            ACTION_SKIP -> IntakeStatus.SKIPPED
            else -> return
        }
        val dose = DoseRef.from(intent) ?: return
        val deps = ReceiverDependencies.from(context)
        val pending = goAsync()
        deps.appScope().launch {
            try {
                deps.intakeRepository().recordDose(
                    medicationId = dose.medicationId,
                    scheduleId = dose.scheduleId,
                    scheduledAt = Instant.ofEpochMilli(dose.scheduledAtMillis),
                    status = status,
                    takenAt = if (status == IntakeStatus.TAKEN) Instant.now() else null
                )
                deps.doseNotifier().cancel(dose)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_TAKEN = "com.medialarma.app.action.DOSE_TAKEN"
        const val ACTION_SKIP = "com.medialarma.app.action.DOSE_SKIP"
    }
}
