package com.medialarma.app.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.domain.model.Adherence
import com.medialarma.app.domain.model.IntakeRecord
import com.medialarma.app.domain.usecase.GetAdherenceUseCase
import com.medialarma.app.domain.usecase.LastDaysRangeUseCase
import com.medialarma.app.domain.usecase.ObserveIntakeHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class HistoryRange(val days: Long) { WEEK(7), MONTH(30) }

/** Toma con el nombre de su medicamento (null si ya se borró; el historial se conserva). */
typealias HistoryItem = IntakeRecord

data class HistoryUiState(
    val range: HistoryRange = HistoryRange.WEEK,
    val items: List<HistoryItem> = emptyList(),
    val isLoadingItems: Boolean = true,
    val adherence: Adherence? = null,
    val isLoadingStats: Boolean = true
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val observeHistory: ObserveIntakeHistoryUseCase,
    private val getAdherence: GetAdherenceUseCase,
    private val lastDays: LastDaysRangeUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    private var itemsJob: Job? = null
    private var statsJob: Job? = null

    init {
        select(HistoryRange.WEEK)
    }

    fun onRangeSelected(range: HistoryRange) {
        if (range != _uiState.value.range) select(range)
    }

    /** Al volver a la pantalla: las estadísticas pueden haber cambiado (por ejemplo, tras sincronizar). */
    fun refreshStats() = loadStats(_uiState.value.range)

    private fun select(range: HistoryRange) {
        _uiState.update { it.copy(range = range, isLoadingItems = true) }
        val (from, to) = lastDays(range.days)
        itemsJob?.cancel()
        itemsJob = viewModelScope.launch {
            observeHistory(from, to).collect { items -> _uiState.update { it.copy(items = items, isLoadingItems = false) } }
        }
        loadStats(range)
    }

    private fun loadStats(range: HistoryRange) {
        val (from, to) = lastDays(range.days)
        statsJob?.cancel()
        statsJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStats = true) }
            val adherence = try {
                getAdherence(from, to)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            _uiState.update { it.copy(adherence = adherence, isLoadingStats = false) }
        }
    }
}
