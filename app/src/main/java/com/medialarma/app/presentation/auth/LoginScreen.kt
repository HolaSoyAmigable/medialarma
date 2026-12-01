package com.medialarma.app.presentation.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.presentation.common.BannerKind
import com.medialarma.app.presentation.common.IconBadge
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.MaBanner
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaButtonStyle
import com.medialarma.app.presentation.common.MaTextField
import com.medialarma.app.presentation.common.ScreenPadding
import com.medialarma.app.presentation.common.asString

/** Figma 1.1 (inicio de sesión) y 1.2 (errores). */
@Composable
fun LoginScreen(
    onGoToRegister: () -> Unit,
    onGoToContact: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(ItemSpacing)
        ) {
            // Logo, nombre y lema
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 16.dp)
            ) {
                IconBadge(
                    Icons.Filled.Medication,
                    size = 80.dp,
                    container = MaterialTheme.colorScheme.primary,
                    content = MaterialTheme.colorScheme.onPrimary,
                    circle = true
                )
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                Text(
                    stringResource(R.string.login_tagline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(stringResource(R.string.login_subtitle), style = MaterialTheme.typography.titleLarge)

            state.error?.let { MaBanner(text = it.asString(), kind = BannerKind.Error) }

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
                error = state.passwordError?.asString(),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )

            MaButton(
                text = stringResource(R.string.action_login),
                onClick = viewModel::onLoginClick,
                loading = state.isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            MaButton(
                text = stringResource(R.string.login_go_register),
                onClick = onGoToRegister,
                style = MaButtonStyle.Text,
                modifier = Modifier.fillMaxWidth()
            )

            // Solo en debug: entra con la cuenta de pruebas para probar el resto de la app.
            if (state.canUseTester) {
                MaButton(
                    text = stringResource(R.string.action_login_tester),
                    onClick = viewModel::onTesterClick,
                    enabled = !state.isLoading,
                    style = MaButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            MaButton(
                text = stringResource(R.string.action_contact),
                onClick = onGoToContact,
                style = MaButtonStyle.Text,
                icon = Icons.AutoMirrored.Filled.Chat,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}
