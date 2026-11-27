package com.medialarma.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Preferencias del teléfono que no dependen de la cuenta. No se borran al cerrar sesión. */
class SettingsStore(private val dataStore: DataStore<Preferences>) {
    private val biometricLockKey = booleanPreferencesKey("biometric_lock")

    val biometricLock: Flow<Boolean> = dataStore.data.map { it[biometricLockKey] ?: false }

    suspend fun setBiometricLock(enabled: Boolean) {
        dataStore.edit { it[biometricLockKey] = enabled }
    }
}
