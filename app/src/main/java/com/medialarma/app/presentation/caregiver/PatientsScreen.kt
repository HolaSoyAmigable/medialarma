package com.medialarma.app.presentation.caregiver

import android.Manifest
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.domain.model.LinkedUser
import com.medialarma.app.presentation.common.ErrorState
import com.medialarma.app.presentation.common.PermissionCard
import com.medialarma.app.presentation.common.PermissionStatus
import com.medialarma.app.presentation.common.asString
import com.medialarma.app.presentation.common.rememberPermissionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientsScreen(
    onOpenPatient: (String) -> Unit,
    viewModel: PatientsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // El cuidador recibe avisos push: el permiso se pide aquí, explicando para qué es.
    val notifications = rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)

    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.patients_title)) }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && notifications.status != PermissionStatus.GRANTED) {
                item { PermissionCard(notifications, stringResource(R.string.patients_notifications_rationale)) }
            }

            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.patients_link_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.patients_link_hint), style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = state.code,
                            onValueChange = viewModel::onCodeChange,
                            label = { Text(stringResource(R.string.field_link_code)) },
                            isError = state.codeError != null,
                            supportingText = state.codeError?.let { { Text(it.asString()) } },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        state.message?.let { Text(it.asString(), color = MaterialTheme.colorScheme.primary) }
                        Button(onClick = viewModel::onLinkClick, enabled = !state.isLinking, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.action_link))
                        }
                    }
                }
            }

            when {
                state.loadError != null && state.patients.isEmpty() -> item {
                    ErrorState(state.loadError?.asString().orEmpty(), onRetry = viewModel::load)
                }
                !state.isLoading && state.patients.isEmpty() -> item {
                    Text(stringResource(R.string.patients_empty), style = MaterialTheme.typography.bodyLarge)
                }
                else -> items(state.patients, key = { it.id }) { patient ->
                    PatientRow(patient, onClick = { onOpenPatient(patient.id) }, onRemove = { viewModel.onRemoveClick(patient) })
                }
            }
        }
    }

    state.toRemove?.let { patient ->
        AlertDialog(
            onDismissRequest = viewModel::onRemoveDismiss,
            title = { Text(stringResource(R.string.patients_remove)) },
            text = { Text(stringResource(R.string.patients_remove_message, patient.displayName)) },
            confirmButton = { TextButton(onClick = viewModel::onRemoveConfirm) { Text(stringResource(R.string.action_delete)) } },
            dismissButton = { TextButton(onClick = viewModel::onRemoveDismiss) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun PatientRow(patient: LinkedUser, onClick: () -> Unit, onRemove: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(patient.displayName, style = MaterialTheme.typography.titleMedium)
                Text(patient.email, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.patients_remove))
            }
        }
    }
}
