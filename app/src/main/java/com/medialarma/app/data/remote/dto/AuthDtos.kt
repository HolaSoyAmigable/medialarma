package com.medialarma.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequestDto(
    val email: String,
    val password: String,
    val displayName: String,
    /** null = no se envía y la API usa America/Mexico_City. */
    val timezone: String? = null,
    /** PATIENT o CAREGIVER. */
    val role: String = "PATIENT"
)

@Serializable
data class LoginRequestDto(val email: String, val password: String)

@Serializable
data class RefreshRequestDto(val refreshToken: String)

@Serializable
data class LogoutRequestDto(val refreshToken: String)

@Serializable
data class UserDto(
    val id: String,
    val email: String,
    val displayName: String,
    val timezone: String,
    val createdAt: String,
    /** Las cuentas creadas antes de los roles no lo traen: son pacientes. */
    val role: String = "PATIENT",
    val phone: String? = null
)

@Serializable
data class TokensDto(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val expiresIn: Int
)

/** Cuerpo de PUT /users/me: los dos campos son obligatorios. */
@Serializable
data class UpdateProfileRequestDto(
    val displayName: String,
    val timezone: String,
    /** null o vacío borra el teléfono. */
    val phone: String? = null
)

@Serializable
data class AuthResponseDto(val user: UserDto, val tokens: TokensDto)

@Serializable
data class ErrorEnvelopeDto(val error: ErrorDto)

@Serializable
data class ErrorDto(
    val code: String,
    val message: String,
    val details: List<ErrorDetailDto>? = null,
    val requestId: String? = null
)

@Serializable
data class ErrorDetailDto(val field: String, val issue: String)
