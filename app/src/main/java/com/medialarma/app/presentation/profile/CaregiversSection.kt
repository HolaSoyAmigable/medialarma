package com.medialarma.app.presentation.profile

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.presentation.common.BannerKind
import com.medialarma.app.presentation.common.ConfirmDialog
import com.medialarma.app.presentation.common.MaBanner
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaButtonStyle
import com.medialarma.app.presentation.common.MaCard
import com.medialarma.app.presentation.common.SectionTitle
import com.medialarma.app.presentation.common.TouchTarget
import com.medialarma.app.presentation.common.asString
import com.medialarma.app.presentation.common.formatShortDateTime
import java.time.Instant

/** Figma 2.9: cuidadores del paciente y código de 6 caracteres para vincular a uno nuevo. */
@Composable
fun CaregiversSection(viewModel: CaregiversViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.caregivers_title))
        Text(
            stringResource(R.string.caregivers_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!state.isLoading && state.caregivers.isEmpty()) {
            Text(stringResource(R.string.caregivers_empty), style = MaterialTheme.typography.bodyLarge)
        }
        state.caregivers.forEach { caregiver ->
            MaCard(contentPadding = PaddingValues(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text(caregiver.displayName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            caregiver.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewModel.onRemoveClick(caregiver) }, modifier = Modifier.size(TouchTarget)) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.caregivers_remove),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        val code = state.code
        if (code != null) {
            // Código grande y espaciado para dictarlo o copiarlo sin errores.
            MaCard(containerColor = MaterialTheme.colorScheme.primaryContainer, border = null) {
                Text(stringResource(R.string.caregivers_code_title), style = MaterialTheme.typography.labelMedium)
                Text(
                    code.code.chunked(3).joinToString(" "),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp, letterSpacing = 4.sp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    stringResource(R.string.caregivers_code_expires, code.expiresAt.formatShortDateTime()),
                    style = MaterialTheme.typography.bodyMedium
                )
                val shareText = stringResource(R.string.caregivers_share_text, code.code)
                MaButton(
                    text = stringResource(R.string.action_share_code),
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
                        context.startActivity(Intent.createChooser(send, null))
                    },
                    style = MaButtonStyle.Secondary,
                    icon = Icons.Filled.Link,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (code == null || code.expiresAt.isBefore(Instant.now())) {
            MaButton(
                text = stringResource(R.string.caregivers_generate_code),
                onClick = viewModel::onGenerateCode,
                loading = state.isGenerating,
                style = MaButtonStyle.Tonal,
                icon = Icons.Filled.Key,
                modifier = Modifier.fillMaxWidth()
            )
        }

        state.error?.let { MaBanner(text = it.asString(), kind = BannerKind.Error) }
    }

    state.toRemove?.let { caregiver ->
        ConfirmDialog(
            title = stringResource(R.string.caregivers_remove),
            message = stringResource(R.string.caregivers_remove_message, caregiver.displayName),
            confirmText = stringResource(R.string.action_confirm_delete),
            icon = Icons.Filled.Delete,
            onConfirm = viewModel::onRemoveConfirm,
            onDismiss = viewModel::onRemoveDismiss
        )
    }
}
