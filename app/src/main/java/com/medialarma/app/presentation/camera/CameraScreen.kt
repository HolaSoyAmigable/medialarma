package com.medialarma.app.presentation.camera

import android.Manifest
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.data.hardware.CameraXSession
import com.medialarma.app.presentation.common.PermissionCard
import com.medialarma.app.presentation.common.PermissionStatus
import com.medialarma.app.presentation.common.asString
import com.medialarma.app.presentation.common.rememberPermissionState

/**
 * Cámara para la foto del medicamento. El permiso se pide aquí, justo cuando se va a usar; si se niega para
 * siempre, se ofrece abrir Ajustes. La cámara se libera al salir de la pantalla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    onBack: () -> Unit,
    viewModel: CameraViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permission = rememberPermissionState(Manifest.permission.CAMERA)

    // Se pide al entrar; si ya se negó para siempre no se puede pedir (queda la tarjeta con "Abrir ajustes").
    LaunchedEffect(Unit) {
        if (permission.status == PermissionStatus.DENIED) permission.request()
    }
    LaunchedEffect(state.done) {
        if (state.done) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.camera_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (permission.status != PermissionStatus.GRANTED) {
                PermissionCard(permission, stringResource(R.string.camera_permission_rationale))
                return@Column
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CameraPreview(
                    onReady = viewModel::onPreviewReady,
                    onGone = viewModel::onPreviewGone,
                    modifier = Modifier.fillMaxSize()
                )
                if (!state.isReady && state.error == null) CircularProgressIndicator()
            }
            state.error?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error) }
            Text(stringResource(R.string.camera_hint), style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = viewModel::onCaptureClick,
                enabled = state.isReady && !state.isCapturing,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(if (state.isCapturing) R.string.camera_saving else R.string.action_capture))
            }
        }
    }
}

@Composable
private fun CameraPreview(
    onReady: (CameraXSession) -> Unit,
    onGone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

    AndroidView(factory = { previewView }, modifier = modifier)

    DisposableEffect(lifecycleOwner) {
        onReady(CameraXSession(lifecycleOwner, previewView))
        onDispose { onGone() }
    }
}
