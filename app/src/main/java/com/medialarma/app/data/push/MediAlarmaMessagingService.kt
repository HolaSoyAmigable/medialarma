package com.medialarma.app.data.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.medialarma.app.data.local.TokenStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Named

/** Recibe los mensajes de Firebase Cloud Messaging. Solo se usa si la app tiene google-services.json. */
@AndroidEntryPoint
class MediAlarmaMessagingService : FirebaseMessagingService() {

    @Inject lateinit var devices: PushDevices
    @Inject lateinit var notifier: CaregiverAlertNotifier
    @Inject lateinit var tokenStore: TokenStore
    @Inject @Named("app") lateinit var appScope: CoroutineScope

    /** Firebase cambió el token del teléfono: si hay sesión, se avisa a la API. */
    override fun onNewToken(token: String) {
        if (tokenStore.refreshToken() == null) return
        appScope.launch { devices.register(token) }
    }

    /** Con la app abierta, Android no muestra la notificación por sí solo: se muestra aquí. */
    override fun onMessageReceived(message: RemoteMessage) {
        if (tokenStore.refreshToken() == null) return
        val data = message.data
        val title = message.notification?.title ?: data["title"] ?: return
        val body = message.notification?.body ?: data["body"].orEmpty()
        notifier.show(
            title = title,
            body = body,
            patientId = data[CaregiverAlertNotifier.EXTRA_PATIENT_ID],
            intakeId = data[CaregiverAlertNotifier.EXTRA_INTAKE_ID],
            patientPhone = data[CaregiverAlertNotifier.EXTRA_PATIENT_PHONE]
        )
    }
}
