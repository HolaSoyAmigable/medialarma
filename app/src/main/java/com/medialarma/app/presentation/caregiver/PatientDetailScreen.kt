package com.medialarma.app.presentation.caregiver

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.domain.model.Adherence
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.PatientIntake
import com.medialarma.app.presentation.common.ErrorState
import com.medialarma.app.presentation.common.LoadingState
import com.medialarma.app.presentation.common.asString
import com.medialarma.app.presentation.common.formatHm
import com.medialarma.app.presentation.common.formatShortDateTime
import kotlin.math.roundToInt

/** Se abre desde la lista o al tocar el aviso push "Toma no realizada". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientDetailScreen(
    onBack: () -> Unit,
    viewModel: PatientDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.patientName ?: stringResource(R.string.patient_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        }
    ) { padding ->
        when {
            state.isLoading -> LoadingState(Modifier.padding(padding))
            state.error != null && state.adherence == null ->
                ErrorState(state.error?.asString().orEmpty(), onRetry = viewModel::load, modifier = Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                state.adherence?.let { item { AdherenceCard(it) } }
                item { Text(stringResource(R.string.patient_detail_intakes), style = MaterialTheme.typography.titleMedium) }
                if (state.intakes.isEmpty()) {
                    item { Text(stringResource(R.string.patient_detail_no_intakes)) }
                } else {
                    items(state.intakes, key = { it.id }) { IntakeRow(it) }
                }
            }
        }
    }
}

@Composable
private fun AdherenceCard(adherence: Adherence) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.patient_detail_adherence), style = MaterialTheme.typography.titleMedium)
            Text(
                adherence.percent?.let { "${it.roundToInt()} %" } ?: stringResource(R.string.value_none),
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                stringResource(R.string.patient_detail_counts, adherence.taken, adherence.skipped, adherence.missed),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun IntakeRow(intake: PatientIntake) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp)) {
            Column(Modifier.weight(1f)) {
                Text(intake.medicationName, style = MaterialTheme.typography.titleSmall)
                Text(intake.scheduledAt.formatShortDateTime(), style = MaterialTheme.typography.bodySmall)
            }
            val (text, color) = when (intake.status) {
                IntakeStatus.TAKEN -> stringResource(
                    R.string.today_status_taken_at, (intake.takenAt ?: intake.scheduledAt).formatHm()
                ) to MaterialTheme.colorScheme.primary
                IntakeStatus.SKIPPED -> stringResource(R.string.status_skipped) to MaterialTheme.colorScheme.outline
                IntakeStatus.MISSED -> stringResource(R.string.status_missed) to MaterialTheme.colorScheme.error
            }
            Text(text, color = color, style = MaterialTheme.typography.labelLarge)
        }
    }
}
