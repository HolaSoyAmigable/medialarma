package com.medialarma.app.presentation

import com.medialarma.app.R
import com.medialarma.app.domain.model.TesterAccount
import com.medialarma.app.domain.usecase.GetTesterAccountUseCase
import com.medialarma.app.domain.usecase.LoginAsTesterUseCase
import com.medialarma.app.domain.usecase.LoginUseCase
import com.medialarma.app.testutil.FakeAuthRepository
import com.medialarma.app.testutil.FakeTesterAccountSource
import com.medialarma.app.testutil.MainDispatcherRule
import com.medialarma.app.presentation.auth.LoginViewModel
import com.medialarma.app.presentation.common.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val tester = TesterAccount("tester@medialarma.test", "TesterMediAlarma2026")

    /** El ViewModel solo recibe casos de uso; estos usan el repositorio falso. */
    private fun newViewModel(repo: FakeAuthRepository, account: TesterAccount? = null) = LoginViewModel(
        LoginUseCase(repo),
        LoginAsTesterUseCase(repo),
        GetTesterAccountUseCase(FakeTesterAccountSource(account))
    )

    @Test
    fun validaAntesDeLlamarALaApi() {
        val repo = FakeAuthRepository()
        val vm = newViewModel(repo)
        vm.onEmailChange("no-es-correo")
        vm.onLoginClick()

        assertEquals(UiText.Res(R.string.error_email), vm.uiState.value.emailError)
        assertEquals(UiText.Res(R.string.error_password_required), vm.uiState.value.passwordError)
        assertTrue(repo.loginCalls.isEmpty())
    }

    @Test
    fun elBotonDeTesterSoloApareceSiHayCuenta() {
        assertFalse(newViewModel(FakeAuthRepository(), null).uiState.value.canUseTester)
        assertTrue(newViewModel(FakeAuthRepository(), tester).uiState.value.canUseTester)
    }

    @Test
    fun testerRegistraLaCuentaSiNoExiste() {
        val repo = FakeAuthRepository(loginResult = FakeAuthRepository.failure("INVALID_CREDENTIALS"))
        val vm = newViewModel(repo, tester)
        vm.onTesterClick()

        assertEquals(listOf(tester.email to tester.password), repo.loginCalls)
        assertEquals(1, repo.registerCalls.size)
        assertNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun testerConOtraContrasenaMuestraUnMensajeClaro() {
        val repo = FakeAuthRepository(
            loginResult = FakeAuthRepository.failure("INVALID_CREDENTIALS"),
            registerResult = FakeAuthRepository.failure("EMAIL_ALREADY_EXISTS")
        )
        val vm = newViewModel(repo, tester)
        vm.onTesterClick()

        assertEquals(UiText.Res(R.string.error_tester_password), vm.uiState.value.error)
    }
}
