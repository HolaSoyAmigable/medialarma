package com.medialarma.app.presentation.schedules

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.R
import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.usecase.GetScheduleUseCase
import com.medialarma.app.domain.usecase.SaveScheduleResult
import com.medialarma.app.domain.usecase.SaveScheduleUseCase
import com.medialarma.app.domain.schedule.DaysOfWeekCodec
import com.medialarma.app.presentation.common.UiText
import com.medialarma.app.presentation.common.uiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject

data class ScheduleFormUiState(
    val isEditing: Boolean = false,
    val time: LocalTime = DEFAULT_TIME,
    val days: Set<DayOfWeek> = DaysOfWeekCodec.ALL_DAYS,
    val daysError: UiText? = null,
    val error: UiText? = null,
    val isLoading: Boolean = false,
    val notFound: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false
) {
    companion object {
        val DEFAULT_TIME: LocalTime = LocalTime.of(8, 0)
    }
}

/** Crea o edita un horario de un medicamento. Se guarda en la base local; las alarmas se reprograman solas. */
@HiltViewModel
class ScheduleFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getSchedule: GetScheduleUseCase,
    private val saveSchedule: SaveScheduleUseCase
) : ViewModel() {

    private val medicationId: String = checkNotNull(savedStateHandle.get<String>("medicationId"))
    private val editingId: String? = savedStateHandle.get<String>("id")
    private val newId: String = UUID.randomUUID().toString()

    private val _uiState = MutableStateFlow(
        ScheduleFormUiState(isEditing = editingId != null, isLoading = editingId != null)
    )
    val uiState: StateFlow<ScheduleFormUiState> = _uiState.asStateFlow()

    init {
        if (editingId != null) {
            viewModelScope.launch {
                val schedule = getSchedule(editingId)
                _uiState.update {
                    if (schedule == null) it.copy(isLoading = false, notFound = true)
                    else it.copy(isLoading = false, time = schedule.time, days = schedule.days)
                }
            }
        }
    }

    fun onTimeSelected(hour: Int, minute: Int) = _uiState.update { it.copy(time = LocalTime.of(hour, minute)) }

    fun onToggleDay(day: DayOfWeek) = _uiState.update {
        val days = if (day in it.days) it.days - day else it.days + day
        it.copy(days = days, daysError = null)
    }

    fun onAllDays() = _uiState.update { it.copy(days = DaysOfWeekCodec.ALL_DAYS, daysError = null) }

    fun onWeekdays() = _uiState.update { it.copy(days = DaysOfWeekCodec.WEEKDAYS, daysError = null) }

    fun onSaveClick() {
        val s = _uiState.value
        if (s.isSaving) return
        if (s.days.isEmpty()) {
            _uiState.update { it.copy(daysError = uiText(R.string.error_days_required)) }
            return
        }
        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            val result = saveSchedule(Schedule(editingId ?: newId, medicationId, s.time, s.days), isNew = editingId == null)
            _uiState.update {
                when (result) {
                    SaveScheduleResult.Saved -> it.copy(isSaving = false, saved = true)
                    is SaveScheduleResult.QuotaExceeded ->
                        it.copy(isSaving = false, error = uiText(R.string.error_schedule_quota, result.max))
                }
            }
        }
    }
}
