package com.medialarma.app.presentation

import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.schedule.DaysOfWeekCodec
import com.medialarma.app.domain.usecase.FindDoseToConfirmUseCase
import com.medialarma.app.domain.usecase.IsShakeAvailableUseCase
import com.medialarma.app.domain.usecase.ObserveShakesUseCase
import com.medialarma.app.domain.usecase.ObserveTodayUseCase
import com.medialarma.app.domain.usecase.RecordAsNeededDoseUseCase
import com.medialarma.app.domain.usecase.RecordDoseUseCase
import com.medialarma.app.domain.usecase.UndoAsNeededDoseUseCase
import com.medialarma.app.domain.usecase.UndoDoseUseCase
import com.medialarma.app.presentation.today.TodayViewModel
import com.medialarma.app.testutil.FakeIntakeRepository
import com.medialarma.app.testutil.FakeMedicationRepository
import com.medialarma.app.testutil.FakeMotionRepository
import com.medialarma.app.testutil.FakeReminderRepository
import com.medialarma.app.testutil.FakeScheduleRepository
import com.medialarma.app.testutil.FakeTimeProvider
import com.medialarma.app.testutil.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class TodayViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val zone = ZoneId.of("America/Mexico_City")
    private val date = LocalDate.of(2026, 11, 25)
    private fun at(h: Int, m: Int = 0) = ZonedDateTime.of(date, LocalTime.of(h, m), zone).toInstant()

    private val med = Medication("m1", "Paracetamol", "500 mg", null, "2026-11-01", null, true)
    private val morning = Schedule("s1", "m1", LocalTime.of(8, 0), DaysOfWeekCodec.ALL_DAYS)

    private val intakes = FakeIntakeRepository()
    private val motion = FakeMotionRepository()

    private fun viewModel(time: FakeTimeProvider, motion: FakeMotionRepository = this.motion) = TodayViewModel(
        observeToday = ObserveTodayUseCase(
            FakeMedicationRepository(listOf(med)), FakeScheduleRepository(listOf(morning)), intakes, time
        ),
        recordDose = RecordDoseUseCase(intakes, FakeReminderRepository(), time),
        undoDose = UndoDoseUseCase(intakes),
        findDoseToConfirm = FindDoseToConfirmUseCase(time),
        observeShakes = ObserveShakesUseCase(motion),
        isShakeAvailable = IsShakeAvailableUseCase(motion),
        recordAsNeeded = RecordAsNeededDoseUseCase(intakes, time),
        undoAsNeeded = UndoAsNeededDoseUseCase(intakes)
    )

    @Test
    fun agitarDentroDeLaVentanaMarcaLaTomaComoTomada() = runTest {
        val vm = viewModel(FakeTimeProvider(at(8, 10), zone))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} } // como la pantalla, que observa el estado
        assertEquals("s1", vm.uiState.value.doseToConfirm?.dose?.scheduleId)

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.listenForShakes() }
        motion.shake()

        assertEquals(IntakeStatus.TAKEN, intakes.saved.single().status)
        assertEquals("m1", vm.shakeConfirmations.first().item.dose.medication.id)
        assertNull(vm.uiState.value.doseToConfirm) // ya no queda nada que confirmar
    }

    @Test
    fun agitarFueraDeLaVentanaNoRegistraNada() = runTest {
        val vm = viewModel(FakeTimeProvider(at(14), zone))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.listenForShakes() }
        motion.shake()

        assertTrue(intakes.saved.isEmpty())
    }

    @Test
    fun sinAcelerometroNoSeOfreceAgitar() = runTest {
        val vm = viewModel(FakeTimeProvider(at(8), zone), FakeMotionRepository(available = false))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        assertFalse(vm.uiState.value.shakeAvailable)
        assertNull(vm.uiState.value.doseToConfirm)
    }

    @Test
    fun deshacerLaSacudidaDejaLaTomaPendiente() = runTest {
        val vm = viewModel(FakeTimeProvider(at(8, 10), zone))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.listenForShakes() }
        motion.shake()

        vm.onUndoShake(vm.shakeConfirmations.first())

        assertTrue(intakes.saved.isEmpty())
    }
}
