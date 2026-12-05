package com.medialarma.app.presentation.medications

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.R
import com.medialarma.app.domain.model.Instruction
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
    /** "Solo cuando lo necesito": sin horarios ni alarmas. */
    val asNeeded: Boolean = false,
    /** Texto del campo; vacío = sin límite. */
    val maxDailyDoses: String = "",
    /** Inventario: vacío = no se lleva la cuenta. */
    val stock: String = "",
    val refillThreshold: String = Medication.DEFAULT_REFILL_THRESHOLD.toString(),
    val instructions: Set<Instruction> = emptySet(),
    val maxDailyError: UiText? = null,
    val stockError: UiText? = null,
    val refillThresholdError: UiText? = null,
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
                        active = m.active,
                        asNeeded = m.asNeeded,
                        maxDailyDoses = m.maxDailyDoses?.toString().orEmpty(),
                        stock = m.stock?.toString().orEmpty(),
                        refillThreshold = m.effectiveRefillThreshold.toString(),
                        instructions = m.instructions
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
    fun onAsNeededChange(v: Boolean) = _uiState.update { it.copy(asNeeded = v, maxDailyError = null) }
    fun onMaxDailyChange(v: String) = _uiState.update { it.copy(maxDailyDoses = v.filter(Char::isDigit).take(2), maxDailyError = null) }
    fun onStockChange(v: String) = _uiState.update { it.copy(stock = v.filter(Char::isDigit).take(4), stockError = null) }
    fun onRefillThresholdChange(v: String) =
        _uiState.update { it.copy(refillThreshold = v.filter(Char::isDigit).take(3), refillThresholdError = null) }

    fun onInstructionToggle(instruction: Instruction) = _uiState.update {
        it.copy(instructions = if (instruction in it.instructions) it.instructions - instruction else it.instructions + instruction)
    }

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
        // Números opcionales (mismos límites que la API).
        val maxDaily = s.maxDailyDoses.toIntOrNull()
        val maxDailyError = if (s.asNeeded && s.maxDailyDoses.isNotBlank() && (maxDaily == null || maxDaily !in 1..Medication.MAX_DAILY_DOSES_MAX)) {
            uiText(R.string.error_max_daily)
        } else null
        val stock = s.stock.toIntOrNull()
        val stockError = if (s.stock.isNotBlank() && (stock == null || stock !in 0..Medication.STOCK_MAX)) uiText(R.string.error_stock) else null
        val threshold = s.refillThreshold.toIntOrNull()
        val thresholdError = if (s.refillThreshold.isNotBlank() && (threshold == null || threshold !in 0..Medication.REFILL_THRESHOLD_MAX)) {
            uiText(R.string.error_refill_threshold)
        } else null

        val errors = listOf(nameError, dosageError, notesError, startDateError, endDateError, maxDailyError, stockError, thresholdError)
        if (errors.any { it != null }) {
            _uiState.update {
                it.copy(
                    nameError = nameError, dosageError = dosageError, notesError = notesError,
                    startDateError = startDateError, endDateError = endDateError,
                    maxDailyError = maxDailyError, stockError = stockError, refillThresholdError = thresholdError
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
            active = s.active,
            stock = stock,
            // El umbral solo importa si se lleva inventario; el valor por defecto no se guarda.
            refillThreshold = threshold?.takeIf { stock != null && it != Medication.DEFAULT_REFILL_THRESHOLD },
            asNeeded = s.asNeeded,
            maxDailyDoses = if (s.asNeeded) maxDaily else null,
            instructions = s.instructions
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
