package com.medialarma.app.domain.usecase

import com.medialarma.app.domain.model.Role
import com.medialarma.app.domain.model.TesterAccount
import com.medialarma.app.domain.model.TesterAccountSource
import com.medialarma.app.domain.model.User
import com.medialarma.app.domain.repository.AuthRepository
import com.medialarma.app.domain.repository.SessionRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class LoginUseCase @Inject constructor(private val auth: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): Result<User> = auth.login(email, password)
}

class RegisterUseCase @Inject constructor(private val auth: AuthRepository) {
    suspend operator fun invoke(email: String, password: String, displayName: String, role: Role): Result<User> =
        auth.register(email, password, displayName, role)
}

/** Cierra la sesión en la API (y desasocia el dispositivo de los push) y limpia los datos locales. */
class LogoutUseCase @Inject constructor(private val auth: AuthRepository) {
    suspend operator fun invoke() = auth.logout()
}

/** Rol del usuario con sesión, o null si no hay sesión. La navegación depende de él. */
class ObserveRoleUseCase @Inject constructor(private val session: SessionRepository) {
    operator fun invoke(): StateFlow<Role?> = session.role
}

class GetTesterAccountUseCase @Inject constructor(private val source: TesterAccountSource) {
    operator fun invoke(): TesterAccount? = source.account
}

/**
 * Entra con la cuenta de tester; si todavía no existe en la API (por ejemplo, con una base nueva), la registra
 * como paciente y entra.
 */
class LoginAsTesterUseCase @Inject constructor(private val auth: AuthRepository) {
    suspend operator fun invoke(account: TesterAccount): Result<User> {
        val login = auth.login(account.email, account.password)
        val code = (login.exceptionOrNull() as? com.medialarma.app.domain.model.AppException)?.code
        return if (code == "INVALID_CREDENTIALS") {
            auth.register(account.email, account.password, account.displayName, Role.PATIENT)
        } else {
            login
        }
    }
}
