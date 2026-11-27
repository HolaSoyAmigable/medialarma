package com.medialarma.app.presentation.medications

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.R
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.repository.TimeProvider
import com.medialarma.app.domain.usecase.GetMedicationUseCase
import com.medialarma.app.domain.usecase.SaveMedicationUseCase
import com.medialarma.app.domain.validation.Validators
import com.medialarma.app.presentation.common.UiText
import com.medialarma.app.presentation.common.uiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class MedicationFormUiState(
    val isEditing: Boolean = false,
    val name: String = "",
    val dosage: String = "",
    val notes: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val active: Boolean = true,
    val nameError: UiText? = null,
    val dosageError: UiText? = null,
    val notesError: UiText? = null,
    val startDateError: UiText? = null,
    val endDateError: UiText? = null,
    val isLoading: Boolean = false,
    val notFound: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    /** Id del medicamento guardado; con [openCameraAfterSave] la pantalla abre la cámara para su foto. */
    val savedId: String? = null,
    val openCameraAfterSave: Boolean = false
)

/**
 * Un solo ViewModel para crear (sin id) y editar (con id). Guarda en la base local, así que funciona sin
 * conexión; la API recibe el cambio al sincronizar. Las reglas son las mismas que valida la API.
 */
@HiltViewModel
class MedicationFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getMedication: GetMedicationUseCase,
    private val saveMedication: SaveMedicationUseCase,
    time: TimeProvider
) : ViewModel() {

    private val today: () -> LocalDate = { time.now().atZone(time.zone()).toLocalDate() }

    private val editingId: String? = savedStateHandle.get<String>("id")

    // El id lo genera la app: si el envío a la API se repite, no se duplica (POST idempotente).
    private val newId: String = UUID.randomUUID().toString()

    private val _uiState = MutableStateFlow(
        MedicationFormUiState(
            isEditing = editingId != null,
            isLoading = editingId != null,
            startDate = if (editingId == null) today().toString() else ""
        )
    )
    val uiState: StateFlow<MedicationFormUiState> = _uiState.asStateFlow()

    init {
        if (editingId != null) loadExisting(editingId)
    }

    private fun loadExisting(id: String) {
        viewModelScope.launch {
            val m = getMedication(id)
            _uiState.update {
                if (m == null) {
                    it.copy(isLoading = false, notFound = true)
                } else {
                    it.copy(
                        isLoading = false,
                        name = m.name,
                        dosage = m.dosage,
                        notes = m.notes.orEmpty(),
                        startDate = m.startDate,
                        endDate = m.endDate.orEmpty(),
                        active = m.active
                    )
                }
            }
        }
    }

    fun onNameChange(v: String) = _uiState.update { it.copy(name = v, nameError = null) }
    fun onDosageChange(v: String) = _uiState.update { it.copy(dosage = v, dosageError = null) }
    fun onNotesChange(v: String) = _uiState.update { it.copy(notes = v, notesError = null) }
    fun onStartDateChange(v: String) = _uiState.update { it.copy(startDate = v, startDateError = null) }
    fun onEndDateChange(v: String) = _uiState.update { it.copy(endDate = v, endDateError = null) }
    fun onActiveChange(v: Boolean) = _uiState.update { it.copy(active = v) }

    /** [withPhoto] = true: "Guardar y tomar foto". */
    fun onSaveClick(withPhoto: Boolean = false) {
        val s = _uiState.value
        if (s.isSaving) return

        val nameError = if (s.name.trim().length !in 1..NAME_MAX) uiText(R.string.error_name_length, NAME_MAX) else null
        val dosageError = if (s.dosage.trim().length !in 1..DOSAGE_MAX) uiText(R.string.error_dosage_length, DOSAGE_MAX) else null
        val notesError = if (s.notes.trim().length > NOTES_MAX) uiText(R.string.error_notes_length, NOTES_MAX) else null
        val startValid = Validators.isValidDate(s.startDate)
        val startDateError = if (!startValid) uiText(R.string.error_date_format) else null
        val endDateError = when {
            s.endDate.isBlank() -> null
            !Validators.isValidDate(s.endDate) -> uiText(R.string.error_date_format)
            startValid && s.endDate.trim() < s.startDate.trim() -> uiText(R.string.error_end_before_start)
            else -> null
        }
        if (listOf(nameError, dosageError, notesError, startDateError, endDateError).any { it != null }) {
            _uiState.update {
                it.copy(
                    nameError = nameError, dosageError = dosageError, notesError = notesError,
                    startDateError = startDateError, endDateError = endDateError
                )
            }
            return
        }

        _uiState.update { it.copy(isSaving = true) }
        val medication = Medication(
            id = editingId ?: newId,
            name = s.name,
            dosage = s.dosage,
            notes = s.notes,
            startDate = s.startDate,
            endDate = s.endDate,
            active = s.active
        )
        viewModelScope.launch {
            saveMedication(medication)
            _uiState.update {
                it.copy(isSaving = false, saved = true, savedId = medication.id, openCameraAfterSave = withPhoto)
            }
        }
    }

    private companion object {
        // Límites de la API (MedicationRules)
        const val NAME_MAX = 100
        const val DOSAGE_MAX = 50
        const val NOTES_MAX = 500
    }
}
