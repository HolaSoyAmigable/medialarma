package com.medialarma.app.data.alarm

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.medialarma.app.MainActivity
import com.medialarma.app.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Datos de una toma que viajan en los Intent de la alarma y de los botones de la notificación. */
data class DoseRef(val medicationId: String, val scheduleId: String?, val scheduledAtMillis: Long) {
    /** Mismo id para la misma toma: así la notificación se puede quitar desde la pantalla Hoy. */
    val notificationId: Int get() = "$medicationId|$scheduledAtMillis".hashCode()

    fun putInto(intent: Intent): Intent = intent
        .putExtra(EXTRA_MEDICATION_ID, medicationId)
        .putExtra(EXTRA_SCHEDULE_ID, scheduleId)
        .putExtra(EXTRA_SCHEDULED_AT, scheduledAtMillis)

    companion object {
        private const val EXTRA_MEDICATION_ID = "com.medialarma.app.extra.MEDICATION_ID"
        private const val EXTRA_SCHEDULE_ID = "com.medialarma.app.extra.SCHEDULE_ID"
        private const val EXTRA_SCHEDULED_AT = "com.medialarma.app.extra.SCHEDULED_AT"

        fun from(intent: Intent): DoseRef? {
            val medicationId = intent.getStringExtra(EXTRA_MEDICATION_ID) ?: return null
            val at = intent.getLongExtra(EXTRA_SCHEDULED_AT, -1L).takeIf { it > 0 } ?: return null
            return DoseRef(medicationId, intent.getStringExtra(EXTRA_SCHEDULE_ID), at)
        }
    }
}

/** Muestra y quita las notificaciones de las tomas. */
class DoseNotifier(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)

    /** Se llama al arrancar la app. Crear un canal que ya existe no hace nada. */
    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_description)
            enableVibration(true)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** En Android 13+ hace falta el permiso POST_NOTIFICATIONS; además el usuario puede apagarlas. */
    fun canNotify(): Boolean {
        val permissionOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permissionOk && manager.areNotificationsEnabled()
    }

    @SuppressLint("MissingPermission") // canNotify() comprueba el permiso
    fun showDose(dose: DoseRef, medicationName: String, dosage: String) {
        if (!canNotify()) return
        val time = TIME_FORMAT.format(Instant.ofEpochMilli(dose.scheduledAtMillis).atZone(ZoneId.systemDefault()))

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.ma_primary)) // verde azulado de Figma
            .setContentTitle(context.getString(R.string.notif_title, medicationName))
            .setContentText(context.getString(R.string.notif_text, dosage, time))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .addAction(0, context.getString(R.string.action_taken), actionIntent(dose, DoseActionReceiver.ACTION_TAKEN))
            .addAction(0, context.getString(R.string.action_skip), actionIntent(dose, DoseActionReceiver.ACTION_SKIP))
            .build()

        manager.notify(dose.notificationId, notification)
    }

    fun cancel(dose: DoseRef) = manager.cancel(dose.notificationId)

    fun cancelAll() = manager.cancelAll()

    private fun actionIntent(dose: DoseRef, action: String): PendingIntent {
        // La data hace único cada Intent (por toma y por botón), así un PendingIntent no pisa al de otra toma.
        val intent = Intent(context, DoseActionReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("medialarma://dose/${dose.medicationId}/${dose.scheduledAtMillis}"))
        return PendingIntent.getBroadcast(
            context,
            0,
            dose.putInto(intent),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_ID = "doses"
        private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
