package com.medialarma.app.presentation.medications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.medialarma.app.R
import com.medialarma.app.presentation.common.EmptyState
import com.medialarma.app.presentation.common.LoadingState
import com.medialarma.app.presentation.common.UiText
import com.medialarma.app.presentation.common.asString

/** Formulario reutilizable: crea si no hay id en la ruta y edita si lo hay. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    /** Tras "Guardar y tomar foto": abre la cámara para el medicamento recién guardado. */
    onSavedTakePhoto: (medicationId: String) -> Unit,
    viewModel: MedicationFormViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) {
        if (state.saved) {
            val id = state.savedId
            if (state.openCameraAfterSave && id != null) onSavedTakePhoto(id) else onSaved()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (state.isEditing) R.string.medication_edit_title else R.string.medication_new_title))
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        }
    ) { padding ->
        when {
            state.isLoading -> LoadingState(Modifier.padding(padding))
            state.notFound -> EmptyState(stringResource(R.string.medication_not_found), Modifier.padding(padding))
            else -> Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FormField(state.name, viewModel::onNameChange, stringResource(R.string.field_name), state.nameError)
                FormField(state.dosage, viewModel::onDosageChange, stringResource(R.string.field_dosage_hint), state.dosageError)
                FormField(
                    state.notes, viewModel::onNotesChange, stringResource(R.string.field_notes_optional), state.notesError,
                    singleLine = false
                )
                FormField(state.startDate, viewModel::onStartDateChange, stringResource(R.string.field_start_date_hint), state.startDateError)
                FormField(state.endDate, viewModel::onEndDateChange, stringResource(R.string.field_end_date_optional), state.endDateError)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.medication_active))
                    Switch(checked = state.active, onCheckedChange = viewModel::onActiveChange)
                }

                Button(
                    onClick = { viewModel.onSaveClick() },
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.action_save))
                }
                // Al registrar un medicamento se puede tomar la foto de la caja (se sube a la API al sincronizar).
                if (!state.isEditing) {
                    OutlinedButton(
                        onClick = { viewModel.onSaveClick(withPhoto = true) },
                        enabled = !state.isSaving,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.action_save_and_photo))
                    }
                }
            }
        }
    }
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: UiText?,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it.asString()) } },
        singleLine = singleLine,
        modifier = Modifier.fillMaxWidth()
    )
}
