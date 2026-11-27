package com.medialarma.app.presentation.history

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
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.medialarma.app.R
import com.medialarma.app.domain.model.Adherence
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.presentation.common.formatShortDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(viewModel: HistoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refreshStats()
        onPauseOrDispose { }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.history_title)) }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.range == HistoryRange.WEEK,
                        onClick = { viewModel.onRangeSelected(HistoryRange.WEEK) },
                        label = { Text(stringResource(R.string.history_range_days, HistoryRange.WEEK.days)) }
                    )
                    FilterChip(
                        selected = state.range == HistoryRange.MONTH,
                        onClick = { viewModel.onRangeSelected(HistoryRange.MONTH) },
                        label = { Text(stringResource(R.string.history_range_days, HistoryRange.MONTH.days)) }
                    )
                }
            }

            item { StatsCard(state.adherence, state.isLoadingStats) }

            item {
                Text(stringResource(R.string.history_list_title), style = MaterialTheme.typography.titleMedium)
            }
            when {
                state.isLoadingItems -> item { CircularProgressIndicator() }
                state.items.isEmpty() -> item {
                    Text(stringResource(R.string.history_empty), style = MaterialTheme.typography.bodyMedium)
                }
                else -> items(state.items, key = { it.intake.id }) { HistoryRow(it) }
            }
        }
    }
}

@Composable
private fun StatsCard(adherence: Adherence?, isLoading: Boolean) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.stats_title), style = MaterialTheme.typography.titleMedium)
            when {
                isLoading && adherence == null -> CircularProgressIndicator()
                adherence == null -> Text(stringResource(R.string.stats_error), color = MaterialTheme.colorScheme.error)
                adherence.percent == null -> Text(stringResource(R.string.stats_no_data))
                else -> {
                    Text(
                        stringResource(R.string.stats_percent, adherence.percent),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        stringResource(R.string.stats_counts, adherence.taken, adherence.skipped, adherence.missed, adherence.total),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    adherence.byMedication.forEach { med ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    med.name ?: stringResource(R.string.medication_deleted),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    med.percent?.let { stringResource(R.string.stats_percent, it) }
                                        ?: stringResource(R.string.value_none),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ((med.percent ?: 0.0) / 100.0).toFloat() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (adherence.calculatedOffline) {
                        Text(
                            stringResource(R.string.stats_offline),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(item: HistoryItem) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    item.medicationName ?: stringResource(R.string.medication_deleted),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(item.intake.scheduledAt.formatShortDateTime(), style = MaterialTheme.typography.bodySmall)
            }
            val (text, color) = when (item.intake.status) {
                IntakeStatus.TAKEN -> stringResource(R.string.status_taken) to MaterialTheme.colorScheme.primary
                IntakeStatus.SKIPPED -> stringResource(R.string.status_skipped) to MaterialTheme.colorScheme.outline
                IntakeStatus.MISSED -> stringResource(R.string.status_missed) to MaterialTheme.colorScheme.error
            }
            Text(text, color = color, style = MaterialTheme.typography.labelLarge)
        }
    }
}
