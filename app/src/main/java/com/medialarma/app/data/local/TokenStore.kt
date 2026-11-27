package com.medialarma.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.medialarma.app.domain.model.Role
import com.medialarma.app.domain.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** Almacenamiento de la sesión: tokens y rol del usuario. */
interface TokenStore {
    val isLoggedIn: StateFlow<Boolean>

    /** Rol de la sesión actual; null sin sesión. */
    val role: StateFlow<Role?>

    fun accessToken(): String?
    fun refreshToken(): String?

    /** Al iniciar sesión. */
    fun save(accessToken: String, refreshToken: String, role: Role)

    /** Al renovar los tokens (el rol no cambia). */
    fun updateTokens(accessToken: String, refreshToken: String)

    fun clear()
}

val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

class DataStoreTokenStore(private val dataStore: DataStore<Preferences>) : TokenStore, SessionRepository {
    private val accessKey = stringPreferencesKey("access_token")
    private val refreshKey = stringPreferencesKey("refresh_token")
    private val roleKey = stringPreferencesKey("role")

    @Volatile private var access: String? = null
    @Volatile private var refresh: String? = null
    private val _isLoggedIn = MutableStateFlow(false)
    private val _role = MutableStateFlow<Role?>(null)
    override val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()
    override val role: StateFlow<Role?> = _role.asStateFlow()

    init {
        // Lectura única al arrancar, para saber si la sesión persiste al reabrir la app
        val prefs = runBlocking { dataStore.data.first() }
        val storedRole = Role.fromText(prefs[roleKey])
        if (prefs[refreshKey] != null && storedRole == null) {
            // Sesión de una versión anterior sin rol: se pide iniciar sesión otra vez.
            runBlocking { dataStore.edit { it.clear() } }
        } else {
            access = prefs[accessKey]
            refresh = prefs[refreshKey]
            _role.value = storedRole.takeIf { refresh != null }
            _isLoggedIn.value = refresh != null
        }
    }

    override fun accessToken(): String? = access
    override fun refreshToken(): String? = refresh

    override fun save(accessToken: String, refreshToken: String, role: Role) {
        access = accessToken
        refresh = refreshToken
        runBlocking {
            dataStore.edit {
                it[accessKey] = accessToken
                it[refreshKey] = refreshToken
                it[roleKey] = role.name
            }
        }
        _role.value = role
        _isLoggedIn.value = true
    }

    override fun updateTokens(accessToken: String, refreshToken: String) {
        access = accessToken
        refresh = refreshToken
        runBlocking {
            dataStore.edit {
                it[accessKey] = accessToken
                it[refreshKey] = refreshToken
            }
        }
    }

    override fun clear() {
        access = null
        refresh = null
        runBlocking { dataStore.edit { it.clear() } }
        _role.value = null
        _isLoggedIn.value = false
    }
}
