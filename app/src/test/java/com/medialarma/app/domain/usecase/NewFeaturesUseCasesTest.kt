package com.medialarma.app.domain.usecase

import com.medialarma.app.domain.model.AsNeededItem
import com.medialarma.app.domain.model.Intake
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.model.User
import com.medialarma.app.domain.validation.Validators
import com.medialarma.app.testutil.FakeIntakeRepository
import com.medialarma.app.testutil.FakeMedicationRepository
import com.medialarma.app.testutil.FakeProfileRepository
import com.medialarma.app.testutil.FakeScheduleRepository
import com.medialarma.app.testutil.FakeTimeProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

class NewFeaturesUseCasesTest {
    private val time = FakeTimeProvider(Instant.parse("2026-12-01T18:00:00Z")) // 12:00 en Ciudad de México
    private val prn = Medication("p", "Paracetamol", "500 mg", null, "2026-11-01", null, true, asNeeded = true, maxDailyDoses = 1)

    @Test
    fun tomeUnaAhoraRegistraUnaTomaSinHorario() = runTest {
        val intakes = FakeIntakeRepository()
        assertTrue(RecordAsNeededDoseUseCase(intakes, time)(AsNeededItem(prn, emptyList())))
        val saved = intakes.saved.single()
        assertEquals(IntakeStatus.TAKEN, saved.status)
        assertNull(saved.scheduleId)
        assertEquals(time.now, saved.takenAt)
    }

    @Test
    fun alLlegarAlMaximoNoRegistraOtra() = runTest {
        val intakes = FakeIntakeRepository()
        val previous = Intake("i", "p", null, time.now.minusSeconds(3600), IntakeStatus.TAKEN, time.now.minusSeconds(3600))
        assertFalse(RecordAsNeededDoseUseCase(intakes, time)(AsNeededItem(prn, listOf(previous))))
        assertTrue(intakes.saved.isEmpty())
    }

    @Test
    fun deshacerQuitaLaUltimaTomaSegunNecesidad() = runTest {
        val last = Intake("i2", "p", null, time.now, IntakeStatus.TAKEN, time.now)
        val first = Intake("i1", "p", null, time.now.minusSeconds(600), IntakeStatus.TAKEN, time.now.minusSeconds(600))
        val intakes = FakeIntakeRepository(listOf(first, last))
        UndoAsNeededDoseUseCase(intakes)(AsNeededItem(prn, listOf(last, first)))
        assertEquals(listOf("i1"), intakes.saved.map { it.id })
    }

    @Test
    fun compreMasSumaAlInventario() = runTest {
        val med = Medication("m", "Losartán", "50 mg", null, "2026-11-01", null, true, stock = 3)
        val repo = FakeMedicationRepository(listOf(med))
        RestockMedicationUseCase(repo)("m", 30)
        assertEquals(33, repo.saved.getValue("m").stock)
        RestockMedicationUseCase(repo)("m", 0) // no hace nada
        assertEquals(33, repo.saved.getValue("m").stock)
    }

    @Test
    fun elReporteSeArmaConLosDatosDelTelefono() = runTest {
        val med = Medication("m", "Losartán", "50 mg", null, "2026-11-01", null, true)
        val schedule = Schedule("s", "m", LocalTime.of(8, 0), DayOfWeek.entries.toSet())
        val intakes = FakeIntakeRepository(
            listOf(
                Intake("a", "m", "s", Instant.parse("2026-11-30T14:00:00Z"), IntakeStatus.TAKEN, Instant.parse("2026-11-30T14:01:00Z")),
                Intake("b", "m", "s", Instant.parse("2026-12-01T14:00:00Z"), IntakeStatus.MISSED, null),
                Intake("c", "p", null, Instant.parse("2026-12-01T16:00:00Z"), IntakeStatus.TAKEN, Instant.parse("2026-12-01T16:00:00Z"))
            )
        )
        val report = BuildDoctorReportUseCase(
            FakeMedicationRepository(listOf(med, prn)),
            FakeScheduleRepository(listOf(schedule)),
            intakes,
            FakeProfileRepository(User("u", "maria@x.mx", "María")),
            time
        )(7)

        assertEquals("María", report.patientName)
        assertEquals(2L, report.adherence.total) // la toma "según necesidad" no cuenta
        assertEquals(50.0, report.adherence.percent!!, 0.0)
        assertEquals(listOf("b"), report.notTaken.map { it.intake.id })
        assertEquals(1, report.medications.first { it.medication.id == "p" }.asNeededCount)
        assertEquals(listOf("s"), report.medications.first { it.medication.id == "m" }.schedules.map { it.id })
    }

    @Test
    fun elReporteSaleAunqueNoHayaConexion() = runTest {
        val report = BuildDoctorReportUseCase(
            FakeMedicationRepository(), FakeScheduleRepository(), FakeIntakeRepository(), FakeProfileRepository(null), time
        )(30)
        assertNull(report.patientName)
        assertEquals(time.now.atZone(time.zoneId).toLocalDate().minusDays(29), report.from)
    }

    @Test
    fun telefonoOpcionalConLasMismasReglasQueLaApi() {
        assertTrue(Validators.isValidPhone(""))
        assertTrue(Validators.isValidPhone("+52 (961) 123-4567"))
        assertFalse(Validators.isValidPhone("12345"))
        assertFalse(Validators.isValidPhone("961-ABC-4567"))
    }
}
