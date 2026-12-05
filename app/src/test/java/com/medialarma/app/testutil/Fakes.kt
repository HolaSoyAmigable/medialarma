package com.medialarma.app.testutil

import com.medialarma.app.domain.hardware.MotionRepository
import com.medialarma.app.domain.model.Adherence
import com.medialarma.app.domain.model.AppException
import com.medialarma.app.domain.model.Intake
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.LinkCode
import com.medialarma.app.domain.model.LinkedUser
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.model.PatientIntake
import com.medialarma.app.domain.model.Role
import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.model.TesterAccount
import com.medialarma.app.domain.model.TesterAccountSource
import com.medialarma.app.domain.model.User
import com.medialarma.app.domain.repository.AuthRepository
import com.medialarma.app.domain.repository.CareRepository
import com.medialarma.app.domain.repository.ContactRepository
import com.medialarma.app.domain.repository.IntakeRepository
import com.medialarma.app.domain.repository.MedicationRepository
import com.medialarma.app.domain.repository.ProfileRepository
import com.medialarma.app.domain.repository.ReminderRepository
import com.medialarma.app.domain.repository.ScheduleRepository
import com.medialarma.app.domain.repository.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

// Implementaciones en memoria de las interfaces del dominio, para probar casos de uso y ViewModels sin Android.

class FakeAuthRepository(
    var loginResult: Result<User> = Result.success(TEST_USER),
    var registerResult: Result<User> = Result.success(TEST_USER)
) : AuthRepository {
    val loginCalls = mutableListOf<Pair<String, String>>()
    val registerCalls = mutableListOf<RegisterCall>()
    var logoutCalls = 0

    data class RegisterCall(val email: String, val password: String, val displayName: String, val role: Role)

    override suspend fun register(email: String, password: String, displayName: String, role: Role): Result<User> {
        registerCalls += RegisterCall(email, password, displayName, role)
        return registerResult
    }

    override suspend fun login(email: String, password: String): Result<User> {
        loginCalls += email to password
        return loginResult
    }

    override suspend fun logout() {
        logoutCalls++
    }

    companion object {
        val TEST_USER = User("u1", "tester@medialarma.test", "Tester", "America/Mexico_City")
        fun failure(code: String) = Result.failure<User>(AppException(code, "Error $code"))
    }
}

class FakeTesterAccountSource(override val account: TesterAccount?) : TesterAccountSource

class FakeTimeProvider(var now: Instant, val zoneId: ZoneId = ZoneId.of("America/Mexico_City")) : TimeProvider {
    override fun now(): Instant = now
    override fun zone(): ZoneId = zoneId
}

class FakeMedicationRepository(initial: List<Medication> = emptyList()) : MedicationRepository {
    private val data = MutableStateFlow(initial.associateBy { it.id })
    val saved get() = data.value

    override fun observeMedications(): Flow<List<Medication>> = data.map { it.values.sortedBy { m -> m.name } }
    override fun observeMedication(id: String): Flow<Medication?> = data.map { it[id] }
    override suspend fun getMedication(id: String): Medication? = data.value[id]
    override suspend fun saveMedication(medication: Medication) {
        data.value = data.value + (medication.id to medication)
    }
    override suspend fun deleteMedication(id: String) {
        data.value = data.value - id
    }
}

class FakeScheduleRepository(initial: List<Schedule> = emptyList()) : ScheduleRepository {
    private val data = MutableStateFlow(initial.associateBy { it.id })
    val saved get() = data.value

    override fun observeAllSchedules(): Flow<List<Schedule>> = data.map { it.values.toList() }
    override fun observeSchedules(medicationId: String): Flow<List<Schedule>> =
        data.map { all -> all.values.filter { it.medicationId == medicationId } }
    override suspend fun getSchedule(id: String): Schedule? = data.value[id]
    override suspend fun countSchedules(medicationId: String): Int = data.value.values.count { it.medicationId == medicationId }
    override suspend fun saveSchedule(schedule: Schedule) {
        data.value = data.value + (schedule.id to schedule)
    }
    override suspend fun deleteSchedule(id: String) {
        data.value = data.value - id
    }
}

class FakeIntakeRepository(initial: List<Intake> = emptyList()) : IntakeRepository {
    private val data = MutableStateFlow(initial.associateBy { it.id })
    val saved get() = data.value.values.toList()

    private fun between(from: Instant, to: Instant) =
        data.value.values.filter { !it.scheduledAt.isBefore(from) && it.scheduledAt.isBefore(to) }

    override fun observeIntakes(from: Instant, to: Instant): Flow<List<Intake>> =
        data.map { all -> all.values.filter { !it.scheduledAt.isBefore(from) && it.scheduledAt.isBefore(to) } }
    override suspend fun getIntakes(from: Instant, to: Instant): List<Intake> = between(from, to)
    override suspend fun findBySlot(medicationId: String, scheduledAt: Instant): Intake? =
        data.value.values.firstOrNull { it.medicationId == medicationId && it.scheduledAt == scheduledAt }

    override suspend fun recordDose(
        medicationId: String,
        scheduleId: String?,
        scheduledAt: Instant,
        status: IntakeStatus,
        takenAt: Instant?
    ) {
        val id = findBySlot(medicationId, scheduledAt)?.id ?: UUID.randomUUID().toString()
        data.value = data.value + (id to Intake(id, medicationId, scheduleId, scheduledAt, status, takenAt))
    }

    override suspend fun deleteIntake(id: String) {
        data.value = data.value - id
    }

    override suspend fun hasPendingChanges(): Boolean = false
}

class FakeReminderRepository : ReminderRepository {
    val dismissed = mutableListOf<Pair<String, Instant>>()
    override fun dismissDose(medicationId: String, scheduleId: String?, scheduledAt: Instant) {
        dismissed += medicationId to scheduledAt
    }
}

/** Acelerómetro de mentira: la prueba emite sacudidas con [shake]. */
class FakeMotionRepository(private val available: Boolean = true) : MotionRepository {
    private val events = MutableSharedFlow<Unit>(extraBufferCapacity = 8)

    suspend fun shake() = events.emit(Unit)

    override fun isShakeAvailable(): Boolean = available
    override fun shakes(): Flow<Unit> = events
}

class FakeCareRepository : CareRepository {
    val linkedCodes = mutableListOf<String>()
    var linkResult: Result<LinkedUser> = Result.success(PATIENT)
    var patients: List<LinkedUser> = emptyList()

    override suspend fun generateCode() = Result.success(LinkCode("ABC234", Instant.parse("2026-11-27T00:00:00Z")))
    override suspend fun getCaregivers() = Result.success(emptyList<LinkedUser>())
    override suspend fun removeCaregiver(caregiverId: String) = Result.success(Unit)
    override suspend fun linkPatient(code: String): Result<LinkedUser> {
        linkedCodes += code
        return linkResult
    }
    override suspend fun getPatients() = Result.success(patients)
    override suspend fun removePatient(patientId: String) = Result.success(Unit)
    override suspend fun getPatientAdherence(patientId: String, from: Instant, to: Instant) =
        Result.success(Adherence(0, 0, 0, 0, null, emptyList()))
    override suspend fun getPatientIntakes(patientId: String, from: Instant, to: Instant) =
        Result.success(emptyList<PatientIntake>())

    companion object {
        val PATIENT = LinkedUser("p1", "Ana", "ana@correo.mx", Instant.parse("2026-11-26T00:00:00Z"))
    }
}

class FakeContactRepository(var result: Result<Unit> = Result.success(Unit)) : ContactRepository {
    val sent = mutableListOf<Triple<String, String, String>>()
    override suspend fun send(name: String, email: String, message: String): Result<Unit> {
        sent += Triple(name, email, message)
        return result
    }
}

class FakeProfileRepository(var user: User? = null) : ProfileRepository {
    override suspend fun getProfile(): Result<User> =
        user?.let { Result.success(it) } ?: Result.failure(AppException(AppException.NETWORK, "Sin conexión"))
    override suspend fun updateProfile(displayName: String, timezone: String, phone: String?): Result<User> {
        val updated = (user ?: return Result.failure(AppException(AppException.NETWORK, "Sin conexión")))
            .copy(displayName = displayName, timezone = timezone, phone = phone?.takeIf { it.isNotBlank() })
        user = updated
        return Result.success(updated)
    }
    override suspend fun deleteAccount(): Result<Unit> = Result.success(Unit)
}
