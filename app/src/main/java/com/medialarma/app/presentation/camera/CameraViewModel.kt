package com.medialarma.app.presentation.camera

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medialarma.app.R
import com.medialarma.app.domain.hardware.CameraSession
import com.medialarma.app.domain.usecase.CaptureMedicationPhotoUseCase
import com.medialarma.app.domain.usecase.CloseCameraUseCase
import com.medialarma.app.domain.usecase.OpenCameraUseCase
import com.medialarma.app.presentation.common.UiText
import com.medialarma.app.presentation.common.uiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CameraUiState(
    val isReady: Boolean = false,
    val isCapturing: Boolean = false,
    val error: UiText? = null,
    /** Foto guardada: la pantalla regresa. */
    val done: Boolean = false
)

/** Foto del medicamento: se guarda en el teléfono y se sube a la API (PUT /medications/{id}/photo) al sincronizar. */
@HiltViewModel
class CameraViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val openCamera: OpenCameraUseCase,
    private val capturePhoto: CaptureMedicationPhotoUseCase,
    private val closeCamera: CloseCameraUseCase
) : ViewModel() {

    private val medicationId: String = checkNotNull(savedStateHandle.get<String>("medicationId"))

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    /** La vista previa ya está en pantalla: se abre la cámara. */
    fun onPreviewReady(session: CameraSession) {
        viewModelScope.launch {
            openCamera(session)
                .onSuccess { _uiState.update { it.copy(isReady = true, error = null) } }
                .onFailure { _uiState.update { it.copy(isReady = false, error = uiText(R.string.camera_error_open)) } }
        }
    }

    fun onCaptureClick() {
        val s = _uiState.value
        if (!s.isReady || s.isCapturing) return
        _uiState.update { it.copy(isCapturing = true, error = null) }
        viewModelScope.launch {
            capturePhoto(medicationId)
                .onSuccess { _uiState.update { it.copy(isCapturing = false, done = true) } }
                .onFailure { _uiState.update { it.copy(isCapturing = false, error = uiText(R.string.camera_error_capture)) } }
        }
    }

    /** Al salir de la pantalla: se libera la cámara. */
    fun onPreviewGone() {
        closeCamera()
        _uiState.update { it.copy(isReady = false) }
    }

    override fun onCleared() {
        closeCamera()
    }
}
