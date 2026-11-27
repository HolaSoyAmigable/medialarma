package com.medialarma.app.domain.usecase

import com.medialarma.app.domain.model.Adherence
import com.medialarma.app.domain.model.LinkCode
import com.medialarma.app.domain.model.LinkedUser
import com.medialarma.app.domain.model.PatientIntake
import com.medialarma.app.domain.repository.CareRepository
import java.time.Instant
import javax.inject.Inject

// ---- Paciente ----

class GenerateLinkCodeUseCase @Inject constructor(private val care: CareRepository) {
    suspend operator fun invoke(): Result<LinkCode> = care.generateCode()
}

class GetCaregiversUseCase @Inject constructor(private val care: CareRepository) {
    suspend operator fun invoke(): Result<List<LinkedUser>> = care.getCaregivers()
}

class RemoveCaregiverUseCase @Inject constructor(private val care: CareRepository) {
    suspend operator fun invoke(caregiverId: String): Result<Unit> = care.removeCaregiver(caregiverId)
}

// ---- Cuidador ----

/** El código se normaliza (sin espacios, en mayúsculas) antes de enviarlo. */
class LinkPatientUseCase @Inject constructor(private val care: CareRepository) {
    suspend operator fun invoke(code: String): Result<LinkedUser> =
        care.linkPatient(code.filterNot { it.isWhitespace() }.uppercase())
}

class GetPatientsUseCase @Inject constructor(private val care: CareRepository) {
    suspend operator fun invoke(): Result<List<LinkedUser>> = care.getPatients()
}

class RemovePatientUseCase @Inject constructor(private val care: CareRepository) {
    suspend operator fun invoke(patientId: String): Result<Unit> = care.removePatient(patientId)
}

class GetPatientAdherenceUseCase @Inject constructor(private val care: CareRepository) {
    suspend operator fun invoke(patientId: String, from: Instant, to: Instant): Result<Adherence> =
        care.getPatientAdherence(patientId, from, to)
}

class GetPatientIntakesUseCase @Inject constructor(private val care: CareRepository) {
    suspend operator fun invoke(patientId: String, from: Instant, to: Instant): Result<List<PatientIntake>> =
        care.getPatientIntakes(patientId, from, to)
}
