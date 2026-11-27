package com.medialarma.app.presentation

import androidx.lifecycle.SavedStateHandle
import com.medialarma.app.R
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.testutil.FakeMedicationRepository
import com.medialarma.app.testutil.MainDispatcherRule
import com.medialarma.app.presentation.common.UiText
import com.medialarma.app.presentation.medications.MedicationFormViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import com.medialarma.app.domain.usecase.GetMedicationUseCase
import com.medialarma.app.domain.usecase.SaveMedicationUseCase
import com.medialarma.app.testutil.FakeTimeProvider
import java.time.Instant
import java.time.LocalDate

class MedicationFormViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val today = LocalDate.of(2026, 11, 25)
    private val time = FakeTimeProvider(Instant.parse("2026-11-25T18:00:00Z")) // 12:00 en Ciudad de México

    private fun form(handle: SavedStateHandle, repo: FakeMedicationRepository) =
        MedicationFormViewModel(handle, GetMedicationUseCase(repo), SaveMedicationUseCase(repo), time)

    @Test
    fun guardarYTomarFotoPideAbrirLaCamaraConElIdGuardado() {
        val repo = FakeMedicationRepository()
        val vm = form(SavedStateHandle(), repo)
        vm.onNameChange("Losartán")
        vm.onDosageChange("50 mg")
        vm.onSaveClick(withPhoto = true)

        val s = vm.uiState.value
        assertTrue(s.openCameraAfterSave)
        assertEquals(repo.saved.keys.single(), s.savedId)
        assertEquals(today.toString(), repo.saved.values.single().startDate)
    }

    @Test
    fun alCrearPoneHoyComoFechaDeInicio() {
        val vm = form(SavedStateHandle(), FakeMedicationRepository())
        assertEquals("2026-11-25", vm.uiState.value.startDate)
        assertFalse(vm.uiState.value.isEditing)
    }

    @Test
    fun noGuardaSiHayErrores() {
        val repo = FakeMedicationRepository()
        val vm = form(SavedStateHandle(), repo)
        vm.onEndDateChange("2026-11-01") // anterior al inicio
        vm.onSaveClick()

        val s = vm.uiState.value
        assertEquals(UiText.Res(R.string.error_name_length, listOf(100)), s.nameError)
        assertEquals(UiText.Res(R.string.error_end_before_start), s.endDateError)
        assertFalse(s.saved)
        assertTrue(repo.saved.isEmpty())
    }

    @Test
    fun guardaUnMedicamentoNuevo() {
        val repo = FakeMedicationRepository()
        val vm = form(SavedStateHandle(), repo)
        vm.onNameChange("Paracetamol")
        vm.onDosageChange("500 mg")
        vm.onSaveClick()

        assertTrue(vm.uiState.value.saved)
        val saved = repo.saved.values.single()
        assertEquals("Paracetamol", saved.name)
        assertEquals("2026-11-25", saved.startDate)
    }

    @Test
    fun alEditarCargaYConservaElId() {
        val existing = Medication("m1", "Ibuprofeno", "400 mg", null, "2026-11-01", null, true)
        val repo = FakeMedicationRepository(listOf(existing))
        val vm = form(SavedStateHandle(mapOf("id" to "m1")), repo)
        assertEquals("Ibuprofeno", vm.uiState.value.name)

        vm.onDosageChange("600 mg")
        vm.onSaveClick()
        assertEquals("600 mg", repo.saved.getValue("m1").dosage)
        assertEquals(1, repo.saved.size)
    }
}
