package com.medialarma.app.presentation.medications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.presentation.common.EmptyState
import com.medialarma.app.presentation.common.InstructionChips
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.LoadingState
import com.medialarma.app.presentation.common.MaDateField
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaButtonStyle
import com.medialarma.app.presentation.common.MaTextField
import com.medialarma.app.presentation.common.MaTopBar
import com.medialarma.app.presentation.common.ScreenPadding
import com.medialarma.app.presentation.common.SwitchRow
import com.medialarma.app.presentation.common.asString
import com.medialarma.app.presentation.common.toLocalDateOrNull

/** Figma 2.5. Formulario reutilizable: crea si no hay id en la ruta y edita si lo hay. */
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            MaTopBar(
                title = stringResource(if (state.isEditing) R.string.medication_edit_title else R.string.medication_new_title),
                onBack = onBack
            )
        }
    ) { padding ->
        when {
            state.isLoading -> LoadingState(Modifier.padding(padding))
            state.notFound -> EmptyState(stringResource(R.string.medication_not_found), Modifier.padding(padding))
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(ItemSpacing)
            ) {
                MaTextField(
                    value = state.name,
                    onValueChange = viewModel::onNameChange,
                    label = stringResource(R.string.field_name),
                    error = state.nameError?.asString()
                )
                MaTextField(
                    value = state.dosage,
                    onValueChange = viewModel::onDosageChange,
                    label = stringResource(R.string.field_dosage),
                    helper = stringResource(R.string.field_dosage_helper),
                    error = state.dosageError?.asString()
                )
                MaTextField(
                    value = state.notes,
                    onValueChange = viewModel::onNotesChange,
                    label = stringResource(R.string.field_notes_optional),
                    error = state.notesError?.asString(),
                    singleLine = false,
                    minLines = 2
                )
                // Fechas con calendario: se tocan y se elige el día (no hay que escribir el formato).
                val startDate = state.startDate.toLocalDateOrNull()
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    MaDateField(
                        value = startDate,
                        onValueChange = { date -> date?.let { viewModel.onStartDateChange(it.toString()) } },
                        label = stringResource(R.string.field_start_short),
                        dialogTitle = stringResource(R.string.date_picker_start_title),
                        error = state.startDateError?.asString(),
                        modifier = Modifier.weight(1f)
                    )
                    MaDateField(
                        value = state.endDate.toLocalDateOrNull(),
                        onValueChange = { date -> viewModel.onEndDateChange(date?.toString().orEmpty()) },
                        label = stringResource(R.string.field_end_short),
                        placeholder = stringResource(R.string.field_end_placeholder),
                        dialogTitle = stringResource(R.string.date_picker_end_title),
                        error = state.endDateError?.asString(),
                        minDate = startDate,
                        clearText = stringResource(R.string.action_clear_end_date),
                        modifier = Modifier.weight(1f)
                    )
                }
                // ---- Solo cuando lo necesito ----
                SwitchRow(
                    title = stringResource(R.string.medication_as_needed),
                    subtitle = stringResource(R.string.medication_as_needed_hint),
                    checked = state.asNeeded,
                    onCheckedChange = viewModel::onAsNeededChange
                )
                if (state.asNeeded) {
                    MaTextField(
                        value = state.maxDailyDoses,
                        onValueChange = viewModel::onMaxDailyChange,
                        label = stringResource(R.string.field_max_daily),
                        helper = stringResource(R.string.field_max_daily_helper),
                        error = state.maxDailyError?.asString(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                // ---- Instrucciones (opciones fijas) ----
                Text(stringResource(R.string.medication_instructions_label), style = MaterialTheme.typography.labelMedium)
                InstructionChips(selected = state.instructions, onToggle = viewModel::onInstructionToggle)

                // ---- Inventario ----
                Text(stringResource(R.string.medication_stock_title), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    MaTextField(
                        value = state.stock,
                        onValueChange = viewModel::onStockChange,
                        label = stringResource(R.string.field_stock),
                        helper = stringResource(R.string.field_stock_helper),
                        error = state.stockError?.asString(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    MaTextField(
                        value = state.refillThreshold,
                        onValueChange = viewModel::onRefillThresholdChange,
                        label = stringResource(R.string.field_refill_threshold),
                        error = state.refillThresholdError?.asString(),
                        enabled = state.stock.isNotBlank(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                SwitchRow(
                    title = stringResource(R.string.medication_remind),
                    subtitle = null,
                    checked = state.active,
                    onCheckedChange = viewModel::onActiveChange
                )

                if (state.isEditing) {
                    MaButton(
                        text = stringResource(R.string.action_save),
                        onClick = { viewModel.onSaveClick() },
                        loading = state.isSaving,
                        icon = Icons.Filled.Check,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    // Al registrar un medicamento se puede tomar la foto de la caja (se sube a la API al sincronizar).
                    MaButton(
                        text = stringResource(R.string.action_save_and_photo),
                        onClick = { viewModel.onSaveClick(withPhoto = true) },
                        loading = state.isSaving,
                        icon = Icons.Filled.PhotoCamera,
                        modifier = Modifier.fillMaxWidth()
                    )
                    MaButton(
                        text = stringResource(R.string.action_save_without_photo),
                        onClick = { viewModel.onSaveClick() },
                        enabled = !state.isSaving,
                        style = MaButtonStyle.Secondary,
                        icon = Icons.Filled.Check,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
