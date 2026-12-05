package com.medialarma.app.data.push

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

/**
 * Avisos al cuidador cuando su paciente omite u olvida una toma. Tienen su propio canal ("Avisos de pacientes"),
 * separado del de las tomas, para que el usuario pueda configurarlos aparte.
 *
 * Con la app en segundo plano, Android muestra la notificación que manda la API en este mismo canal y, al
 * tocarla, abre MainActivity con los datos (patientId) como extras. Con la app abierta, la muestra esta clase.
 */
class CaregiverAlertNotifier(private val context: Context) {

    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.push_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = context.getString(R.string.push_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission") // se comprueba abajo
    fun show(title: String, body: String, patientId: String?, intakeId: String?, patientPhone: String? = null) {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!allowed) return

        val open = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_TYPE, TYPE_DOSE_NOT_TAKEN)
            patientId?.let { putExtra(EXTRA_PATIENT_ID, it) }
        }
        val notificationId = (intakeId ?: "$patientId$title").hashCode()
        val pending = PendingIntent.getActivity(
            context, notificationId, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.ma_primary)) // verde azulado de Figma
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
        // "Llamar" abre el marcador con el número del paciente (no llama solo ni necesita permisos).
        patientPhone?.takeIf { it.isNotBlank() }?.let { phone ->
            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val call = PendingIntent.getActivity(
                context, notificationId + 1, dial, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, context.getString(R.string.action_call), call)
        }
        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }

    companion object {
        /** El mismo que usa la API (FirebasePushService) y el manifiesto (canal por defecto de FCM). */
        const val CHANNEL_ID = "caregiver_alerts"

        /** Claves de "data" que manda la API; también llegan como extras al tocar la notificación. */
        const val EXTRA_TYPE = "type"
        const val EXTRA_PATIENT_ID = "patientId"
        const val EXTRA_INTAKE_ID = "intakeId"
        /** Teléfono del paciente que manda la API (solo si lo capturó en su perfil). */
        const val EXTRA_PATIENT_PHONE = "patientPhone"
        const val TYPE_DOSE_NOT_TAKEN = "dose_not_taken"
    }
}
