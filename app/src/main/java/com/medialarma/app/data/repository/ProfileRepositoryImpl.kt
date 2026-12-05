package com.medialarma.app.data.repository

import com.medialarma.app.data.mapper.toDomain
import com.medialarma.app.data.remote.ApiErrorParser
import com.medialarma.app.data.remote.MediAlarmaApi
import com.medialarma.app.data.remote.dto.UpdateProfileRequestDto
import com.medialarma.app.data.session.SessionManager
import com.medialarma.app.domain.model.User
import com.medialarma.app.domain.repository.ProfileRepository

class ProfileRepositoryImpl(
    private val api: MediAlarmaApi,
    private val errors: ApiErrorParser,
    private val sessionManager: SessionManager
) : ProfileRepository {

    override suspend fun getProfile(): Result<User> = errors.call { api.getProfile().toDomain() }

    override suspend fun updateProfile(displayName: String, timezone: String, phone: String?): Result<User> =
        errors.call {
            val cleanPhone = phone?.trim()?.takeIf { it.isNotEmpty() }
            api.updateProfile(UpdateProfileRequestDto(displayName.trim(), timezone.trim(), cleanPhone)).toDomain()
        }

    override suspend fun deleteAccount(): Result<Unit> {
        val result = errors.call { api.deleteAccount() }
        // La cuenta ya no existe: se limpia todo lo local y se vuelve al inicio de sesión.
        if (result.isSuccess) sessionManager.endSession()
        return result
    }
}
