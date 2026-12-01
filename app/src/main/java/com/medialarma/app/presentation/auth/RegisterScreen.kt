package com.medialarma.app.presentation.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.domain.model.Role
import com.medialarma.app.presentation.common.BannerKind
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.MaBanner
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaButtonStyle
import com.medialarma.app.presentation.common.MaTextField
import com.medialarma.app.presentation.common.MaTopBar
import com.medialarma.app.presentation.common.ScreenPadding
import com.medialarma.app.presentation.common.asString

/** Figma 1.3: el rol se elige con dos tarjetas grandes (icono, nombre y frase corta), no con una lista. */
@Composable
fun RegisterScreen(
    onGoToLogin: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MaTopBar(stringResource(R.string.register_title), onBack = onGoToLogin) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(ItemSpacing)
        ) {
            Text(stringResource(R.string.register_role_label), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                RoleCard(
                    title = stringResource(R.string.role_patient),
                    subtitle = stringResource(R.string.role_patient_short),
                    icon = Icons.Filled.Medication,
                    selected = state.role == Role.PATIENT,
                    onClick = { viewModel.onRoleChange(Role.PATIENT) },
                    modifier = Modifier.weight(1f)
                )
                RoleCard(
                    title = stringResource(R.string.role_caregiver),
                    subtitle = stringResource(R.string.role_caregiver_short),
                    icon = Icons.Filled.Groups,
                    selected = state.role == Role.CAREGIVER,
                    onClick = { viewModel.onRoleChange(Role.CAREGIVER) },
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                stringResource(if (state.role == Role.PATIENT) R.string.role_patient_hint else R.string.role_caregiver_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            MaTextField(
                value = state.displayName,
                onValueChange = viewModel::onNameChange,
                label = stringResource(R.string.field_display_name),
                error = state.nameError?.asString()
            )
            MaTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = stringResource(R.string.field_email),
                placeholder = stringResource(R.string.field_email_placeholder),
                error = state.emailError?.asString(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            MaTextField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = stringResource(R.string.field_password),
                helper = stringResource(R.string.field_password_helper),
                error = state.passwordError?.asString(),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            MaTextField(
                value = state.confirmPassword,
                onValueChange = viewModel::onConfirmChange,
                label = stringResource(R.string.field_password_confirm),
                error = state.confirmError?.asString(),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )

            state.error?.let { MaBanner(text = it.asString(), kind = BannerKind.Error) }

            MaButton(
                text = stringResource(R.string.action_register),
                onClick = viewModel::onRegisterClick,
                loading = state.isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            MaButton(
                text = stringResource(R.string.register_go_login),
                onClick = onGoToLogin,
                style = MaButtonStyle.Text,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun RoleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) colors.primaryContainer else colors.surface,
        border = BorderStroke(if (selected) 3.dp else 1.5.dp, if (selected) colors.primary else colors.outline),
        modifier = modifier.heightIn(min = 120.dp)
    ) {
        Box(Modifier.padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(28.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            if (selected) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.align(Alignment.TopEnd).size(28.dp)
                )
            }
        }
    }
}
