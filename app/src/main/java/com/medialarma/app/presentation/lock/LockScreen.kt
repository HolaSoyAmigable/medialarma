package com.medialarma.app.presentation.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.data.hardware.ActivityBiometricHost
import com.medialarma.app.presentation.common.asString
import com.medialarma.app.presentation.common.findActivity

/** Se muestra antes que la app cuando el usuario activó "Bloqueo con huella o rostro" en Perfil. */
@Composable
fun LockScreen(
    onUnlocked: () -> Unit,
    onLogout: () -> Unit,
    viewModel: LockViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val title = stringResource(R.string.biometric_prompt_title)
    val subtitle = stringResource(R.string.biometric_prompt_unlock_subtitle)
    val unlock = {
        (context.findActivity() as? FragmentActivity)?.let {
            viewModel.onUnlockClick(ActivityBiometricHost(it), title, subtitle)
        }
    }

    LaunchedEffect(Unit) { unlock() } // el diálogo aparece solo al abrir
    LaunchedEffect(state.unlocked) { if (state.unlocked) onUnlocked() }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(64.dp))
            Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.lock_message), textAlign = TextAlign.Center)
            state.error?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
            Button(onClick = { unlock() }, enabled = !state.isAuthenticating, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_unlock))
            }
            TextButton(onClick = onLogout) { Text(stringResource(R.string.action_logout)) }
        }
    }
}
