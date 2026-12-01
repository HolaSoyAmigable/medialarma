package com.medialarma.app.presentation.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.medialarma.app.presentation.common.BannerKind
import com.medialarma.app.presentation.common.IconBadge
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.MaBanner
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaButtonStyle
import com.medialarma.app.presentation.common.ScreenPadding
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

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(ItemSpacing, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconBadge(Icons.Filled.Lock, size = 120.dp, circle = true)
            Text(
                stringResource(R.string.lock_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.lock_message),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            state.error?.let { MaBanner(text = it.asString(), kind = BannerKind.Error) }
            MaButton(
                text = stringResource(R.string.action_unlock),
                onClick = { unlock() },
                loading = state.isAuthenticating,
                icon = Icons.Filled.Lock,
                modifier = Modifier.fillMaxWidth()
            )
            MaButton(
                text = stringResource(R.string.action_logout),
                onClick = onLogout,
                style = MaButtonStyle.Text
            )
        }
    }
}
