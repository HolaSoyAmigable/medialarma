package com.medialarma.app.presentation

import androidx.lifecycle.SavedStateHandle
import com.medialarma.app.R
import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.repository.ScheduleRepository
import com.medialarma.app.domain.schedule.DaysOfWeekCodec
import com.medialarma.app.testutil.FakeScheduleRepository
import com.medialarma.app.testutil.MainDispatcherRule
import com.medialarma.app.presentation.common.UiText
import com.medialarma.app.presentation.schedules.ScheduleFormViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import com.medialarma.app.domain.usecase.GetScheduleUseCase
import com.medialarma.app.domain.usecase.SaveScheduleUseCase
import java.time.DayOfWeek
import java.time.LocalTime

class ScheduleFormViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private fun newForm(repo: FakeScheduleRepository) =
        ScheduleFormViewModel(SavedStateHandle(mapOf("medicationId" to "m1")), GetScheduleUseCase(repo), SaveScheduleUseCase(repo))

    @Test
    fun exigeAlMenosUnDia() {
        val repo = FakeScheduleRepository()
        val vm = newForm(repo)
        DayOfWeek.entries.forEach { vm.onToggleDay(it) } // quita todos
        vm.onSaveClick()

        assertEquals(UiText.Res(R.string.error_days_required), vm.uiState.value.daysError)
        assertTrue(repo.saved.isEmpty())
    }

    @Test
    fun guardaHoraYDias() {
        val repo = FakeScheduleRepository()
        val vm = newForm(repo)
        vm.onTimeSelected(21, 30)
        vm.onWeekdays()
        vm.onSaveClick()

        val saved = repo.saved.values.single()
        assertEquals(LocalTime.of(21, 30), saved.time)
        assertEquals(DaysOfWeekCodec.WEEKDAYS, saved.days)
        assertEquals("m1", saved.medicationId)
        assertTrue(vm.uiState.value.saved)
    }

    @Test
    fun respetaElMaximoDeHorariosPorMedicamento() {
        val existing = (1..ScheduleRepository.MAX_PER_MEDICATION).map {
            Schedule("s$it", "m1", LocalTime.of(it % 24, 0), DaysOfWeekCodec.ALL_DAYS)
        }
        val repo = FakeScheduleRepository(existing)
        val vm = newForm(repo)
        vm.onSaveClick()

        assertEquals(
            UiText.Res(R.string.error_schedule_quota, listOf(ScheduleRepository.MAX_PER_MEDICATION)),
            vm.uiState.value.error
        )
        assertFalse(vm.uiState.value.saved)
        assertEquals(ScheduleRepository.MAX_PER_MEDICATION, repo.saved.size)
    }
}
