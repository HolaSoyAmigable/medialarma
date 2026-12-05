package com.medialarma.app.presentation.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.AsNeededItem
import com.medialarma.app.domain.model.TodayItem
import com.medialarma.app.domain.usecase.FindDoseToConfirmUseCase
import com.medialarma.app.domain.usecase.IsShakeAvailableUseCase
import com.medialarma.app.domain.usecase.ObserveShakesUseCase
import com.medialarma.app.domain.usecase.ObserveTodayUseCase
import com.medialarma.app.domain.usecase.RecordAsNeededDoseUseCase
import com.medialarma.app.domain.usecase.RecordDoseUseCase
import com.medialarma.app.domain.usecase.UndoAsNeededDoseUseCase
import com.medialarma.app.domain.usecase.UndoDoseUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class TodayUiState(
    val date: LocalDate? = null,
    val items: List<TodayItem> = emptyList(),
    val isLoading: Boolean = true,
    /** El teléfono tiene acelerómetro. */
    val shakeAvailable: Boolean = false,
    /** Toma que se marcaría como tomada al agitar el teléfono ahora. */
    val doseToConfirm: TodayItem? = null,
    /** Medicamentos "solo cuando lo necesito" de hoy. */
    val asNeeded: List<AsNeededItem> = emptyList()
)

/** Toma que se registró al agitar el teléfono (para mostrarlo con opción de deshacer). */
data class ShakeConfirmation(val item: TodayItem)

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val observeToday: ObserveTodayUseCase,
    private val recordDose: RecordDoseUseCase,
    private val undoDose: UndoDoseUseCase,
    private val findDoseToConfirm: FindDoseToConfirmUseCase,
    private val observeShakes: ObserveShakesUseCase,
    isShakeAvailable: IsShakeAvailableUseCase,
    private val recordAsNeeded: RecordAsNeededDoseUseCase,
    private val undoAsNeeded: UndoAsNeededDoseUseCase
) : ViewModel() {

    private val shakeAvailable = isShakeAvailable()
    private val refreshTick = MutableStateFlow(0L)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<TodayUiState> = refreshTick
        .flatMapLatest { observeToday() }
        .map { plan ->
            TodayUiState(
                date = plan.date,
                items = plan.items,
                isLoading = false,
                shakeAvailable = shakeAvailable,
                doseToConfirm = if (shakeAvailable) findDoseToConfirm(plan.items) else null,
                asNeeded = plan.asNeeded
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState(shakeAvailable = shakeAvailable))

    private val _shakeConfirmations = Channel<ShakeConfirmation>(Channel.BUFFERED)
    val shakeConfirmations: Flow<ShakeConfirmation> = _shakeConfirmations.receiveAsFlow()

    /** Al volver a la pantalla: puede haber cambiado el día o haber pasado la hora de alguna toma. */
    fun refresh() {
        refreshTick.value++
    }

    fun onTaken(item: TodayItem) = record(item, IntakeStatus.TAKEN)

    fun onSkipped(item: TodayItem) = record(item, IntakeStatus.SKIPPED)

    fun onUndo(item: TodayItem) {
        viewModelScope.launch { undoDose(item) }
    }

    /** "Tomé una ahora" (no hace nada si ya llegó al máximo del día; la tarjeta lo explica). */
    fun onTookAsNeeded(item: AsNeededItem) {
        viewModelScope.launch { recordAsNeeded(item) }
    }

    fun onUndoAsNeeded(item: AsNeededItem) {
        viewModelScope.launch { undoAsNeeded(item) }
    }

    /**
     * Escucha el acelerómetro mientras dure la corrutina que la llama. La pantalla la llama dentro de
     * repeatOnLifecycle(RESUMED): al salir o pausar la app se cancela y el sensor se libera.
     */
    suspend fun listenForShakes() {
        observeShakes().collect {
            val item = uiState.value.doseToConfirm ?: return@collect
            recordDose(item, IntakeStatus.TAKEN)
            _shakeConfirmations.send(ShakeConfirmation(item))
        }
    }

    /** Deshace una toma confirmada con la sacudida (el registro se busca de nuevo porque aún no tenía id). */
    fun onUndoShake(confirmation: ShakeConfirmation) {
        val dose = confirmation.item.dose
        val current = uiState.value.items.firstOrNull {
            it.dose.medication.id == dose.medication.id && it.dose.scheduledAt == dose.scheduledAt
        } ?: return
        onUndo(current)
    }

    private fun record(item: TodayItem, status: IntakeStatus) {
        viewModelScope.launch { recordDose(item, status) }
    }
}
