package com.medialarma.app.presentation.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.medialarma.app.R

enum class PermissionStatus {
    GRANTED,

    /** No concedido; se puede pedir (mostrando antes para qué sirve). */
    DENIED,

    /** El usuario lo negó para siempre: Android ya no muestra el diálogo, solo se puede activar en Ajustes. */
    PERMANENTLY_DENIED
}

/**
 * Permiso en tiempo de ejecución. Android no dice directamente si un permiso quedó negado "para siempre":
 * se deduce de que ya se pidió antes y el sistema ya no sugiere explicar el motivo.
 */
@Stable
class PermissionState internal constructor(
    val permission: String,
    private val context: Context,
    private val launch: () -> Unit
) {
    var status by mutableStateOf(compute())
        private set

    /** Pide el permiso; si está negado para siempre, abre los ajustes de la app. */
    fun request() {
        if (status == PermissionStatus.PERMANENTLY_DENIED) openAppSettings(context) else {
            markAsked()
            launch()
        }
    }

    internal fun refresh() {
        status = compute()
    }

    private fun compute(): PermissionStatus {
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            return PermissionStatus.GRANTED
        }
        val activity = context.findActivity()
        val rationale = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        return if (wasAsked() && !rationale) PermissionStatus.PERMANENTLY_DENIED else PermissionStatus.DENIED
    }

    private val prefs get() = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun wasAsked() = prefs.getBoolean(permission, false)
    private fun markAsked() = prefs.edit().putBoolean(permission, true).apply()

    private companion object {
        const val PREFS = "permissions_asked"
    }
}

/** [onResult] recibe true si se concedió. El estado se vuelve a revisar al regresar (por ejemplo, de Ajustes). */
@Composable
fun rememberPermissionState(permission: String, onResult: (Boolean) -> Unit = {}): PermissionState {
    val context = LocalContext.current
    val holder = remember(permission) { arrayOfNulls<PermissionState>(1) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        holder[0]?.refresh()
        onResult(granted)
    }
    val state = remember(permission) {
        PermissionState(permission, context) { launcher.launch(permission) }.also { holder[0] = it }
    }
    LifecycleResumeEffect(state) {
        state.refresh()
        onPauseOrDispose { }
    }
    return state
}

/**
 * Aviso que explica para qué es el permiso (Figma 2.2 / 3.1) o, si se negó para siempre, lleva a Ajustes
 * (Figma 4.4).
 */
@Composable
fun PermissionCard(
    state: PermissionState,
    rationale: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    actionText: String? = null,
    icon: ImageVector? = null
) {
    if (state.status == PermissionStatus.GRANTED) return
    val permanent = state.status == PermissionStatus.PERMANENTLY_DENIED
    MaBanner(
        text = if (permanent) stringResource(R.string.permission_permanently_denied) else rationale,
        title = title,
        icon = icon,
        kind = if (permanent) BannerKind.Warning else BannerKind.Info,
        actionText = if (permanent) stringResource(R.string.action_open_settings)
        else actionText ?: stringResource(R.string.action_allow),
        actionStyle = if (permanent) MaButtonStyle.Secondary else MaButtonStyle.Primary,
        onAction = state::request,
        modifier = modifier
    )
}

fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
