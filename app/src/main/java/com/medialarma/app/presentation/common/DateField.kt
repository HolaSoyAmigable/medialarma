package com.medialarma.app.presentation.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.medialarma.app.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Campo de fecha: se ve como los demás campos, pero al tocarlo abre un calendario en vez de pedir que se
 * escriba la fecha. Muestra la fecha como "30/11/2026".
 *
 * @param minDate días anteriores a esta fecha no se pueden elegir (por ejemplo, "Hasta" antes de "Desde").
 * @param clearText si no es null, el calendario ofrece un botón para dejar la fecha vacía (fecha opcional).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaDateField(
    value: LocalDate?,
    onValueChange: (LocalDate?) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.date_pick_placeholder),
    dialogTitle: String = label,
    error: String? = null,
    minDate: LocalDate? = null,
    clearText: String? = null
) {
    var open by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val isError = error != null

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (isError) colors.error else colors.onSurface)
        Surface(
            onClick = { open = true },
            shape = MaterialTheme.shapes.small,
            color = colors.surface,
            border = BorderStroke(if (isError) 3.dp else 1.5.dp, if (isError) colors.error else colors.outline),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .semantics { role = Role.Button }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
                Text(
                    value?.formatNumeric() ?: placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (value == null) colors.onSurfaceVariant else colors.onSurface,
                    maxLines = 1
                )
            }
        }
        if (error != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = colors.error, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                Text(error, style = MaterialTheme.typography.bodySmall, color = colors.error)
            }
        }
    }

    if (open) {
        val minMillis = minDate?.toUtcMillis()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (value ?: minDate)?.toUtcMillis(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = minMillis == null || utcTimeMillis >= minMillis
            }
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { onValueChange(it.toUtcLocalDate()) }
                        open = false
                    },
                    enabled = state.selectedDateMillis != null
                ) { Text(stringResource(R.string.action_accept), style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = {
                Row {
                    if (clearText != null && value != null) {
                        TextButton(onClick = {
                            onValueChange(null)
                            open = false
                        }) { Text(clearText, style = MaterialTheme.typography.labelLarge, color = colors.error) }
                    }
                    TextButton(onClick = { open = false }) {
                        Text(stringResource(R.string.action_cancel), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        ) {
            DatePicker(
                state = state,
                title = {
                    Text(
                        dialogTitle,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                    )
                }
            )
        }
    }
}

// El calendario de Material trabaja con milisegundos a medianoche UTC.
private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toUtcLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
