package com.medialarma.app.presentation.caregiver

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.domain.model.Adherence
import com.medialarma.app.domain.model.PatientIntake
import com.medialarma.app.domain.usecase.GetPatientAdherenceUseCase
import com.medialarma.app.domain.usecase.GetPatientIntakesUseCase
import com.medialarma.app.domain.usecase.GetPatientsUseCase
import com.medialarma.app.domain.usecase.LastDaysRangeUseCase
import com.medialarma.app.presentation.common.UiText
import com.medialarma.app.presentation.common.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PatientDetailUiState(
    val isLoading: Boolean = true,
    val error: UiText? = null,
    val patientName: String? = null,
    /** Teléfono que el paciente compartió en su perfil (botón "Llamar"); null si no tiene. */
    val patientPhone: String? = null,
    val adherence: Adherence? = null,
    /** Más recientes primero. */
    val intakes: List<PatientIntake> = emptyList()
)

/** Tomas y cumplimiento de los últimos 7 días de un paciente vinculado (se consulta en línea). */
@HiltViewModel
class PatientDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getPatients: GetPatientsUseCase,
    private val getAdherence: GetPatientAdherenceUseCase,
    private val getIntakes: GetPatientIntakesUseCase,
    private val lastDays: LastDaysRangeUseCase
) : ViewModel() {

    val patientId: String = checkNotNull(savedStateHandle.get<String>("patientId"))

    private val _uiState = MutableStateFlow(PatientDetailUiState())
    val uiState: StateFlow<PatientDetailUiState> = _uiState.asStateFlow()

    fun load() {
        _uiState.update { it.copy(isLoading = it.adherence == null, error = null) }
        val (from, to) = lastDays(DAYS)
        viewModelScope.launch {
            val patient = async { getPatients().getOrNull()?.firstOrNull { it.id == patientId } }
            val adherence = async { getAdherence(patientId, from, to) }
            val intakes = async { getIntakes(patientId, from, to) }
            val adherenceResult = adherence.await()
            val intakesResult = intakes.await()
            val error = adherenceResult.exceptionOrNull() ?: intakesResult.exceptionOrNull()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = error?.toUiText(),
                    patientName = patient.await()?.displayName ?: it.patientName,
                    patientPhone = patient.await()?.phone ?: it.patientPhone,
                    adherence = adherenceResult.getOrNull() ?: it.adherence,
                    intakes = intakesResult.getOrNull()?.sortedByDescending { i -> i.scheduledAt } ?: it.intakes
                )
            }
        }
    }

    private companion object {
        const val DAYS = 7L
    }
}
