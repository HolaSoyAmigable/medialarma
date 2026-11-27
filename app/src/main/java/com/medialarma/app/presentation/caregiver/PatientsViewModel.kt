package com.medialarma.app.presentation.caregiver

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.R
import com.medialarma.app.domain.model.LinkedUser
import com.medialarma.app.domain.usecase.GetPatientsUseCase
import com.medialarma.app.domain.usecase.LinkPatientUseCase
import com.medialarma.app.domain.usecase.RemovePatientUseCase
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

data class PatientsUiState(
    val isLoading: Boolean = true,
    val loadError: UiText? = null,
    val patients: List<LinkedUser> = emptyList(),
    val code: String = "",
    val codeError: UiText? = null,
    val isLinking: Boolean = false,
    val message: UiText? = null,
    val toRemove: LinkedUser? = null
)

/** Pantalla principal del cuidador: sus pacientes y el formulario para vincular uno con su código. */
@HiltViewModel
class PatientsViewModel @Inject constructor(
    private val getPatients: GetPatientsUseCase,
    private val linkPatient: LinkPatientUseCase,
    private val removePatient: RemovePatientUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(PatientsUiState())
    val uiState: StateFlow<PatientsUiState> = _uiState.asStateFlow()

    fun load() {
        viewModelScope.launch {
            getPatients()
                .onSuccess { list -> _uiState.update { it.copy(isLoading = false, loadError = null, patients = list) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, loadError = e.toUiText()) } }
        }
    }

    fun onCodeChange(value: String) = _uiState.update {
        it.copy(code = value.uppercase().take(CODE_LENGTH + 2), codeError = null, message = null)
    }

    fun onLinkClick() {
        val s = _uiState.value
        if (s.isLinking) return
        if (s.code.filterNot { it.isWhitespace() }.length != CODE_LENGTH) {
            _uiState.update { it.copy(codeError = uiText(R.string.error_link_code)) }
            return
        }
        _uiState.update { it.copy(isLinking = true, codeError = null) }
        viewModelScope.launch {
            linkPatient(s.code)
                .onSuccess { patient ->
                    _uiState.update {
                        it.copy(isLinking = false, code = "", message = uiText(R.string.patients_linked, patient.displayName))
                    }
                    load()
                }
                .onFailure { e -> _uiState.update { it.copy(isLinking = false, codeError = e.toUiText()) } }
        }
    }

    fun onRemoveClick(patient: LinkedUser) = _uiState.update { it.copy(toRemove = patient) }

    fun onRemoveDismiss() = _uiState.update { it.copy(toRemove = null) }

    fun onRemoveConfirm() {
        val patient = _uiState.value.toRemove ?: return
        _uiState.update { it.copy(toRemove = null) }
        viewModelScope.launch {
            removePatient(patient.id)
                .onSuccess { load() }
                .onFailure { e -> _uiState.update { it.copy(message = e.toUiText()) } }
        }
    }

    private companion object {
        const val CODE_LENGTH = 6
    }
}
