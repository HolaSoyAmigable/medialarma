package com.medialarma.app

import android.app.Application
import com.medialarma.app.data.alarm.AlarmScheduler
import com.medialarma.app.data.alarm.DoseNotifier
import com.medialarma.app.data.local.TokenStore
import com.medialarma.app.data.push.CaregiverAlertNotifier
import com.medialarma.app.data.session.SessionManager
import com.medialarma.app.data.sync.SyncScheduler
import com.medialarma.app.domain.model.Role
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Named

@HiltAndroidApp
class MediAlarmaApp : Application() {

    @Inject lateinit var tokenStore: TokenStore
    @Inject lateinit var doseNotifier: DoseNotifier
    @Inject lateinit var caregiverNotifier: CaregiverAlertNotifier
    @Inject lateinit var syncScheduler: SyncScheduler
    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var sessionManager: SessionManager
    @Inject @Named("app") lateinit var appScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        doseNotifier.createChannel()
        caregiverNotifier.createChannel()

        // Si la sesión se pierde sin pasar por "Cerrar sesión" (por ejemplo, la API respondió 401 al renovar),
        // se limpia todo igual: alarmas, sincronización y datos locales.
        appScope.launch {
            tokenStore.isLoggedIn.drop(1).filter { !it }.collect { sessionManager.endSession() }
        }

        // Al abrir la app con sesión de paciente: sincroniza y reprograma las alarmas.
        if (tokenStore.refreshToken() != null && tokenStore.role.value == Role.PATIENT) {
            syncScheduler.requestSync()
            syncScheduler.schedulePeriodic()
            appScope.launch { alarmScheduler.rescheduleAll() }
        }
    }
}
