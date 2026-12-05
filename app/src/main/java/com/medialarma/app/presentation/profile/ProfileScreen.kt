package com.medialarma.app.presentation.profile

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.data.hardware.ActivityBiometricHost
import com.medialarma.app.domain.model.Role
import com.medialarma.app.presentation.common.Avatar
import com.medialarma.app.presentation.common.BannerKind
import com.medialarma.app.presentation.common.ConfirmDialog
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.MaBanner
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaButtonStyle
import com.medialarma.app.presentation.common.MaCard
import com.medialarma.app.presentation.common.MaTextField
import com.medialarma.app.presentation.common.MaTopBar
import com.medialarma.app.presentation.common.ScreenPadding
import com.medialarma.app.presentation.common.SectionTitle
import com.medialarma.app.presentation.common.StatusChip
import com.medialarma.app.presentation.common.SwitchRow
import com.medialarma.app.presentation.common.asString
import com.medialarma.app.presentation.common.findActivity
import com.medialarma.app.presentation.theme.StatusColors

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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MaTopBar(stringResource(R.string.profile_title)) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(ItemSpacing)
        ) {
            when {
                state.isLoading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.loadError != null -> MaBanner(
                    text = state.loadError?.asString().orEmpty(),
                    kind = BannerKind.Error,
                    actionText = stringResource(R.string.action_retry),
                    actionStyle = MaButtonStyle.Secondary,
                    onAction = viewModel::load
                )
                else -> ProfileHeader(state.displayName, state.email, state.role)
            }

            // ---- Paciente: cuidadores y código para vincular (Figma 2.9) ----
            if (state.role == Role.PATIENT) CaregiversSection()

            // ---- Mis datos (Figma 3.3) ----
            if (!state.isLoading && state.loadError == null) {
                SectionTitle(stringResource(R.string.profile_data_title))
                MaTextField(
                    value = state.displayName,
                    onValueChange = viewModel::onNameChange,
                    label = stringResource(R.string.field_display_name),
                    error = state.nameError?.asString()
                )
                MaTextField(
                    value = state.timezone,
                    onValueChange = viewModel::onTimezoneChange,
                    label = stringResource(R.string.field_timezone),
                    helper = stringResource(R.string.field_timezone_hint),
                    error = state.timezoneError?.asString()
                )
                // Solo el paciente lo necesita: sus cuidadores lo usan para llamarle desde la app.
                if (state.role == Role.PATIENT) {
                    MaTextField(
                        value = state.phone,
                        onValueChange = viewModel::onPhoneChange,
                        label = stringResource(R.string.field_phone),
                        helper = stringResource(R.string.field_phone_helper),
                        error = state.phoneError?.asString(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                }
                MaButton(
                    text = stringResource(R.string.action_use_device_timezone),
                    onClick = viewModel::onUseDeviceTimezone,
                    style = MaButtonStyle.Text,
                    icon = Icons.Filled.Public
                )
                state.message?.let { MaBanner(text = it.asString(), icon = Icons.Filled.CheckCircle) }
                state.error?.let { MaBanner(text = it.asString(), kind = BannerKind.Error) }
                MaButton(
                    text = stringResource(R.string.action_save_changes),
                    onClick = viewModel::onSaveClick,
                    loading = state.isSaving,
                    icon = Icons.Filled.Check,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // ---- Seguridad: bloqueo con huella o rostro ----
            MaCard {
                SwitchRow(
                    title = stringResource(R.string.biometric_lock_title),
                    subtitle = stringResource(R.string.biometric_lock_hint),
                    icon = Icons.Filled.Lock,
                    checked = state.biometricLock,
                    onCheckedChange = { enabled ->
                        val activity = context.findActivity() as? FragmentActivity ?: return@SwitchRow
                        viewModel.onBiometricLockChange(
                            enabled, ActivityBiometricHost(activity), biometricTitle, biometricSubtitle
                        )
                    }
                )
            }

            // Disponibles aunque el perfil no cargue (por ejemplo, sin conexión).
            if (state.role == Role.PATIENT) {
                MaCard(onClick = viewModel::onSyncNow) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Icon(Icons.Filled.Sync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.action_sync_now), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.sync_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            MaButton(
                text = stringResource(R.string.action_contact),
                onClick = onContact,
                style = MaButtonStyle.Secondary,
                icon = Icons.AutoMirrored.Filled.Chat,
                modifier = Modifier.fillMaxWidth()
            )
            MaButton(
                text = stringResource(R.string.action_logout),
                onClick = onLogout,
                style = MaButtonStyle.Text,
                icon = Icons.AutoMirrored.Filled.Logout,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                stringResource(R.string.profile_logout_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MaButton(
                text = stringResource(R.string.action_delete_account),
                onClick = viewModel::onDeleteClick,
                enabled = !state.isDeleting && !state.isLoading && state.loadError == null,
                style = MaButtonStyle.DangerOutline,
                icon = Icons.Filled.Delete,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (state.showBiometricEnroll) {
        ConfirmDialog(
            title = stringResource(R.string.biometric_lock_title),
            message = stringResource(R.string.biometric_none_enrolled),
            confirmText = stringResource(R.string.action_open_settings),
            icon = Icons.Filled.Fingerprint,
            danger = false,
            onConfirm = {
                viewModel.onBiometricEnrollDismiss()
                context.startActivity(biometricEnrollIntent())
            },
            onDismiss = viewModel::onBiometricEnrollDismiss
        )
    }

    if (state.showDeleteConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.profile_delete_title),
            message = stringResource(R.string.profile_delete_message),
            confirmText = stringResource(R.string.action_delete_account),
            icon = Icons.Filled.Delete,
            onConfirm = viewModel::onDeleteConfirm,
            onDismiss = viewModel::onDeleteDismiss
        )
    }
}

/** Tarjeta con iniciales, nombre, correo y el rol (Figma 2.9 / 3.3). */
@Composable
private fun ProfileHeader(name: String, email: String, role: Role?) {
    MaCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Avatar(name.ifBlank { email }, size = 64.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(name, style = MaterialTheme.typography.titleLarge)
                Text(email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (role != null) {
                    StatusChip(
                        text = stringResource(if (role == Role.PATIENT) R.string.role_patient else R.string.role_caregiver),
                        icon = if (role == Role.PATIENT) Icons.Filled.Medication else Icons.Filled.Groups,
                        colors = StatusColors(
                            MaterialTheme.colorScheme.onPrimaryContainer,
                            MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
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
