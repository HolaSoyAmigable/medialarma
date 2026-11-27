package com.medialarma.app.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.domain.model.LinkCode
import com.medialarma.app.domain.model.LinkedUser
import com.medialarma.app.domain.usecase.GenerateLinkCodeUseCase
import com.medialarma.app.domain.usecase.GetCaregiversUseCase
import com.medialarma.app.domain.usecase.RemoveCaregiverUseCase
import com.medialarma.app.presentation.common.UiText
import com.medialarma.app.presentation.common.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CaregiversUiState(
    val isLoading: Boolean = true,
    val caregivers: List<LinkedUser> = emptyList(),
    /** Último código generado, para dictarlo o compartirlo con el cuidador. */
    val code: LinkCode? = null,
    val isGenerating: Boolean = false,
    val toRemove: LinkedUser? = null,
    val error: UiText? = null
)

/** Sección del perfil del paciente: quién lo cuida y el código para vincular a un cuidador nuevo. */
@HiltViewModel
class CaregiversViewModel @Inject constructor(
    private val getCaregivers: GetCaregiversUseCase,
    private val generateCode: GenerateLinkCodeUseCase,
    private val removeCaregiver: RemoveCaregiverUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaregiversUiState())
    val uiState: StateFlow<CaregiversUiState> = _uiState.asStateFlow()

    /** Se llama al mostrar la sección (también al volver: un cuidador pudo haber usado el código). */
    fun load() {
        viewModelScope.launch {
            getCaregivers()
                .onSuccess { list -> _uiState.update { it.copy(isLoading = false, caregivers = list, error = null) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.toUiText()) } }
        }
    }

    fun onGenerateCode() {
        if (_uiState.value.isGenerating) return
        _uiState.update { it.copy(isGenerating = true, error = null) }
        viewModelScope.launch {
            generateCode()
                .onSuccess { code -> _uiState.update { it.copy(isGenerating = false, code = code) } }
                .onFailure { e -> _uiState.update { it.copy(isGenerating = false, error = e.toUiText()) } }
        }
    }

    fun onRemoveClick(user: LinkedUser) = _uiState.update { it.copy(toRemove = user) }

    fun onRemoveDismiss() = _uiState.update { it.copy(toRemove = null) }

    fun onRemoveConfirm() {
        val user = _uiState.value.toRemove ?: return
        _uiState.update { it.copy(toRemove = null) }
        viewModelScope.launch {
            removeCaregiver(user.id)
                .onSuccess { load() }
                .onFailure { e -> _uiState.update { it.copy(error = e.toUiText()) } }
        }
    }
}
