package com.medialarma.app.presentation.contact

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.R
import com.medialarma.app.domain.usecase.SendContactMessageUseCase
import com.medialarma.app.domain.validation.Validators
import com.medialarma.app.presentation.common.UiText
import com.medialarma.app.presentation.common.toUiText
import com.medialarma.app.presentation.common.uiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContactUiState(
    val name: String = "",
    val email: String = "",
    val message: String = "",
    val nameError: UiText? = null,
    val emailError: UiText? = null,
    val messageError: UiText? = null,
    val isSending: Boolean = false,
    val error: UiText? = null,
    val sent: Boolean = false
)

/** "Contáctame": el formulario se envía a la API (POST /contact); no hace falta haber iniciado sesión. */
@HiltViewModel
class ContactViewModel @Inject constructor(private val sendMessage: SendContactMessageUseCase) : ViewModel() {

    private val _uiState = MutableStateFlow(ContactUiState())
    val uiState: StateFlow<ContactUiState> = _uiState.asStateFlow()

    fun onNameChange(v: String) = _uiState.update { it.copy(name = v, nameError = null, sent = false) }
    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v, emailError = null, sent = false) }
    fun onMessageChange(v: String) = _uiState.update { it.copy(message = v, messageError = null, sent = false) }

    fun onSendClick() {
        val s = _uiState.value
        if (s.isSending) return
        val nameError = if (s.name.trim().length !in 1..NAME_MAX) uiText(R.string.error_contact_name, NAME_MAX) else null
        val emailError = if (!Validators.isValidEmail(s.email)) uiText(R.string.error_email) else null
        val messageError =
            if (s.message.trim().length !in 1..MESSAGE_MAX) uiText(R.string.error_contact_message, MESSAGE_MAX) else null
        if (nameError != null || emailError != null || messageError != null) {
            _uiState.update { it.copy(nameError = nameError, emailError = emailError, messageError = messageError) }
            return
        }
        _uiState.update { it.copy(isSending = true, error = null) }
        viewModelScope.launch {
            sendMessage(s.name, s.email, s.message)
                .onSuccess { _uiState.update { ContactUiState(sent = true) } }
                .onFailure { e -> _uiState.update { it.copy(isSending = false, error = e.toUiText()) } }
        }
    }

    private companion object {
        // Límites de la API (POST /contact)
        const val NAME_MAX = 60
        const val MESSAGE_MAX = 1000
    }
}
