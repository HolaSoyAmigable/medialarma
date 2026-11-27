package com.medialarma.app.presentation.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.medialarma.app.R
import com.medialarma.app.domain.model.Role
import com.medialarma.app.presentation.common.asString

@Composable
fun RegisterScreen(
    onGoToLogin: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.register_title), style = MaterialTheme.typography.headlineMedium)

            Text(stringResource(R.string.register_role_label), style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val roles = listOf(Role.PATIENT to R.string.role_patient, Role.CAREGIVER to R.string.role_caregiver)
                roles.forEachIndexed { index, (role, label) ->
                    SegmentedButton(
                        selected = state.role == role,
                        onClick = { viewModel.onRoleChange(role) },
                        shape = SegmentedButtonDefaults.itemShape(index, roles.size)
                    ) { Text(stringResource(label)) }
                }
            }
            Text(
                stringResource(if (state.role == Role.PATIENT) R.string.role_patient_hint else R.string.role_caregiver_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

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
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = { Text(stringResource(R.string.field_email)) },
                isError = state.emailError != null,
                supportingText = state.emailError?.let { { Text(it.asString()) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = { Text(stringResource(R.string.field_password)) },
                isError = state.passwordError != null,
                supportingText = state.passwordError?.let { { Text(it.asString()) } },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.confirmPassword,
                onValueChange = viewModel::onConfirmChange,
                label = { Text(stringResource(R.string.field_password_confirm)) },
                isError = state.confirmError != null,
                supportingText = state.confirmError?.let { { Text(it.asString()) } },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            state.error?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error) }

            Button(
                onClick = viewModel::onRegisterClick,
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isLoading) CircularProgressIndicator(modifier = Modifier.padding(2.dp)) else Text(stringResource(R.string.action_register))
            }
            TextButton(onClick = onGoToLogin, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.register_go_login))
            }
        }
    }
}
