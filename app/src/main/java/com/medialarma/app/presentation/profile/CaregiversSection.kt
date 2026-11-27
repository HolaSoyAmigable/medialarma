package com.medialarma.app.presentation.profile

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.presentation.common.asString
import com.medialarma.app.presentation.common.formatShortDateTime

/** Cuidadores del paciente y código de 6 caracteres para vincular a uno nuevo. */
@Composable
fun CaregiversSection(viewModel: CaregiversViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.caregivers_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.caregivers_hint), style = MaterialTheme.typography.bodySmall)

        if (!state.isLoading && state.caregivers.isEmpty()) {
            Text(stringResource(R.string.caregivers_empty), style = MaterialTheme.typography.bodyMedium)
        }
        state.caregivers.forEach { caregiver ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(caregiver.displayName, style = MaterialTheme.typography.bodyLarge)
                    Text(caregiver.email, style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = { viewModel.onRemoveClick(caregiver) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.caregivers_remove))
                }
            }
        }

        state.code?.let { code ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        code.code,
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(R.string.caregivers_code_expires, code.expiresAt.formatShortDateTime()),
                        style = MaterialTheme.typography.bodySmall
                    )
                    val shareText = stringResource(R.string.caregivers_share_text, code.code)
                    OutlinedButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
                        context.startActivity(Intent.createChooser(send, null))
                    }) { Text(stringResource(R.string.action_share)) }
                }
            }
        }

        state.error?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error) }
        Button(onClick = viewModel::onGenerateCode, enabled = !state.isGenerating, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.caregivers_generate_code))
        }
    }

    state.toRemove?.let { caregiver ->
        AlertDialog(
            onDismissRequest = viewModel::onRemoveDismiss,
            title = { Text(stringResource(R.string.caregivers_remove)) },
            text = { Text(stringResource(R.string.caregivers_remove_message, caregiver.displayName)) },
            confirmButton = { TextButton(onClick = viewModel::onRemoveConfirm) { Text(stringResource(R.string.action_delete)) } },
            dismissButton = { TextButton(onClick = viewModel::onRemoveDismiss) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}
