package com.medialarma.app.presentation.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.medialarma.app.R
import com.medialarma.app.common.labelRes
import com.medialarma.app.common.toLabel
import com.medialarma.app.domain.model.Instruction
import com.medialarma.app.domain.model.Medication
import com.medialarma.app.presentation.theme.MediAlarmaTheme

/** Opciones fijas de "¿Cómo se toma?": chips grandes (48 dp) que se marcan con palomita. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InstructionChips(selected: Set<Instruction>, onToggle: (Instruction) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Instruction.entries.forEach { instruction ->
            val isSelected = instruction in selected
            Surface(
                selected = isSelected,
                onClick = { onToggle(instruction) },
                shape = MaterialTheme.shapes.small,
                color = if (isSelected) colors.primaryContainer else colors.surface,
                contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                border = BorderStroke(if (isSelected) 2.dp else 1.5.dp, if (isSelected) colors.primary else colors.outline),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    if (isSelected) Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(stringResource(instruction.labelRes()), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

/** Línea con las instrucciones ("Con alimentos · Antes de dormir"); no dibuja nada si no hay. */
@Composable
fun InstructionsLine(instructions: Set<Instruction>, modifier: Modifier = Modifier) {
    if (instructions.isEmpty()) return
    val text = instructions.toLabel(LocalContext.current)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * Inventario como etiqueta: ámbar con advertencia si quedan pocas (o roja si se terminó); neutra si hay
 * suficientes. No dibuja nada si el medicamento no lleva inventario.
 */
@Composable
fun StockChip(medication: Medication, modifier: Modifier = Modifier, onlyWhenLow: Boolean = false) {
    val stock = medication.stock ?: return
    if (onlyWhenLow && !medication.isLowStock) return
    val status = MediAlarmaTheme.status
    val text = if (stock == 0) stringResource(R.string.stock_empty) else pluralStringResource(R.plurals.stock_left, stock, stock)
    when {
        stock == 0 -> StatusChip(text, Icons.Filled.Warning, status.missed, modifier)
        medication.isLowStock -> StatusChip(text, Icons.Filled.Warning, status.late, modifier)
        else -> StatusChip(text, Icons.Filled.Inventory2, status.neutral, modifier)
    }
}
