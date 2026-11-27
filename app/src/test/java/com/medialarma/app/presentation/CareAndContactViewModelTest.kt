package com.medialarma.app.presentation

import com.medialarma.app.R
import com.medialarma.app.domain.usecase.GetPatientsUseCase
import com.medialarma.app.domain.usecase.LinkPatientUseCase
import com.medialarma.app.domain.usecase.RemovePatientUseCase
import com.medialarma.app.domain.usecase.SendContactMessageUseCase
import com.medialarma.app.presentation.caregiver.PatientsViewModel
import com.medialarma.app.presentation.common.UiText
import com.medialarma.app.presentation.contact.ContactViewModel
import com.medialarma.app.testutil.FakeCareRepository
import com.medialarma.app.testutil.FakeContactRepository
import com.medialarma.app.testutil.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CareAndContactViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private fun patients(care: FakeCareRepository) =
        PatientsViewModel(GetPatientsUseCase(care), LinkPatientUseCase(care), RemovePatientUseCase(care))

    @Test
    fun codigoIncompletoNoLlegaALaApi() {
        val care = FakeCareRepository()
        val vm = patients(care)
        vm.onCodeChange("ab1")
        vm.onLinkClick()

        assertEquals(UiText.Res(R.string.error_link_code), vm.uiState.value.codeError)
        assertTrue(care.linkedCodes.isEmpty())
    }

    @Test
    fun vincularRecargaLaListaDePacientes() {
        val care = FakeCareRepository().apply { patients = listOf(FakeCareRepository.PATIENT) }
        val vm = patients(care)
        vm.onCodeChange("abc234")
        vm.onLinkClick()

        assertEquals(listOf("ABC234"), care.linkedCodes)
        assertEquals(listOf(FakeCareRepository.PATIENT), vm.uiState.value.patients)
        assertEquals("", vm.uiState.value.code)
    }

    @Test
    fun contactoValidaAntesDeEnviar() {
        val contact = FakeContactRepository()
        val vm = ContactViewModel(SendContactMessageUseCase(contact))
        vm.onEmailChange("no-es-correo")
        vm.onSendClick()

        val s = vm.uiState.value
        assertEquals(UiText.Res(R.string.error_contact_name, listOf(60)), s.nameError)
        assertEquals(UiText.Res(R.string.error_email), s.emailError)
        assertEquals(UiText.Res(R.string.error_contact_message, listOf(1000)), s.messageError)
        assertTrue(contact.sent.isEmpty())
    }

    @Test
    fun contactoEnviadoLimpiaElFormulario() {
        val contact = FakeContactRepository()
        val vm = ContactViewModel(SendContactMessageUseCase(contact))
        vm.onNameChange("Héctor")
        vm.onEmailChange("hector@correo.mx")
        vm.onMessageChange("La app es muy útil")
        vm.onSendClick()

        assertEquals(1, contact.sent.size)
        assertTrue(vm.uiState.value.sent)
        assertEquals("", vm.uiState.value.message)
    }
}
