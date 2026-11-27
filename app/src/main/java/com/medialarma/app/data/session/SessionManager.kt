package com.medialarma.app.data.session

import com.medialarma.app.data.alarm.AlarmScheduler
import com.medialarma.app.data.alarm.DoseNotifier
import com.medialarma.app.data.local.TokenStore
import com.medialarma.app.data.local.db.AppDatabase
import com.medialarma.app.data.local.db.MetaEntity
import com.medialarma.app.data.photo.PhotoFiles
import com.medialarma.app.data.sync.SyncScheduler
import com.medialarma.app.domain.model.Role
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lo que pasa al entrar y al salir de una cuenta, en un solo lugar.
 *
 * Al entrar: si los datos locales son de otra cuenta, se borran (nunca se mezclan datos de dos usuarios);
 * si son de la misma, se conservan, incluidos los cambios hechos sin conexión. Luego se sincroniza (solo
 * pacientes: el cuidador no tiene medicamentos propios).
 * Al salir: se cancelan la sincronización, las alarmas y las notificaciones, y se borran tokens, datos y fotos.
 * Los cambios sin sincronizar se pierden al cerrar sesión.
 */
class SessionManager(
    private val database: AppDatabase,
    private val tokenStore: TokenStore,
    private val alarmScheduler: AlarmScheduler,
    private val syncScheduler: SyncScheduler,
    private val notifier: DoseNotifier,
    private val photos: PhotoFiles
) {
    /**
     * Primero se preparan los datos locales y después se guardan los tokens: guardarlos lleva a la pantalla
     * principal, y para entonces ya no deben verse datos de otra cuenta. La sincronización se pide al final,
     * cuando ya hay tokens (sin ellos se saltaría).
     */
    suspend fun onLoggedIn(userId: String, role: Role, accessToken: String, refreshToken: String) {
        withContext(Dispatchers.IO) {
            val meta = database.metaDao()
            if (meta.get(OWNER_KEY) != userId) {
                database.clearLocalData()
                photos.clear()
                meta.set(MetaEntity(OWNER_KEY, userId))
            }
            tokenStore.save(accessToken, refreshToken, role)
        }
        if (role == Role.PATIENT) {
            syncScheduler.requestSync()
            syncScheduler.schedulePeriodic()
            alarmScheduler.rescheduleAll()
        }
    }

    /** Se puede llamar más de una vez (por ejemplo, tras un 401 y luego al pulsar "Cerrar sesión"). */
    suspend fun endSession() {
        syncScheduler.cancelAll()
        alarmScheduler.cancelAll()
        notifier.cancelAll()
        withContext(Dispatchers.IO) {
            tokenStore.clear()
            database.clearLocalData()
            photos.clear()
        }
    }

    private companion object {
        const val OWNER_KEY = "owner.userId"
    }
}
