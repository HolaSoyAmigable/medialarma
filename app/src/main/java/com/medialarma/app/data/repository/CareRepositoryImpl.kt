package com.medialarma.app.data.repository

import com.medialarma.app.data.mapper.toDomain
import com.medialarma.app.data.mapper.toDomainOrNull
import com.medialarma.app.data.remote.ApiErrorParser
import com.medialarma.app.data.remote.MediAlarmaApi
import com.medialarma.app.data.remote.dto.LinkPatientRequestDto
import com.medialarma.app.domain.model.Adherence
import com.medialarma.app.domain.model.LinkCode
import com.medialarma.app.domain.model.LinkedUser
import com.medialarma.app.domain.model.PatientIntake
import com.medialarma.app.domain.repository.CareRepository
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject

class CareRepositoryImpl @Inject constructor(
    private val api: MediAlarmaApi,
    private val errors: ApiErrorParser
) : CareRepository {

    override suspend fun generateCode(): Result<LinkCode> = errors.call { api.createLinkCode().toDomain() }

    override suspend fun getCaregivers(): Result<List<LinkedUser>> =
        errors.call { api.getCaregivers().map { it.toDomain() } }

    override suspend fun removeCaregiver(caregiverId: String): Result<Unit> =
        errors.call { api.removeCaregiver(caregiverId) }

    override suspend fun linkPatient(code: String): Result<LinkedUser> =
        errors.call { api.linkPatient(LinkPatientRequestDto(code)).toDomain() }

    override suspend fun getPatients(): Result<List<LinkedUser>> =
        errors.call { api.getPatients().map { it.toDomain() } }

    override suspend fun removePatient(patientId: String): Result<Unit> =
        errors.call { api.removePatient(patientId) }

    override suspend fun getPatientAdherence(patientId: String, from: Instant, to: Instant): Result<Adherence> =
        errors.call { api.getPatientAdherence(patientId, from.iso(), to.iso()).toDomain() }

    override suspend fun getPatientIntakes(patientId: String, from: Instant, to: Instant): Result<List<PatientIntake>> =
        errors.call { api.getPatientIntakes(patientId, from.iso(), to.iso()).mapNotNull { it.toDomainOrNull() } }

    private fun Instant.iso() = truncatedTo(ChronoUnit.SECONDS).toString()
}
