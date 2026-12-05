package com.medialarma.app.common

import android.content.Context
import androidx.annotation.StringRes
import com.medialarma.app.R
import com.medialarma.app.domain.model.Instruction

/** Texto de cada instrucción. Lo usan la notificación de la alarma, las pantallas y el reporte PDF. */
@StringRes
fun Instruction.labelRes(): Int = when (this) {
    Instruction.WITH_FOOD -> R.string.instruction_with_food
    Instruction.EMPTY_STOMACH -> R.string.instruction_empty_stomach
    Instruction.BEFORE_BED -> R.string.instruction_before_bed
    Instruction.WITH_WATER -> R.string.instruction_with_water
    Instruction.NO_DAIRY -> R.string.instruction_no_dairy
}

/** "Con alimentos · Antes de dormir"; vacío si no hay instrucciones. */
fun Set<Instruction>.toLabel(context: Context): String =
    sorted().joinToString(" · ") { context.getString(it.labelRes()) }
