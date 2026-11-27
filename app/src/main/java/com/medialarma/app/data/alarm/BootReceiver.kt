package com.medialarma.app.data.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.launch

/**
 * Vuelve a programar las alarmas cuando Android las borra o cuando cambia la hora: al reiniciar el teléfono,
 * al actualizar la app, al cambiar la hora o la zona horaria, y al conceder o quitar el permiso de alarmas
 * exactas. Todas son acciones protegidas: solo el sistema puede enviarlas.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return
        val deps = ReceiverDependencies.from(context)
        if (deps.tokenStore().refreshToken() == null) return
        val pending = goAsync()
        deps.appScope().launch {
            try {
                deps.alarmScheduler().rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
    }
}
