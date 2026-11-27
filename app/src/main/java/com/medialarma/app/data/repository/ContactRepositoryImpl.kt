package com.medialarma.app.data.repository

import com.medialarma.app.data.remote.ApiErrorParser
import com.medialarma.app.data.remote.MediAlarmaApi
import com.medialarma.app.data.remote.dto.ContactRequestDto
import com.medialarma.app.domain.repository.ContactRepository
import javax.inject.Inject

class ContactRepositoryImpl @Inject constructor(
    private val api: MediAlarmaApi,
    private val errors: ApiErrorParser
) : ContactRepository {
    override suspend fun send(name: String, email: String, message: String): Result<Unit> =
        errors.call { api.sendContact(ContactRequestDto(name, email, message)); Unit }
}
