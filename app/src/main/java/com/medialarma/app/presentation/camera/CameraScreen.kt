package com.medialarma.app.presentation.camera

import android.Manifest
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.data.hardware.CameraXSession
import com.medialarma.app.presentation.common.BannerKind
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.MaBanner
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaButtonStyle
import com.medialarma.app.presentation.common.MaTopBar
import com.medialarma.app.presentation.common.PermissionState
import com.medialarma.app.presentation.common.PermissionStatus
import com.medialarma.app.presentation.common.ScreenPadding
import com.medialarma.app.presentation.common.TouchTarget
import com.medialarma.app.presentation.common.asString
import com.medialarma.app.presentation.common.rememberPermissionState

/**
 * Figma 2.6 (cámara) y 4.4 (permiso negado). El permiso se pide aquí, justo cuando se va a usar; si se niega
 * para siempre, se ofrece abrir Ajustes o guardar sin foto. La cámara se libera al salir de la pantalla.
 */
@Composable
fun CameraScreen(
    onBack: () -> Unit,
    viewModel: CameraViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permission = rememberPermissionState(Manifest.permission.CAMERA)

    // Se pide al entrar; si ya se negó para siempre no se puede pedir (queda el aviso con "Abrir ajustes").
    LaunchedEffect(Unit) {
        if (permission.status == PermissionStatus.DENIED) permission.request()
    }
    LaunchedEffect(state.done) {
        if (state.done) onBack()
    }

    if (permission.status != PermissionStatus.GRANTED) {
        PermissionDenied(permission, onBack)
        return
    }

    // Pantalla oscura: la vista previa resalta y el texto blanco conserva el contraste.
    Scaffold(
        containerColor = CameraBackground,
        contentColor = Color.White,
        topBar = {
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                Surface(color = CameraBackground, contentColor = Color.White) {
                    MaTopBarOnDark(stringResource(R.string.camera_title), onBack)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = ScreenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(ItemSpacing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center
            ) {
                CameraPreview(
                    onReady = viewModel::onPreviewReady,
                    onGone = viewModel::onPreviewGone,
                    modifier = Modifier.fillMaxSize()
                )
                FrameGuide(stringResource(R.string.camera_frame_hint))
                if (!state.isReady && state.error == null) CircularProgressIndicator(color = Color.White)
            }
            state.error?.let { MaBanner(text = it.asString(), kind = BannerKind.Error) }
            Text(
                stringResource(R.string.camera_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            CaptureButton(
                label = stringResource(if (state.isCapturing) R.string.camera_saving else R.string.action_capture),
                enabled = state.isReady && !state.isCapturing,
                onClick = viewModel::onCaptureClick
            )
        }
    }
}

private val CameraBackground = Color(0xFF161D1D)

@Composable
private fun MaTopBarOnDark(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .heightIn(min = 72.dp)
            .padding(start = 4.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(TouchTarget)) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
    }
}

/** Marco punteado donde se coloca la caja. */
@Composable
private fun FrameGuide(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.72f)
            .aspectRatio(1.3f)
            .drawBehind {
                drawRoundRect(
                    color = Color.White,
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(
                        width = 3.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18.dp.toPx(), 10.dp.toPx()))
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = Color.White, textAlign = TextAlign.Center)
    }
}

/** Disparador circular de 80 dp con su etiqueta debajo. */
@Composable
private fun CaptureButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.5f),
            border = BorderStroke(4.dp, MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.size(80.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.PhotoCamera,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
}

/** Figma 4.4: la cámara está desactivada; se explica cómo activarla y se puede seguir sin foto. */
@Composable
private fun PermissionDenied(permission: PermissionState, onBack: () -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MaTopBar(stringResource(R.string.camera_title), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = ScreenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(ItemSpacing)
        ) {
            val permanent = permission.status == PermissionStatus.PERMANENTLY_DENIED
            MaBanner(
                title = stringResource(R.string.camera_disabled_title),
                text = stringResource(if (permanent) R.string.camera_disabled_message else R.string.camera_permission_rationale),
                kind = BannerKind.Warning,
                actionText = stringResource(if (permanent) R.string.action_open_settings else R.string.action_allow),
                actionStyle = MaButtonStyle.Secondary,
                onAction = permission::request
            )
            MaButton(
                text = stringResource(R.string.action_save_without_photo),
                onClick = onBack,
                style = MaButtonStyle.Text,
                modifier = Modifier.fillMaxWidth()
            )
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
