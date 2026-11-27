package com.medialarma.app.presentation.contact

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.presentation.common.asString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactScreen(
    onBack: () -> Unit,
    viewModel: ContactViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val email = stringResource(R.string.contact_email)
    val phone = stringResource(R.string.contact_phone)
    val whatsapp = stringResource(R.string.contact_whatsapp)
    val subject = stringResource(R.string.contact_email_subject)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.contact_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.contact_intro), style = MaterialTheme.typography.bodyMedium)

            OutlinedTextField(
                value = state.name,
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
                value = state.message,
                onValueChange = viewModel::onMessageChange,
                label = { Text(stringResource(R.string.field_message)) },
                isError = state.messageError != null,
                supportingText = state.messageError?.let { { Text(it.asString()) } },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            if (state.sent) Text(stringResource(R.string.contact_sent), color = MaterialTheme.colorScheme.primary)
            state.error?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error) }
            Button(onClick = viewModel::onSendClick, enabled = !state.isSending, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_send))
            }

            HorizontalDivider()
            Text(stringResource(R.string.contact_direct), style = MaterialTheme.typography.titleSmall)

            // Intents implícitos: abren la app de correo, el marcador o WhatsApp del teléfono.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = {
                    context.launch(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))
                            .putExtra(Intent.EXTRA_SUBJECT, subject)
                    )
                }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.contact_by_email)) }
                OutlinedButton(onClick = {
                    context.launch(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.contact_by_phone)) }
            }
            OutlinedButton(onClick = {
                val text = Uri.encode(context.getString(R.string.contact_whatsapp_text))
                context.launch(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$whatsapp?text=$text")))
            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.contact_by_whatsapp)) }
        }
    }
}

/** Si el teléfono no tiene una app para ese Intent (por ejemplo, ninguna de correo), se avisa en vez de fallar. */
private fun Context.launch(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.contact_no_app, Toast.LENGTH_SHORT).show()
    }
}
