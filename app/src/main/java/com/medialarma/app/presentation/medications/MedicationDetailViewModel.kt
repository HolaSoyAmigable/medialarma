package com.medialarma.app.presentation.medications

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.usecase.DeleteMedicationUseCase
import com.medialarma.app.domain.usecase.DeleteScheduleUseCase
import com.medialarma.app.domain.usecase.LoadMedicationPhotoUseCase
import com.medialarma.app.domain.usecase.RestockMedicationUseCase
import com.medialarma.app.domain.usecase.ObserveMedicationUseCase
import com.medialarma.app.domain.usecase.ObserveSchedulesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MedicationDetailUiState(
    val medication: Medication? = null,
    val schedules: List<Schedule> = emptyList(),
    val isLoading: Boolean = true,
    /** El medicamento ya no existe (se borró aquí o llegó borrado al sincronizar). */
    val notFound: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    /** Horario que se pidió borrar (se muestra el diálogo de confirmación). */
    val scheduleToDelete: Schedule? = null,
    val deleted: Boolean = false,
    /** Foto del medicamento (JPEG); null si no tiene o aún no se descarga. */
    val photo: ByteArray? = null,
    /** Diálogo "Compré más" abierto y lo que lleva escrito. */
    val showRestock: Boolean = false,
    val restockUnits: String = ""
)

@HiltViewModel
class MedicationDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeMedication: ObserveMedicationUseCase,
    observeSchedules: ObserveSchedulesUseCase,
    private val deleteMedication: DeleteMedicationUseCase,
    private val deleteSchedule: DeleteScheduleUseCase,
    private val loadMedicationPhoto: LoadMedicationPhotoUseCase,
    private val restockMedication: RestockMedicationUseCase
) : ViewModel() {

    val medicationId: String = checkNotNull(savedStateHandle.get<String>("id"))

    private val _uiState = MutableStateFlow(MedicationDetailUiState())
    val uiState: StateFlow<MedicationDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                observeMedication(medicationId),
                observeSchedules(medicationId)
            ) { medication, list -> medication to list }
                .collect { (medication, list) ->
                    _uiState.update {
                        it.copy(medication = medication, schedules = list, isLoading = false, notFound = medication == null)
                    }
                }
        }
    }

    fun onDeleteClick() = _uiState.update { it.copy(showDeleteConfirm = true) }

    fun onDeleteDismiss() = _uiState.update { it.copy(showDeleteConfirm = false) }

    fun onDeleteConfirm() {
        _uiState.update { it.copy(showDeleteConfirm = false) }
        viewModelScope.launch {
            deleteMedication(medicationId)
            _uiState.update { it.copy(deleted = true) }
        }
    }

    fun onRestockClick() = _uiState.update { it.copy(showRestock = true, restockUnits = "") }

    fun onRestockDismiss() = _uiState.update { it.copy(showRestock = false) }

    fun onRestockUnitsChange(v: String) = _uiState.update { it.copy(restockUnits = v.filter(Char::isDigit).take(4)) }

    /** Suma lo comprado al inventario; el medicamento se actualiza solo (se observa de la base local). */
    fun onRestockConfirm() {
        val units = _uiState.value.restockUnits.toIntOrNull() ?: 0
        _uiState.update { it.copy(showRestock = false) }
        if (units <= 0) return
        viewModelScope.launch { restockMedication(medicationId, units) }
    }

    fun onDeleteScheduleClick(schedule: Schedule) = _uiState.update { it.copy(scheduleToDelete = schedule) }

    fun onDeleteScheduleDismiss() = _uiState.update { it.copy(scheduleToDelete = null) }

    fun onDeleteScheduleConfirm() {
        val schedule = _uiState.value.scheduleToDelete ?: return
        _uiState.update { it.copy(scheduleToDelete = null) }
        viewModelScope.launch { deleteSchedule(schedule.id) }
    }

    /** Se llama al mostrar la pantalla (también al volver de la cámara con una foto nueva). */
    fun loadPhoto() {
        viewModelScope.launch {
            val bytes = loadMedicationPhoto(medicationId)
            _uiState.update { it.copy(photo = bytes) }
        }
    }
}
