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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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

/** Tarjeta que explica para qué es el permiso, o que lleva a Ajustes si se negó para siempre. */
@Composable
fun PermissionCard(state: PermissionState, rationale: String, modifier: Modifier = Modifier) {
    if (state.status == PermissionStatus.GRANTED) return
    val permanent = state.status == PermissionStatus.PERMANENTLY_DENIED
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(rationale, style = MaterialTheme.typography.bodyMedium)
            if (permanent) {
                Text(stringResource(R.string.permission_permanently_denied), style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = state::request) {
                Text(stringResource(if (permanent) R.string.action_open_settings else R.string.action_allow))
            }
        }
    }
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
