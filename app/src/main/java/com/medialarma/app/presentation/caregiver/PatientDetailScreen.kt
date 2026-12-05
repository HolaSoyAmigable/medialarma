package com.medialarma.app.presentation.caregiver

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.filled.Call
import androidx.compose.ui.platform.LocalContext
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaButtonStyle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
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
import com.medialarma.app.presentation.common.BannerKind
import com.medialarma.app.presentation.common.ErrorState
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.LoadingState
import com.medialarma.app.presentation.common.MaBanner
import com.medialarma.app.presentation.common.MaCard
import com.medialarma.app.presentation.common.MaTopBar
import com.medialarma.app.presentation.common.ScreenPadding
import com.medialarma.app.presentation.common.SectionTitle
import com.medialarma.app.presentation.common.StatusChip
import com.medialarma.app.presentation.common.asString
import com.medialarma.app.presentation.common.formatHm
import com.medialarma.app.presentation.common.formatShortDateTime
import com.medialarma.app.presentation.theme.MediAlarmaTheme
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/** Figma 3.2. Se abre desde la lista o al tocar el aviso push "Toma no realizada". */
@Composable
fun PatientDetailScreen(
    onBack: () -> Unit,
    viewModel: PatientDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }

    // La toma omitida u olvidada más reciente de hoy se destaca arriba, como en el aviso push.
    val todayAlert = remember(state.intakes) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        state.intakes
            .filter { it.status != IntakeStatus.TAKEN && it.scheduledAt.atZone(zone).toLocalDate() == today }
            .maxByOrNull { it.scheduledAt }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            MaTopBar(state.patientName ?: stringResource(R.string.patient_detail_title), onBack = onBack)
        }
    ) { padding ->
        when {
            state.isLoading -> LoadingState(Modifier.padding(padding))
            state.error != null && state.adherence == null ->
                ErrorState(state.error?.asString().orEmpty(), onRetry = viewModel::load, modifier = Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(ItemSpacing)
            ) {
                todayAlert?.let { intake ->
                    item {
                        MaBanner(
                            title = stringResource(
                                if (intake.status == IntakeStatus.MISSED) R.string.patient_alert_missed
                                else R.string.patient_alert_skipped,
                                intake.medicationName,
                                intake.scheduledAt.formatHm()
                            ),
                            text = stringResource(R.string.patient_alert_hint),
                            kind = BannerKind.Error
                        )
                    }
                }
                // Llamar al paciente (abre el marcador; el número sale de su perfil).
                state.patientPhone?.let { phone ->
                    item {
                        MaButton(
                            text = stringResource(R.string.action_call_named, state.patientName ?: phone),
                            onClick = { context.dial(phone) },
                            style = if (todayAlert != null) MaButtonStyle.Primary else MaButtonStyle.Tonal,
                            icon = Icons.Filled.Call,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                state.adherence?.let { item { AdherenceCard(it) } }
                item { SectionTitle(stringResource(R.string.patient_detail_intakes)) }
                if (state.intakes.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.patient_detail_no_intakes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(state.intakes, key = { it.id }) { IntakeRow(it) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdherenceCard(adherence: Adherence) {
    val status = MediAlarmaTheme.status
    MaCard {
        Text(stringResource(R.string.patient_detail_adherence), style = MaterialTheme.typography.titleMedium)
        Text(
            adherence.percent?.let { stringResource(R.string.stats_percent_int, it.roundToInt()) }
                ?: stringResource(R.string.value_none),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusChip(stringResource(R.string.chip_taken_count, adherence.taken.toInt()), Icons.Filled.Check, status.taken)
            StatusChip(stringResource(R.string.chip_skipped_count, adherence.skipped.toInt()), Icons.Filled.Close, status.neutral)
            StatusChip(stringResource(R.string.chip_missed_count, adherence.missed.toInt()), Icons.Filled.Warning, status.missed)
        }
    }
}

@Composable
private fun IntakeRow(intake: PatientIntake) {
    val status = MediAlarmaTheme.status
    MaCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(intake.medicationName, style = MaterialTheme.typography.titleMedium)
                Text(
                    intake.scheduledAt.formatShortDateTime(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            when (intake.status) {
                IntakeStatus.TAKEN -> StatusChip(
                    stringResource(R.string.status_taken_at, (intake.takenAt ?: intake.scheduledAt).formatHm()),
                    Icons.Filled.Check,
                    status.taken
                )
                IntakeStatus.SKIPPED -> StatusChip(stringResource(R.string.status_skipped), Icons.Filled.Close, status.neutral)
                IntakeStatus.MISSED -> StatusChip(stringResource(R.string.status_missed), Icons.Filled.Warning, status.missed)
            }
        }
    }
}

/** Abre el marcador con el número escrito (no llama solo y no necesita permiso de llamadas). */
private fun Context.dial(phone: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}"))
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Tableta sin teléfono: no hay marcador.
        Toast.makeText(this, phone, Toast.LENGTH_LONG).show()
    }
}
