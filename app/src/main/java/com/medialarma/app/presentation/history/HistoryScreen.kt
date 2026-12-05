package com.medialarma.app.presentation.history

import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.medialarma.app.presentation.common.BannerKind
import com.medialarma.app.presentation.common.MaBanner
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaButtonStyle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.domain.model.Adherence
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.MaCard
import com.medialarma.app.presentation.common.MaTopBar
import com.medialarma.app.presentation.common.ScreenPadding
import com.medialarma.app.presentation.common.SectionTitle
import com.medialarma.app.presentation.common.StatusChip
import com.medialarma.app.presentation.common.formatShortDateTime
import com.medialarma.app.presentation.theme.MediAlarmaTheme
import kotlin.math.roundToInt

/** Figma 2.8: rango con dos opciones, cumplimiento en grande con barra y conteos, y la lista de tomas. */
@Composable
fun HistoryScreen(viewModel: HistoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refreshStats()
        onPauseOrDispose { }
    }

    // Cuando el PDF está listo se abre el menú de compartir (WhatsApp, correo, Drive...).
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.report_share_title)
    LaunchedEffect(Unit) {
        viewModel.reports.collect { uri ->
            val send = Intent(Intent.ACTION_SEND)
                .setType("application/pdf")
                .putExtra(Intent.EXTRA_STREAM, Uri.parse(uri))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(send, shareTitle))
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MaTopBar(stringResource(R.string.history_title)) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(ItemSpacing)
        ) {
            item { RangeSelector(state.range, viewModel::onRangeSelected) }

            item { StatsCard(state.adherence, state.isLoadingStats) }

            item {
                MaButton(
                    text = stringResource(R.string.action_doctor_report),
                    onClick = viewModel::onExportReport,
                    loading = state.isExportingReport,
                    style = MaButtonStyle.Secondary,
                    icon = Icons.Filled.PictureAsPdf,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (state.reportError) {
                item { MaBanner(text = stringResource(R.string.report_error), kind = BannerKind.Error) }
            }

            item { SectionTitle(stringResource(R.string.history_list_title)) }
            when {
                state.isLoadingItems -> item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
                state.items.isEmpty() -> item {
                    Text(
                        stringResource(R.string.history_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> items(state.items, key = { it.intake.id }) { HistoryRow(it) }
            }
        }
    }
}

/** Control segmentado de dos opciones; la seleccionada lleva fondo de color y palomita. */
@Composable
private fun RangeSelector(selected: HistoryRange, onSelect: (HistoryRange) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = colors.surface,
        border = BorderStroke(1.5.dp, colors.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            HistoryRange.entries.forEach { range ->
                val isSelected = range == selected
                Surface(
                    selected = isSelected,
                    onClick = { onSelect(range) },
                    shape = MaterialTheme.shapes.small,
                    color = if (isSelected) colors.primaryContainer else colors.surface,
                    contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSelected) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            stringResource(R.string.history_range_last, range.days.toInt()),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatsCard(adherence: Adherence?, isLoading: Boolean) {
    val status = MediAlarmaTheme.status
    MaCard {
        Text(stringResource(R.string.stats_title), style = MaterialTheme.typography.titleMedium)
        val percent = adherence?.percent
        when {
            isLoading && adherence == null -> CircularProgressIndicator()
            adherence == null -> Text(stringResource(R.string.stats_error), color = MaterialTheme.colorScheme.error)
            percent == null -> Text(stringResource(R.string.stats_no_data), style = MaterialTheme.typography.bodyLarge)
            else -> {
                Text(
                    stringResource(R.string.stats_percent_int, percent.roundToInt()),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                LinearProgressIndicator(
                    progress = { (percent / 100.0).toFloat() },
                    color = status.taken.content,
                    trackColor = status.neutral.container,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    modifier = Modifier.fillMaxWidth().height(12.dp)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusChip(stringResource(R.string.chip_taken_count, adherence.taken.toInt()), Icons.Filled.Check, status.taken)
                    StatusChip(stringResource(R.string.chip_skipped_count, adherence.skipped.toInt()), Icons.Filled.Close, status.neutral)
                    StatusChip(stringResource(R.string.chip_missed_count, adherence.missed.toInt()), Icons.Filled.Warning, status.missed)
                }
                // Detalle por medicamento
                adherence.byMedication.forEach { med ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                med.name ?: stringResource(R.string.medication_deleted),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                med.percent?.let { stringResource(R.string.stats_percent_int, it.roundToInt()) }
                                    ?: stringResource(R.string.value_none),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ((med.percent ?: 0.0) / 100.0).toFloat() },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = status.neutral.container,
                            strokeCap = StrokeCap.Round,
                            gapSize = 0.dp,
                            drawStopIndicator = {},
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                    }
                }
                if (adherence.calculatedOffline) {
                    Text(
                        stringResource(R.string.stats_offline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(item: HistoryItem) {
    val status = MediAlarmaTheme.status
    MaCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(
                    item.medicationName ?: stringResource(R.string.medication_deleted),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    item.intake.scheduledAt.formatShortDateTime(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            when (item.intake.status) {
                IntakeStatus.TAKEN -> StatusChip(stringResource(R.string.status_taken), Icons.Filled.Check, status.taken)
                IntakeStatus.SKIPPED -> StatusChip(stringResource(R.string.status_skipped), Icons.Filled.Close, status.neutral)
                IntakeStatus.MISSED -> StatusChip(stringResource(R.string.status_missed), Icons.Filled.Warning, status.missed)
            }
        }
    }
}
