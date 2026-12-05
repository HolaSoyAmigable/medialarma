package com.medialarma.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class LinkCodeDto(val code: String, val expiresAt: String)

@Serializable
data class LinkPatientRequestDto(val code: String)

@Serializable
data class LinkedUserDto(
    val id: String,
    val displayName: String,
    val email: String,
    val linkedAt: String,
    val phone: String? = null
)

@Serializable
data class PatientIntakeDto(
    val id: String,
    val medicationId: String,
    val medicationName: String,
    val scheduledAt: String,
    val status: String,
    val takenAt: String? = null
)

@Serializable
data class ContactRequestDto(val name: String, val email: String, val message: String)

@Serializable
data class ContactResponseDto(val id: String, val receivedAt: String)

@Serializable
data class DeviceRequestDto(val token: String, val platform: String = "android")
