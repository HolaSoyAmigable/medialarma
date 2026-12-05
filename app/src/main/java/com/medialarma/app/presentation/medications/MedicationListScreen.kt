package com.medialarma.app.presentation.medications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.presentation.common.EmptyState
import com.medialarma.app.presentation.common.IconBadge
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.LoadingState
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaCard
import com.medialarma.app.presentation.common.MaTopBar
import com.medialarma.app.presentation.common.ScreenPadding
import com.medialarma.app.presentation.common.StatusChip
import com.medialarma.app.presentation.common.StockChip
import com.medialarma.app.presentation.theme.MediAlarmaTheme

/**
 * Figma 2.3: "Agregar medicamento" arriba y con texto (no un botón flotante solo con icono); cada fila es
 * tocable completa.
 */
@Composable
fun MedicationListScreen(
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    viewModel: MedicationListViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MaTopBar(stringResource(R.string.medications_title)) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            MaButton(
                text = stringResource(R.string.action_add_medication),
                onClick = onAdd,
                icon = Icons.Filled.Add,
                modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)
            )
            when (val s = state) {
                MedicationListUiState.Loading -> LoadingState()

                is MedicationListUiState.Success -> if (s.medications.isEmpty()) {
                    EmptyState(stringResource(R.string.medications_empty), icon = Icons.Filled.Medication)
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(ScreenPadding),
                        verticalArrangement = Arrangement.spacedBy(ItemSpacing)
                    ) {
                        items(s.medications, key = { it.id }) { medication ->
                            MedicationCard(medication, onClick = { onOpen(medication.id) })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MedicationCard(medication: Medication, onClick: () -> Unit) {
    MaCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            IconBadge(Icons.Filled.Medication, size = 56.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(medication.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    medication.dosage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Etiquetas: inactivo, "según necesidad" y quedan pocas pastillas.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    if (!medication.active) {
                        StatusChip(
                            stringResource(R.string.medication_inactive),
                            Icons.Filled.PauseCircle,
                            MediAlarmaTheme.status.neutral
                        )
                    }
                    if (medication.asNeeded) {
                        StatusChip(
                            stringResource(R.string.medication_as_needed_chip),
                            Icons.Filled.TouchApp,
                            MediAlarmaTheme.status.neutral
                        )
                    }
                    StockChip(medication, onlyWhenLow = true)
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
