package com.medialarma.app.presentation.caregiver

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.domain.model.LinkedUser
import com.medialarma.app.presentation.common.Avatar
import com.medialarma.app.presentation.common.ConfirmDialog
import com.medialarma.app.presentation.common.EmptyState
import com.medialarma.app.presentation.common.ErrorState
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.MaBanner
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaCard
import com.medialarma.app.presentation.common.MaTextField
import com.medialarma.app.presentation.common.MaTopBar
import com.medialarma.app.presentation.common.PermissionCard
import com.medialarma.app.presentation.common.PermissionStatus
import com.medialarma.app.presentation.common.ScreenPadding
import com.medialarma.app.presentation.common.TouchTarget
import com.medialarma.app.presentation.common.asString
import com.medialarma.app.presentation.common.rememberPermissionState

/** Figma 3.1 (Mis pacientes) y 4.6 (sin conexión). */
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MaTopBar(stringResource(R.string.patients_title)) }
    ) { padding ->
        // Sin conexión y sin datos guardados: pantalla de error completa con "Reintentar".
        if (state.loadError != null && state.patients.isEmpty()) {
            ErrorState(state.loadError?.asString().orEmpty(), onRetry = viewModel::load, modifier = Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(ItemSpacing)
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && notifications.status != PermissionStatus.GRANTED) {
                item {
                    PermissionCard(
                        state = notifications,
                        rationale = stringResource(R.string.patients_notifications_rationale),
                        title = stringResource(R.string.patients_notifications_title),
                        actionText = stringResource(R.string.action_allow_notifications),
                        icon = Icons.Filled.NotificationsActive
                    )
                }
            }

            item {
                MaCard {
                    Text(stringResource(R.string.patients_link_title), style = MaterialTheme.typography.titleMedium)
                    MaTextField(
                        value = state.code,
                        onValueChange = viewModel::onCodeChange,
                        label = stringResource(R.string.field_link_code),
                        helper = stringResource(R.string.patients_link_hint),
                        error = state.codeError?.asString(),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
                    )
                    state.message?.let { MaBanner(text = it.asString(), icon = Icons.Filled.CheckCircle) }
                    MaButton(
                        text = stringResource(R.string.action_link),
                        onClick = viewModel::onLinkClick,
                        loading = state.isLinking,
                        icon = Icons.Filled.Link,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!state.isLoading && state.patients.isEmpty()) {
                item {
                    EmptyState(
                        stringResource(R.string.patients_empty),
                        icon = Icons.Filled.Groups,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            } else {
                items(state.patients, key = { it.id }) { patient ->
                    PatientRow(patient, onClick = { onOpenPatient(patient.id) }, onRemove = { viewModel.onRemoveClick(patient) })
                }
            }
        }
    }

    state.toRemove?.let { patient ->
        ConfirmDialog(
            title = stringResource(R.string.patients_remove),
            message = stringResource(R.string.patients_remove_message, patient.displayName),
            confirmText = stringResource(R.string.patients_remove),
            icon = Icons.Filled.PersonRemove,
            onConfirm = viewModel::onRemoveConfirm,
            onDismiss = viewModel::onRemoveDismiss
        )
    }
}

/** Toda la tarjeta abre el detalle; "Dejar de acompañar" es un icono aparte, en rojo. */
@Composable
private fun PatientRow(patient: LinkedUser, onClick: () -> Unit, onRemove: () -> Unit) {
    MaCard(onClick = onClick, contentPadding = PaddingValues(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(patient.displayName)
            Column(Modifier.weight(1f)) {
                Text(patient.displayName, style = MaterialTheme.typography.titleLarge)
                Text(
                    patient.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            patient.phone?.let { phone ->
                val context = LocalContext.current
                IconButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}")))
                        }
                    },
                    modifier = Modifier.size(TouchTarget)
                ) {
                    Icon(
                        Icons.Filled.Call,
                        contentDescription = stringResource(R.string.action_call_named, patient.displayName),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(TouchTarget)) {
                Icon(
                    Icons.Filled.PersonRemove,
                    contentDescription = stringResource(R.string.patients_remove),
                    tint = MaterialTheme.colorScheme.error
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
