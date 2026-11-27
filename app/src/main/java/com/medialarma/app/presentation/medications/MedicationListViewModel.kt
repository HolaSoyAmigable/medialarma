package com.medialarma.app.presentation.medications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.usecase.ObserveMedicationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface MedicationListUiState {
    data object Loading : MedicationListUiState
    data class Success(val medications: List<Medication>) : MedicationListUiState
}

/** La lista sale de la base local: se actualiza sola al crear, editar, borrar o sincronizar. */
@HiltViewModel
class MedicationListViewModel @Inject constructor(observeMedications: ObserveMedicationsUseCase) : ViewModel() {
    val uiState: StateFlow<MedicationListUiState> = observeMedications()
        .map<List<Medication>, MedicationListUiState> { MedicationListUiState.Success(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MedicationListUiState.Loading)
}
