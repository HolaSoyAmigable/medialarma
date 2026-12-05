package com.medialarma.app.domain.repository

import com.medialarma.app.domain.model.User

/** El perfil vive en la API: estas operaciones necesitan conexión. */
interface ProfileRepository {
    suspend fun getProfile(): Result<User>
    /** [phone] vacío o null borra el teléfono. */
    suspend fun updateProfile(displayName: String, timezone: String, phone: String?): Result<User>

    /** Borra la cuenta y todos sus datos; al terminar cierra la sesión. */
    suspend fun deleteAccount(): Result<Unit>
}
