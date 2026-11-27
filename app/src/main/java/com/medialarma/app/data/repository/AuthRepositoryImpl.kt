package com.medialarma.app.data.repository

import com.medialarma.app.data.local.TokenStore
import com.medialarma.app.data.mapper.toDomain
import com.medialarma.app.data.push.PushDevices
import com.medialarma.app.data.remote.ApiErrorParser
import com.medialarma.app.data.remote.MediAlarmaApi
import com.medialarma.app.data.remote.dto.AuthResponseDto
import com.medialarma.app.data.remote.dto.LoginRequestDto
import com.medialarma.app.data.remote.dto.LogoutRequestDto
import com.medialarma.app.data.remote.dto.RegisterRequestDto
import com.medialarma.app.data.session.SessionManager
import com.medialarma.app.domain.model.Role
import com.medialarma.app.domain.model.User
import com.medialarma.app.domain.repository.AuthRepository
import com.medialarma.app.domain.validation.Validators
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class AuthRepositoryImpl(
    private val api: MediAlarmaApi,
    private val tokenStore: TokenStore,
    private val errors: ApiErrorParser,
    private val sessionManager: SessionManager,
    private val push: PushDevices,
    private val appScope: CoroutineScope
) : AuthRepository {

    override suspend fun register(email: String, password: String, displayName: String, role: Role): Result<User> =
        errors.call {
            val r = api.register(
                RegisterRequestDto(email.trim(), password, displayName.trim(), Validators.deviceTimezone(), role.name)
            )
            startSession(r)
        }

    override suspend fun login(email: String, password: String): Result<User> =
        errors.call { startSession(api.login(LoginRequestDto(email.trim(), password))) }

    override suspend fun logout() {
        val refresh = tokenStore.refreshToken()
        try {
            // Primero se quita el dispositivo (necesita el token de acceso) y después se invalida la sesión.
            push.unregister()
            if (refresh != null) api.logout(LogoutRequestDto(refresh))
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
        } catch (_: HttpException) {
        } finally {
            sessionManager.endSession() // siempre se limpia la sesión local
        }
    }

    private suspend fun startSession(r: AuthResponseDto): User {
        val user = r.user.toDomain()
        sessionManager.onLoggedIn(user.id, user.role, r.tokens.accessToken, r.tokens.refreshToken)
        // El registro para push no debe retrasar la entrada a la app.
        appScope.launch { push.register() }
        return user
    }
}
