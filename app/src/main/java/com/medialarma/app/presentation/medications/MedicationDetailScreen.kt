package com.medialarma.app.presentation.medications

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.repository.ScheduleRepository
import com.medialarma.app.presentation.common.EmptyState
import com.medialarma.app.presentation.common.LoadingState
import com.medialarma.app.presentation.common.daysSummary
import com.medialarma.app.presentation.common.formatHm

@OptIn(ExperimentalMaterial3Api::class)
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
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.medication_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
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
                modifier = Modifier.padding(padding)
            )
        }
    }

    if (state.showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::onDeleteDismiss,
            title = { Text(stringResource(R.string.medication_delete_title)) },
            text = { Text(stringResource(R.string.medication_delete_message)) },
            confirmButton = { TextButton(onClick = viewModel::onDeleteConfirm) { Text(stringResource(R.string.action_delete)) } },
            dismissButton = { TextButton(onClick = viewModel::onDeleteDismiss) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    state.scheduleToDelete?.let { schedule ->
        AlertDialog(
            onDismissRequest = viewModel::onDeleteScheduleDismiss,
            title = { Text(stringResource(R.string.schedule_delete_title)) },
            text = { Text(stringResource(R.string.schedule_delete_message, schedule.time.formatHm())) },
            confirmButton = {
                TextButton(onClick = viewModel::onDeleteScheduleConfirm) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDeleteScheduleDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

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
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val none = stringResource(R.string.value_none)
        MedicationPhoto(photo, onTakePhoto)
        DetailRow(stringResource(R.string.field_name), medication.name)
        DetailRow(stringResource(R.string.field_dosage), medication.dosage)
        DetailRow(stringResource(R.string.field_notes), medication.notes ?: none)
        DetailRow(stringResource(R.string.field_start_date), medication.startDate)
        DetailRow(stringResource(R.string.field_end_date), medication.endDate ?: none)
        DetailRow(
            stringResource(R.string.field_status),
            stringResource(if (medication.active) R.string.medication_active else R.string.medication_inactive)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.action_edit))
            }
            Button(
                onClick = onDelete,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.action_delete))
            }
        }

        HorizontalDivider()

        // ---- Horarios ----
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.schedules_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            if (schedules.size < ScheduleRepository.MAX_PER_MEDICATION) {
                TextButton(onClick = onAddSchedule) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(stringResource(R.string.action_add_schedule))
                }
            }
        }
        if (!medication.active) {
            Text(
                stringResource(R.string.schedules_inactive_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
        if (schedules.isEmpty()) {
            Text(stringResource(R.string.schedules_empty), style = MaterialTheme.typography.bodyMedium)
        } else {
            schedules.forEach { schedule ->
                ScheduleRow(schedule, onEdit = { onEditSchedule(schedule) }, onDelete = { onDeleteSchedule(schedule) })
            }
        }
    }
}

@Composable
private fun ScheduleRow(schedule: Schedule, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(schedule.time.formatHm(), style = MaterialTheme.typography.titleMedium)
                Text(daysSummary(schedule.days), style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_edit))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete))
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Foto del medicamento (para reconocer la caja o el frasco) y botón para tomarla o cambiarla. */
@Composable
private fun MedicationPhoto(photo: ByteArray?, onTakePhoto: () -> Unit) {
    val bitmap = remember(photo) {
        photo?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }.getOrNull() }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.photo_content_description),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(200.dp).clip(MaterialTheme.shapes.medium)
            )
        }
        OutlinedButton(onClick = onTakePhoto, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (bitmap == null) R.string.action_take_photo else R.string.action_change_photo))
        }
    }
}
