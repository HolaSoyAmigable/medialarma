package com.medialarma.app.domain.usecase

import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.model.Role
import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.model.TesterAccount
import com.medialarma.app.domain.repository.ScheduleRepository
import com.medialarma.app.domain.schedule.DaysOfWeekCodec
import com.medialarma.app.testutil.FakeAuthRepository
import com.medialarma.app.testutil.FakeCareRepository
import com.medialarma.app.testutil.FakeContactRepository
import com.medialarma.app.testutil.FakeIntakeRepository
import com.medialarma.app.testutil.FakeMedicationRepository
import com.medialarma.app.testutil.FakeReminderRepository
import com.medialarma.app.testutil.FakeScheduleRepository
import com.medialarma.app.testutil.FakeTimeProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Casos de uso del dominio con repositorios falsos (sin Android, sin red, sin base de datos). */
class UseCasesTest {
    private val zone = ZoneId.of("America/Mexico_City")
    private val date = LocalDate.of(2026, 11, 25)
    private fun at(h: Int, m: Int = 0) = ZonedDateTime.of(date, LocalTime.of(h, m), zone).toInstant()

    private val med = Medication("m1", "Paracetamol", "500 mg", null, "2026-11-01", null, true)
    private val morning = Schedule("s1", "m1", LocalTime.of(8, 0), DaysOfWeekCodec.ALL_DAYS)
    private val night = Schedule("s2", "m1", LocalTime.of(21, 0), DaysOfWeekCodec.ALL_DAYS)

    private fun observeToday(time: FakeTimeProvider, intakes: FakeIntakeRepository = FakeIntakeRepository()) =
        ObserveTodayUseCase(
            FakeMedicationRepository(listOf(med)),
            FakeScheduleRepository(listOf(morning, night)),
            intakes,
            time
        )

    @Test
    fun hoyListaLasTomasDelDiaEnOrden() = runTest {
        val plan = observeToday(FakeTimeProvider(at(9), zone)).invoke().first()

        assertEquals(date, plan.date)
        assertEquals(listOf(LocalTime.of(8, 0), LocalTime.of(21, 0)), plan.items.map { it.dose.time })
        assertTrue(plan.items[0].isOverdue)
    }

    @Test
    fun registrarTomaGuardaLaHoraYQuitaLaNotificacion() = runTest {
        val time = FakeTimeProvider(at(8, 5), zone)
        val intakes = FakeIntakeRepository()
        val reminders = FakeReminderRepository()
        val item = observeToday(time, intakes).invoke().first().items.first()

        RecordDoseUseCase(intakes, reminders, time).invoke(item, IntakeStatus.TAKEN)

        val saved = intakes.saved.single()
        assertEquals(IntakeStatus.TAKEN, saved.status)
        assertEquals(at(8, 5), saved.takenAt)
        assertEquals(listOf("m1" to at(8)), reminders.dismissed)
    }

    @Test
    fun omitirNoGuardaHoraDeToma() = runTest {
        val time = FakeTimeProvider(at(8, 5), zone)
        val intakes = FakeIntakeRepository()
        val item = observeToday(time, intakes).invoke().first().items.first()

        RecordDoseUseCase(intakes, FakeReminderRepository(), time).invoke(item, IntakeStatus.SKIPPED)

        assertNull(intakes.saved.single().takenAt)
    }

    @Test
    fun agitarConfirmaLaTomaPendienteMasCercanaDentroDeUnaHora() = runTest {
        val time = FakeTimeProvider(at(8, 40), zone)
        val items = observeToday(time).invoke().first().items
        assertEquals("s1", FindDoseToConfirmUseCase(time).invoke(items)?.dose?.scheduleId)

        time.now = at(12) // a 4 h de las 8:00 y a 9 h de las 21:00: nada que confirmar
        assertNull(FindDoseToConfirmUseCase(time).invoke(items))
    }

    @Test
    fun horarioNuevoRespetaElMaximoPorMedicamento() = runTest {
        val existing = (1..ScheduleRepository.MAX_PER_MEDICATION).map {
            Schedule("s$it", "m1", LocalTime.of(it % 24, 0), DaysOfWeekCodec.ALL_DAYS)
        }
        val repo = FakeScheduleRepository(existing)
        val result = SaveScheduleUseCase(repo).invoke(Schedule("nuevo", "m1", LocalTime.NOON, DaysOfWeekCodec.ALL_DAYS), isNew = true)

        assertEquals(SaveScheduleResult.QuotaExceeded(ScheduleRepository.MAX_PER_MEDICATION), result)
        assertEquals(ScheduleRepository.MAX_PER_MEDICATION, repo.saved.size)
    }

    @Test
    fun editarUnHorarioNoCuentaContraElMaximo() = runTest {
        val existing = (1..ScheduleRepository.MAX_PER_MEDICATION).map {
            Schedule("s$it", "m1", LocalTime.of(it % 24, 0), DaysOfWeekCodec.ALL_DAYS)
        }
        val repo = FakeScheduleRepository(existing)
        val edited = existing.first().copy(time = LocalTime.of(23, 30))

        assertEquals(SaveScheduleResult.Saved, SaveScheduleUseCase(repo).invoke(edited, isNew = false))
        assertEquals(LocalTime.of(23, 30), repo.saved.getValue("s1").time)
    }

    @Test
    fun testerSeRegistraComoPacienteSiNoExiste() = runTest {
        val repo = FakeAuthRepository(loginResult = FakeAuthRepository.failure("INVALID_CREDENTIALS"))
        LoginAsTesterUseCase(repo).invoke(TesterAccount("t@medialarma.test", "Clave12345"))

        assertEquals(Role.PATIENT, repo.registerCalls.single().role)
    }

    @Test
    fun testerNoSeRegistraSiElErrorEsDeRed() = runTest {
        val repo = FakeAuthRepository(loginResult = FakeAuthRepository.failure("NETWORK"))
        val result = LoginAsTesterUseCase(repo).invoke(TesterAccount("t@medialarma.test", "Clave12345"))

        assertTrue(result.isFailure)
        assertTrue(repo.registerCalls.isEmpty())
    }

    @Test
    fun registroEnviaElRolElegido() = runTest {
        val repo = FakeAuthRepository()
        RegisterUseCase(repo).invoke("c@correo.mx", "Clave12345", "Carlos", Role.CAREGIVER)

        assertEquals(Role.CAREGIVER, repo.registerCalls.single().role)
    }

    @Test
    fun elCodigoDeVinculoSeNormaliza() = runTest {
        val care = FakeCareRepository()
        LinkPatientUseCase(care).invoke(" abc 234 ")

        assertEquals(listOf("ABC234"), care.linkedCodes)
    }

    @Test
    fun contactoQuitaEspaciosAntesDeEnviar() = runTest {
        val contact = FakeContactRepository()
        SendContactMessageUseCase(contact).invoke("  Héctor ", " hector@correo.mx ", " Hola \n")

        assertEquals(Triple("Héctor", "hector@correo.mx", "Hola"), contact.sent.single())
    }

    @Test
    fun rangoDeLosUltimosDiasIncluyeTodoHoy() {
        val (from, to) = LastDaysRangeUseCase(FakeTimeProvider(at(15), zone)).invoke(7)

        assertEquals(date.minusDays(6).atStartOfDay(zone).toInstant(), from)
        assertEquals(date.plusDays(1).atStartOfDay(zone).toInstant(), to)
    }
}
