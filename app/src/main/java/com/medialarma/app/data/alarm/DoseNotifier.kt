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
import com.medialarma.app.common.toLabel
import com.medialarma.app.domain.model.Instruction
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Datos de una toma que viajan en los Intent de la alarma y de los botones de la notificación.
 * [step]: 0 = a la hora; 1 y 2 = re-avisos (a los 15 y 30 min); 3 = marcarla como olvidada (a los 45 min).
 */
data class DoseRef(
    val medicationId: String,
    val scheduleId: String?,
    val scheduledAtMillis: Long,
    val step: Int = STEP_ON_TIME
) {
    /** Mismo id para la misma toma: así la notificación se puede quitar desde la pantalla Hoy. */
    val notificationId: Int get() = "$medicationId|$scheduledAtMillis".hashCode()

    fun putInto(intent: Intent): Intent = intent
        .putExtra(EXTRA_MEDICATION_ID, medicationId)
        .putExtra(EXTRA_SCHEDULE_ID, scheduleId)
        .putExtra(EXTRA_SCHEDULED_AT, scheduledAtMillis)
        .putExtra(EXTRA_STEP, step)

    companion object {
        const val STEP_ON_TIME = 0
        private const val EXTRA_STEP = "com.medialarma.app.extra.STEP"
        private const val EXTRA_MEDICATION_ID = "com.medialarma.app.extra.MEDICATION_ID"
        private const val EXTRA_SCHEDULE_ID = "com.medialarma.app.extra.SCHEDULE_ID"
        private const val EXTRA_SCHEDULED_AT = "com.medialarma.app.extra.SCHEDULED_AT"

        fun from(intent: Intent): DoseRef? {
            val medicationId = intent.getStringExtra(EXTRA_MEDICATION_ID) ?: return null
            val at = intent.getLongExtra(EXTRA_SCHEDULED_AT, -1L).takeIf { it > 0 } ?: return null
            return DoseRef(medicationId, intent.getStringExtra(EXTRA_SCHEDULE_ID), at, intent.getIntExtra(EXTRA_STEP, STEP_ON_TIME))
        }
    }
}

/** Aviso de que a un medicamento le quedan pocas pastillas. Lo usa IntakeRepositoryImpl al descontar. */
fun interface LowStockNotifier {
    fun onLowStock(medicationId: String, medicationName: String, remaining: Int)
}

/** Muestra y quita las notificaciones de las tomas y el aviso de resurtir. */
class DoseNotifier(private val context: Context) : LowStockNotifier {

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
        val stock = NotificationChannel(
            STOCK_CHANNEL_ID,
            context.getString(R.string.notif_stock_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = context.getString(R.string.notif_stock_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(channel, stock))
    }

    /** En Android 13+ hace falta el permiso POST_NOTIFICATIONS; además el usuario puede apagarlas. */
    fun canNotify(): Boolean {
        val permissionOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permissionOk && manager.areNotificationsEnabled()
    }

    @SuppressLint("MissingPermission") // canNotify() comprueba el permiso
    fun showDose(
        dose: DoseRef,
        medicationName: String,
        dosage: String,
        instructions: Set<Instruction> = emptySet()
    ) {
        if (!canNotify()) return
        val time = TIME_FORMAT.format(Instant.ofEpochMilli(dose.scheduledAtMillis).atZone(ZoneId.systemDefault()))
        val title = if (dose.step == DoseRef.STEP_ON_TIME) {
            context.getString(R.string.notif_title, medicationName)
        } else {
            context.getString(R.string.notif_title_reminder, medicationName)
        }
        // "50 mg a las 08:00" y, si tiene, las instrucciones en otra línea ("Con alimentos · Antes de dormir").
        val text = context.getString(R.string.notif_text, dosage, time)
        val instructionsText = instructions.toLabel(context)
        val fullText = if (instructionsText.isEmpty()) text else "$text\n$instructionsText"

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.ma_primary)) // verde azulado de Figma
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullText))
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

    /** "Quedan 4 de Losartán. Compra más pronto." Se repite en cada toma mientras siga bajo el umbral. */
    @SuppressLint("MissingPermission") // canNotify() comprueba el permiso
    override fun onLowStock(medicationId: String, medicationName: String, remaining: Int) {
        if (!canNotify()) return
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = if (remaining == 0) {
            context.getString(R.string.notif_stock_empty, medicationName)
        } else {
            context.resources.getQuantityString(R.plurals.notif_stock_low, remaining, remaining, medicationName)
        }
        val notification = NotificationCompat.Builder(context, STOCK_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.ma_primary))
            .setContentTitle(context.getString(R.string.notif_stock_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        manager.notify("stock|$medicationId".hashCode(), notification)
    }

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
        const val STOCK_CHANNEL_ID = "stock"
        private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
