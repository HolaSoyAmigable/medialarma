package com.medialarma.app.presentation.today

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.medialarma.app.R
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.AsNeededItem
import com.medialarma.app.domain.model.TodayItem
import com.medialarma.app.presentation.common.BannerKind
import com.medialarma.app.presentation.common.EmptyState
import com.medialarma.app.presentation.common.InstructionsLine
import com.medialarma.app.presentation.common.SectionTitle
import com.medialarma.app.presentation.common.StockChip
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.LoadingState
import com.medialarma.app.presentation.common.MaBanner
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaButtonStyle
import com.medialarma.app.presentation.common.MaCard
import com.medialarma.app.presentation.common.MaTopBar
import com.medialarma.app.presentation.common.PermissionCard
import com.medialarma.app.presentation.common.PermissionStatus
import com.medialarma.app.presentation.common.ScreenPadding
import com.medialarma.app.presentation.common.StatusChip
import com.medialarma.app.presentation.common.formatHm
import com.medialarma.app.presentation.common.formatLong
import com.medialarma.app.presentation.common.rememberPermissionState
import com.medialarma.app.presentation.theme.MediAlarmaTheme

/** Figma 2.1 (Hoy) y 2.2 (permiso de avisos y "Deshacer"). */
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
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { MaTopBar(stringResource(R.string.today_title)) }
    ) { padding ->
        if (state.isLoading) {
            LoadingState(Modifier.padding(padding))
            return@Scaffold
        }
        val resources = LocalContext.current.resources
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(ItemSpacing)
        ) {
            state.date?.let { date ->
                item {
                    Text(
                        resources.getQuantityString(
                            R.plurals.today_doses_count, state.items.size, date.formatLong(), state.items.size
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                notifications.status != PermissionStatus.GRANTED
            ) {
                item {
                    PermissionCard(
                        state = notifications,
                        rationale = stringResource(R.string.today_notifications_banner),
                        title = stringResource(R.string.today_notifications_title),
                        actionText = stringResource(R.string.action_allow_notifications),
                        icon = Icons.Filled.NotificationsActive
                    )
                }
            }
            if (!exactAlarmsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    MaBanner(
                        title = stringResource(R.string.today_exact_alarms_title),
                        text = stringResource(R.string.today_exact_alarms_banner),
                        icon = Icons.Filled.Alarm,
                        actionText = stringResource(R.string.action_open_settings),
                        onAction = {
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
                    MaBanner(
                        text = stringResource(R.string.today_shake_hint, dose.dose.medication.name, dose.dose.time.formatHm()),
                        icon = Icons.Filled.Vibration
                    )
                }
            }

            if (state.items.isEmpty() && state.asNeeded.isEmpty()) {
                item { EmptyState(stringResource(R.string.today_empty), icon = Icons.Filled.Medication) }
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

            // ---- Medicamentos "solo cuando lo necesito" ----
            if (state.asNeeded.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.today_as_needed_title), Modifier.padding(top = 8.dp)) }
                items(state.asNeeded, key = { "asNeeded|${it.medication.id}" }) { item ->
                    AsNeededCard(
                        item = item,
                        onTake = { viewModel.onTookAsNeeded(item) },
                        onUndo = { viewModel.onUndoAsNeeded(item) }
                    )
                }
            }
        }
    }
}

/**
 * Figma 2.1: hora en 32 sp, nombre y dosis; el estado siempre con icono + texto + color. Las tomas atrasadas
 * llevan borde ámbar. Tras registrar aparece "Deshacer".
 */
@Composable
private fun DoseCard(item: TodayItem, onTaken: () -> Unit, onSkipped: () -> Unit, onUndo: () -> Unit) {
    val status = MediAlarmaTheme.status
    val intake = item.intake
    val late = intake == null && item.isOverdue
    MaCard(
        border = if (late) BorderStroke(2.dp, status.late.content)
        else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(item.dose.time.formatHm(), style = MaterialTheme.typography.headlineLarge)
            Column(Modifier.weight(1f)) {
                Text(item.dose.medication.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    item.dose.medication.dosage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        InstructionsLine(item.dose.medication.instructions)
        StockChip(item.dose.medication, onlyWhenLow = true)

        if (intake == null) {
            if (late) {
                StatusChip(
                    stringResource(R.string.today_status_late, item.dose.time.formatHm()),
                    Icons.Filled.Warning,
                    status.late
                )
            } else {
                StatusChip(stringResource(R.string.status_pending), Icons.Filled.Schedule, status.neutral)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                MaButton(
                    text = stringResource(R.string.action_taken),
                    onClick = onTaken,
                    icon = Icons.Filled.Check,
                    modifier = Modifier.weight(1f)
                )
                MaButton(
                    text = stringResource(R.string.action_skip),
                    onClick = onSkipped,
                    style = MaButtonStyle.Secondary,
                    icon = Icons.Filled.Close,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            when (intake.status) {
                IntakeStatus.TAKEN -> StatusChip(
                    stringResource(
                        R.string.today_status_taken_at,
                        intake.takenAt?.formatHm() ?: item.dose.time.formatHm()
                    ),
                    Icons.Filled.Check,
                    status.taken
                )
                IntakeStatus.SKIPPED -> StatusChip(stringResource(R.string.status_skipped), Icons.Filled.Close, status.neutral)
                IntakeStatus.MISSED -> StatusChip(stringResource(R.string.status_missed), Icons.Filled.Warning, status.missed)
            }
            MaButton(
                text = stringResource(R.string.action_undo),
                onClick = onUndo,
                style = MaButtonStyle.Text,
                icon = Icons.AutoMirrored.Filled.Undo
            )
        }
    }
}

private fun exactAlarmsGranted(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

/**
 * Medicamento "solo cuando lo necesito": cuántas tomas lleva hoy, "Tomé una ahora" y "Deshacer". Al llegar
 * al máximo del día el botón se desactiva y se explica por qué.
 */
@Composable
private fun AsNeededCard(item: AsNeededItem, onTake: () -> Unit, onUndo: () -> Unit) {
    val medication = item.medication
    val status = MediAlarmaTheme.status
    MaCard(
        border = if (item.limitReached) BorderStroke(2.dp, status.late.content)
        else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Text(medication.name, style = MaterialTheme.typography.titleLarge)
            Text(
                medication.dosage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        InstructionsLine(medication.instructions)
        val max = medication.maxDailyDoses
        StatusChip(
            text = if (max != null) stringResource(R.string.today_as_needed_count_max, item.count, max)
            else stringResource(R.string.today_as_needed_count, item.count),
            icon = Icons.Filled.Check,
            colors = if (item.count > 0) status.taken else status.neutral
        )
        item.takenToday.firstOrNull()?.let { last ->
            Text(
                stringResource(R.string.today_as_needed_last, (last.takenAt ?: last.scheduledAt).formatHm()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        StockChip(medication, onlyWhenLow = true)
        if (item.limitReached) {
            MaBanner(text = stringResource(R.string.today_as_needed_limit), kind = BannerKind.Warning)
        }
        MaButton(
            text = stringResource(R.string.action_took_one),
            onClick = onTake,
            enabled = !item.limitReached,
            icon = Icons.Filled.Check,
            modifier = Modifier.fillMaxWidth()
        )
        if (item.count > 0) {
            MaButton(
                text = stringResource(R.string.action_undo),
                onClick = onUndo,
                style = MaButtonStyle.Text,
                icon = Icons.AutoMirrored.Filled.Undo
            )
        }
    }
}
