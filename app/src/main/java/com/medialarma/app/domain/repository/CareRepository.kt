package com.medialarma.app.domain.repository

import com.medialarma.app.domain.model.Adherence
import com.medialarma.app.domain.model.LinkCode
import com.medialarma.app.domain.model.LinkedUser
import com.medialarma.app.domain.model.PatientIntake
import java.time.Instant

/** Vínculo paciente-cuidador. Vive en la API: estas operaciones necesitan conexión. */
interface CareRepository {
    // Paciente
    suspend fun generateCode(): Result<LinkCode>
    suspend fun getCaregivers(): Result<List<LinkedUser>>
    suspend fun removeCaregiver(caregiverId: String): Result<Unit>

    // Cuidador
    suspend fun linkPatient(code: String): Result<LinkedUser>
    suspend fun getPatients(): Result<List<LinkedUser>>
    suspend fun removePatient(patientId: String): Result<Unit>
    suspend fun getPatientAdherence(patientId: String, from: Instant, to: Instant): Result<Adherence>
    suspend fun getPatientIntakes(patientId: String, from: Instant, to: Instant): Result<List<PatientIntake>>
}
