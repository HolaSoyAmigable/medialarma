package com.medialarma.app.presentation.medications

import android.graphics.BitmapFactory
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Surface
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.window.Dialog
import com.medialarma.app.presentation.common.InstructionsLine
import com.medialarma.app.presentation.common.MaTextField
import com.medialarma.app.presentation.common.StockChip
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.repository.ScheduleRepository
import com.medialarma.app.presentation.common.ConfirmDialog
import com.medialarma.app.presentation.common.EmptyState
import com.medialarma.app.presentation.common.InfoRow
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.LoadingState
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaButtonStyle
import com.medialarma.app.presentation.common.MaCard
import com.medialarma.app.presentation.common.MaTopBar
import com.medialarma.app.presentation.common.ScreenPadding
import com.medialarma.app.presentation.common.SectionTitle
import com.medialarma.app.presentation.common.TouchTarget
import com.medialarma.app.presentation.common.daysSummary
import com.medialarma.app.presentation.common.formatHm
import com.medialarma.app.presentation.common.formatStoredDate

@Composable
fun MedicationDetailScreen(
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onAddSchedule: (medicationId: String) -> Unit,
    onEditSchedule: (medicationId: String, scheduleId: String) -> Unit,
    onTakePhoto: (medicationId: String) -> Unit,
    viewModel: MedicationDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Al volver de la cámara se recarga la foto.
    LifecycleResumeEffect(Unit) {
        viewModel.loadPhoto()
        onPauseOrDispose { }
    }

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            MaTopBar(
                title = state.medication?.name ?: stringResource(R.string.medication_detail_title),
                onBack = onBack
            )
        }
    ) { padding ->
        val medication = state.medication
        when {
            state.isLoading -> LoadingState(Modifier.padding(padding))
            medication == null -> EmptyState(stringResource(R.string.medication_not_found), Modifier.padding(padding))
            else -> DetailContent(
                medication = medication,
                schedules = state.schedules,
                photo = state.photo,
                onTakePhoto = { onTakePhoto(medication.id) },
                onEdit = { onEdit(medication.id) },
                onDelete = viewModel::onDeleteClick,
                onAddSchedule = { onAddSchedule(medication.id) },
                onEditSchedule = { onEditSchedule(medication.id, it.id) },
                onDeleteSchedule = viewModel::onDeleteScheduleClick,
                onRestock = viewModel::onRestockClick,
                modifier = Modifier.padding(padding)
            )
        }
    }

    if (state.showDeleteConfirm) {
        ConfirmDialog(
            title = state.medication?.name?.let { stringResource(R.string.medication_delete_title_named, it) }
                ?: stringResource(R.string.medication_delete_title),
            message = stringResource(R.string.medication_delete_message),
            confirmText = stringResource(R.string.action_confirm_delete),
            icon = Icons.Filled.Delete,
            onConfirm = viewModel::onDeleteConfirm,
            onDismiss = viewModel::onDeleteDismiss
        )
    }

    if (state.showRestock) {
        RestockDialog(
            units = state.restockUnits,
            onUnitsChange = viewModel::onRestockUnitsChange,
            onConfirm = viewModel::onRestockConfirm,
            onDismiss = viewModel::onRestockDismiss
        )
    }

    state.scheduleToDelete?.let { schedule ->
        ConfirmDialog(
            title = stringResource(R.string.schedule_delete_title),
            message = stringResource(R.string.schedule_delete_message, schedule.time.formatHm()),
            confirmText = stringResource(R.string.action_confirm_delete),
            icon = Icons.Filled.Delete,
            onConfirm = viewModel::onDeleteScheduleConfirm,
            onDismiss = viewModel::onDeleteScheduleDismiss
        )
    }
}

/** Figma 2.4: foto, datos, horarios y, al final, editar o eliminar. */
@Composable
private fun DetailContent(
    medication: Medication,
    schedules: List<Schedule>,
    photo: ByteArray?,
    onTakePhoto: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddSchedule: () -> Unit,
    onEditSchedule: (Schedule) -> Unit,
    onDeleteSchedule: (Schedule) -> Unit,
    onRestock: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(ItemSpacing)
    ) {
        MedicationPhoto(photo, onTakePhoto)

        MaCard {
            InfoRow(stringResource(R.string.field_dosage), medication.dosage)
            medication.notes?.takeIf { it.isNotBlank() }?.let { InfoRow(stringResource(R.string.field_notes), it) }
            InfoRow(stringResource(R.string.field_start_date), medication.startDate.formatStoredDate())
            medication.endDate?.let { InfoRow(stringResource(R.string.field_end_date), it.formatStoredDate()) }
            InfoRow(
                stringResource(R.string.field_status),
                stringResource(if (medication.active) R.string.medication_active else R.string.medication_inactive)
            )
            InstructionsLine(medication.instructions)
        }

        // ---- Inventario ----
        MaCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.field_stock_label),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                StockChip(medication)
            }
            if (medication.stock == null) {
                Text(
                    stringResource(R.string.field_stock_helper),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            MaButton(
                text = stringResource(R.string.action_restock),
                onClick = onRestock,
                style = MaButtonStyle.Tonal,
                icon = Icons.Filled.AddShoppingCart,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // ---- Horarios (un medicamento "según necesidad" no tiene) ----
        if (medication.asNeeded) {
            MaCard(containerColor = MaterialTheme.colorScheme.primaryContainer, border = null) {
                Text(stringResource(R.string.medication_as_needed), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.medication_as_needed_detail) +
                        (medication.maxDailyDoses?.let { " " + stringResource(R.string.report_as_needed_max, it).trim() } ?: ""),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else SchedulesSection(medication, schedules, onAddSchedule, onEditSchedule, onDeleteSchedule)

        MaButton(
            text = stringResource(R.string.action_edit_medication),
            onClick = onEdit,
            style = MaButtonStyle.Secondary,
            icon = Icons.Filled.Edit,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        MaButton(
            text = stringResource(R.string.action_delete_medication),
            onClick = onDelete,
            style = MaButtonStyle.DangerOutline,
            icon = Icons.Filled.Delete,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SchedulesSection(
    medication: Medication,
    schedules: List<Schedule>,
    onAddSchedule: () -> Unit,
    onEditSchedule: (Schedule) -> Unit,
    onDeleteSchedule: (Schedule) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
        SectionTitle(stringResource(R.string.schedules_title)) {
            if (schedules.size < ScheduleRepository.MAX_PER_MEDICATION) {
                MaButton(
                    text = stringResource(R.string.action_add),
                    onClick = onAddSchedule,
                    style = MaButtonStyle.Tonal,
                    icon = Icons.Filled.Add
                )
            }
        }
        if (!medication.active) {
            Text(
                stringResource(R.string.schedules_inactive_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (schedules.isEmpty()) {
            Text(stringResource(R.string.schedules_empty), style = MaterialTheme.typography.bodyLarge)
        } else {
            schedules.forEach { schedule ->
                ScheduleRow(schedule, onEdit = { onEditSchedule(schedule) }, onDelete = { onDeleteSchedule(schedule) })
            }
        }
    }
}

/** "Compré más": cuántas pastillas se suman al inventario. */
@Composable
private fun RestockDialog(units: String, onUnitsChange: (String) -> Unit, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.restock_title), style = MaterialTheme.typography.titleLarge)
                MaTextField(
                    value = units,
                    onValueChange = onUnitsChange,
                    label = stringResource(R.string.restock_field),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                MaButton(
                    text = stringResource(R.string.action_add_to_stock),
                    onClick = onConfirm,
                    enabled = (units.toIntOrNull() ?: 0) > 0,
                    icon = Icons.Filled.Check,
                    modifier = Modifier.fillMaxWidth()
                )
                MaButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = onDismiss,
                    style = MaButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** Editar y eliminar son iconos de 56 dp con colores distintos (verde azulado y rojo). */
@Composable
private fun ScheduleRow(schedule: Schedule, onEdit: () -> Unit, onDelete: () -> Unit) {
    MaCard(contentPadding = PaddingValues(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(schedule.time.formatHm(), style = MaterialTheme.typography.titleLarge)
                Text(
                    daysSummary(schedule.days),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(TouchTarget)) {
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.action_edit),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(TouchTarget)) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** Foto del medicamento (para reconocer la caja o el frasco) y botón para tomarla o cambiarla. */
@Composable
private fun MedicationPhoto(photo: ByteArray?, onTakePhoto: () -> Unit) {
    val bitmap = remember(photo) {
        photo?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }.getOrNull() }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.photo_content_description),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(200.dp).clip(MaterialTheme.shapes.medium)
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            ) {
                Icon(
                    Icons.Filled.PhotoCamera,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    stringResource(R.string.medication_photo_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        MaButton(
            text = stringResource(if (bitmap == null) R.string.action_take_photo else R.string.action_change_photo),
            onClick = onTakePhoto,
            style = MaButtonStyle.Secondary,
            icon = Icons.Filled.PhotoCamera,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
