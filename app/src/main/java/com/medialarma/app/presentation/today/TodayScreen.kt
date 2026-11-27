package com.medialarma.app.presentation.today

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.medialarma.app.R
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.TodayItem
import com.medialarma.app.presentation.common.PermissionCard
import com.medialarma.app.presentation.common.PermissionStatus
import com.medialarma.app.presentation.common.rememberPermissionState
import com.medialarma.app.presentation.common.EmptyState
import com.medialarma.app.presentation.common.LoadingState
import com.medialarma.app.presentation.common.formatHm
import com.medialarma.app.presentation.common.formatLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(viewModel: TodayViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbar = remember { SnackbarHostState() }

    // Las notificaciones se piden aquí, donde se ve para qué sirven (los recordatorios de las tomas).
    val notifications = rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)
    var exactAlarmsAllowed by remember { mutableStateOf(exactAlarmsGranted(context)) }

    // Al volver (por ejemplo, desde Ajustes) se revisan los permisos y se recalculan las tomas atrasadas.
    LifecycleResumeEffect(Unit) {
        exactAlarmsAllowed = exactAlarmsGranted(context)
        viewModel.refresh()
        onPauseOrDispose { }
    }

    // Acelerómetro: solo escucha con la pantalla visible y en primer plano; al pausar se libera el sensor.
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.listenForShakes() }
    }
    val shakeMessage = stringResource(R.string.today_shake_confirmed)
    val undoLabel = stringResource(R.string.action_undo)
    LaunchedEffect(Unit) {
        viewModel.shakeConfirmations.collect { confirmation ->
            val result = snackbar.showSnackbar(
                message = shakeMessage.format(confirmation.item.dose.medication.name),
                actionLabel = undoLabel,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.onUndoShake(confirmation)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.today_title))
                        state.date?.let {
                            Text(it.formatLong(), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            LoadingState(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                notifications.status != PermissionStatus.GRANTED
            ) {
                item { PermissionCard(notifications, stringResource(R.string.today_notifications_banner)) }
            }
            if (!exactAlarmsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    PermissionBanner(
                        text = stringResource(R.string.today_exact_alarms_banner),
                        action = stringResource(R.string.action_open_settings),
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                    .setData(Uri.parse("package:${context.packageName}"))
                            )
                        }
                    )
                }
            }

            state.doseToConfirm?.let { dose ->
                item {
                    ShakeHint(
                        stringResource(R.string.today_shake_hint, dose.dose.medication.name, dose.dose.time.formatHm())
                    )
                }
            }

            if (state.items.isEmpty()) {
                item { EmptyState(stringResource(R.string.today_empty)) }
            } else {
                items(state.items, key = { "${it.dose.medication.id}|${it.dose.scheduledAt}" }) { item ->
                    DoseCard(
                        item = item,
                        onTaken = { viewModel.onTaken(item) },
                        onSkipped = { viewModel.onSkipped(item) },
                        onUndo = { viewModel.onUndo(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DoseCard(item: TodayItem, onTaken: () -> Unit, onSkipped: () -> Unit, onUndo: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    item.dose.time.formatHm(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Column(Modifier.weight(1f)) {
                    Text(item.dose.medication.name, style = MaterialTheme.typography.titleMedium)
                    Text(item.dose.medication.dosage, style = MaterialTheme.typography.bodyMedium)
                }
            }

            val intake = item.intake
            if (intake == null) {
                if (item.isOverdue) {
                    Text(
                        stringResource(R.string.today_overdue),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onTaken, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.action_taken))
                    }
                    OutlinedButton(onClick = onSkipped, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.action_skip))
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val (text, color) = when (intake.status) {
                        IntakeStatus.TAKEN -> stringResource(
                            R.string.today_status_taken_at,
                            intake.takenAt?.formatHm() ?: item.dose.time.formatHm()
                        ) to MaterialTheme.colorScheme.primary
                        IntakeStatus.SKIPPED -> stringResource(R.string.status_skipped) to MaterialTheme.colorScheme.outline
                        IntakeStatus.MISSED -> stringResource(R.string.status_missed) to MaterialTheme.colorScheme.error
                    }
                    Text(text, color = color, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = onUndo) { Text(stringResource(R.string.action_undo)) }
                }
            }
        }
    }
}

@Composable
private fun ShakeHint(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun PermissionBanner(text: String, action: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onClick) { Text(action) }
        }
    }
}

private fun exactAlarmsGranted(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
