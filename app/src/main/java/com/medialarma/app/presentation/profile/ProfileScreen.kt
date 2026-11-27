package com.medialarma.app.presentation.profile

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.medialarma.app.R
import com.medialarma.app.data.hardware.ActivityBiometricHost
import com.medialarma.app.domain.model.Role
import com.medialarma.app.presentation.common.ErrorState
import com.medialarma.app.presentation.common.findActivity
import com.medialarma.app.presentation.common.LoadingState
import com.medialarma.app.presentation.common.asString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onLogout: () -> Unit,
    onContact: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val biometricTitle = stringResource(R.string.biometric_prompt_title)
    val biometricSubtitle = stringResource(R.string.biometric_prompt_enable_subtitle)

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.profile_title)) }) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                state.isLoading -> LoadingState(Modifier.fillMaxWidth())
                state.loadError != null -> ErrorState(
                    message = state.loadError?.asString().orEmpty(),
                    onRetry = viewModel::load,
                    modifier = Modifier.fillMaxWidth()
                )
                else -> {
                    Text(state.email, style = MaterialTheme.typography.titleMedium)
                    state.role?.let { role ->
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(stringResource(if (role == Role.PATIENT) R.string.role_patient else R.string.role_caregiver))
                            }
                        )
                    }
                    OutlinedTextField(
                        value = state.displayName,
                        onValueChange = viewModel::onNameChange,
                        label = { Text(stringResource(R.string.field_display_name)) },
                        isError = state.nameError != null,
                        supportingText = state.nameError?.let { { Text(it.asString()) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.timezone,
                        onValueChange = viewModel::onTimezoneChange,
                        label = { Text(stringResource(R.string.field_timezone)) },
                        isError = state.timezoneError != null,
                        supportingText = {
                            Text(state.timezoneError?.asString() ?: stringResource(R.string.field_timezone_hint))
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(onClick = viewModel::onUseDeviceTimezone) {
                        Text(stringResource(R.string.action_use_device_timezone))
                    }
                    state.message?.let { Text(it.asString(), color = MaterialTheme.colorScheme.primary) }
                    state.error?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error) }
                    Button(onClick = viewModel::onSaveClick, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }

            HorizontalDivider()

            if (state.role == Role.PATIENT) {
                CaregiversSection()
                HorizontalDivider()
            }

            // ---- Seguridad: bloqueo con huella o rostro ----
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.biometric_lock_title), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.biometric_lock_hint), style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = state.biometricLock,
                    onCheckedChange = { enabled ->
                        val activity = context.findActivity() as? FragmentActivity ?: return@Switch
                        viewModel.onBiometricLockChange(
                            enabled, ActivityBiometricHost(activity), biometricTitle, biometricSubtitle
                        )
                    }
                )
            }
            HorizontalDivider()

            // Disponibles aunque el perfil no cargue (por ejemplo, sin conexión).
            if (state.role == Role.PATIENT) {
                OutlinedButton(onClick = viewModel::onSyncNow, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.action_sync_now))
                }
            }
            OutlinedButton(onClick = onContact, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_contact))
            }
            OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_logout))
            }
            Button(
                onClick = viewModel::onDeleteClick,
                enabled = !state.isDeleting && !state.isLoading && state.loadError == null,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.action_delete_account))
            }
            Text(
                stringResource(R.string.profile_logout_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }

    if (state.showBiometricEnroll) {
        AlertDialog(
            onDismissRequest = viewModel::onBiometricEnrollDismiss,
            title = { Text(stringResource(R.string.biometric_lock_title)) },
            text = { Text(stringResource(R.string.biometric_none_enrolled)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onBiometricEnrollDismiss()
                    context.startActivity(biometricEnrollIntent())
                }) { Text(stringResource(R.string.action_open_settings)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onBiometricEnrollDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (state.showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::onDeleteDismiss,
            title = { Text(stringResource(R.string.profile_delete_title)) },
            text = { Text(stringResource(R.string.profile_delete_message)) },
            confirmButton = {
                TextButton(onClick = viewModel::onDeleteConfirm) { Text(stringResource(R.string.action_delete_account)) }
            },
            dismissButton = { TextButton(onClick = viewModel::onDeleteDismiss) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

/** Ajustes para registrar una huella o rostro (Android 11+) o, en versiones anteriores, los de seguridad. */
private fun biometricEnrollIntent(): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Intent(Settings.ACTION_BIOMETRIC_ENROLL).putExtra(
            Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
    } else {
        Intent(Settings.ACTION_SECURITY_SETTINGS)
    }
