package com.medialarma.app.presentation.schedules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.medialarma.app.R
import com.medialarma.app.presentation.common.BannerKind
import com.medialarma.app.presentation.common.EmptyState
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.LoadingState
import com.medialarma.app.presentation.common.MaBanner
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaButtonStyle
import com.medialarma.app.presentation.common.MaTopBar
import com.medialarma.app.presentation.common.ScreenPadding
import com.medialarma.app.presentation.common.asString
import com.medialarma.app.presentation.common.daysSummary
import com.medialarma.app.presentation.common.formatHm
import java.time.DayOfWeek

/** Figma 2.7. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: ScheduleFormViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            MaTopBar(
                title = stringResource(if (state.isEditing) R.string.schedule_edit_title else R.string.schedule_new_title),
                onBack = onBack
            )
        }
    ) { padding ->
        when {
            state.isLoading -> LoadingState(Modifier.padding(padding))
            state.notFound -> EmptyState(stringResource(R.string.schedule_not_found), Modifier.padding(padding))
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(ItemSpacing)
            ) {
                Text(stringResource(R.string.schedule_time_question), style = MaterialTheme.typography.titleMedium)
                // La hora se muestra en grande dentro de un área tocable amplia.
                Surface(
                    onClick = { showTimePicker = true },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 20.dp)
                    ) {
                        Text(state.time.formatHm(), style = MaterialTheme.typography.displayMedium)
                        Text(stringResource(R.string.schedule_time_tap), style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Text(stringResource(R.string.schedule_days_question), style = MaterialTheme.typography.titleMedium)
                val dayNames = stringArrayResource(R.array.days_short)
                // Siete círculos de hasta 48 dp que se reparten el ancho (también caben en teléfonos angostos).
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    DayOfWeek.entries.forEach { day ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            DayCircle(
                                label = dayNames[day.value - 1],
                                selected = day in state.days,
                                onClick = { viewModel.onToggleDay(day) },
                                modifier = Modifier.widthIn(max = 48.dp).fillMaxWidth().aspectRatio(1f)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    MaButton(
                        text = stringResource(R.string.days_every_day),
                        onClick = viewModel::onAllDays,
                        style = MaButtonStyle.Tonal,
                        modifier = Modifier.weight(1f)
                    )
                    MaButton(
                        text = stringResource(R.string.days_weekdays_short),
                        onClick = viewModel::onWeekdays,
                        style = MaButtonStyle.Tonal,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (state.days.isNotEmpty()) {
                    Text(
                        stringResource(R.string.schedule_selected, daysSummary(state.days)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                state.daysError?.let { MaBanner(text = it.asString(), kind = BannerKind.Error) }
                state.error?.let { MaBanner(text = it.asString(), kind = BannerKind.Error) }

                MaButton(
                    text = stringResource(R.string.action_save_schedule),
                    onClick = viewModel::onSaveClick,
                    loading = state.isSaving,
                    icon = Icons.Filled.Check,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = state.time.hour,
            initialMinute = state.time.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onTimeSelected(pickerState.hour, pickerState.minute)
                    showTimePicker = false
                }) { Text(stringResource(R.string.action_accept)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            },
            text = { TimePicker(state = pickerState) }
        )
    }
}

/** Día de la semana: círculo con la inicial; seleccionado en color sólido. */
@Composable
private fun DayCircle(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.primary else colors.surface,
        contentColor = if (selected) colors.onPrimary else colors.onSurface,
        border = if (selected) null else BorderStroke(1.5.dp, colors.outline),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}
