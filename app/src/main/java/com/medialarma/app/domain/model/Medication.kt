package com.medialarma.app.domain.model

data class Medication(
    val id: String,
    val name: String,
    val dosage: String,
    val notes: String?,
    val startDate: String,   // yyyy-MM-dd
    val endDate: String?,    // yyyy-MM-dd
    val active: Boolean,
    /** Pastillas que quedan en la caja; null = no se lleva la cuenta. */
    val stock: Int? = null,
    /** Avisar cuando queden esta cantidad o menos; null = [DEFAULT_REFILL_THRESHOLD]. */
    val refillThreshold: Int? = null,
    /** "Solo cuando lo necesito": sin horarios ni alarmas; cada toma se registra a mano. */
    val asNeeded: Boolean = false,
    /** Máximo de tomas al día (solo [asNeeded]); null = sin límite. */
    val maxDailyDoses: Int? = null,
    /** Indicaciones fijas que se muestran en la alarma y en la tarjeta. */
    val instructions: Set<Instruction> = emptySet()
) {
    /** Umbral efectivo de resurtido. */
    val effectiveRefillThreshold: Int get() = refillThreshold ?: DEFAULT_REFILL_THRESHOLD

    /** true si se lleva inventario y ya quedan pocas (o ninguna). */
    val isLowStock: Boolean get() = stock != null && stock <= effectiveRefillThreshold

    companion object {
        const val DEFAULT_REFILL_THRESHOLD = 5
        const val STOCK_MAX = 9999
        const val REFILL_THRESHOLD_MAX = 999
        const val MAX_DAILY_DOSES_MAX = 24
    }
}

/**
 * Instrucciones de la toma (mismos códigos que la API). El orden de la enumeración es el orden en que se
 * muestran y se envían.
 */
enum class Instruction {
    WITH_FOOD,
    EMPTY_STOMACH,
    BEFORE_BED,
    WITH_WATER,
    NO_DAIRY;

    companion object {
        /** "WITH_FOOD,BEFORE_BED" o una lista de la API → conjunto; ignora códigos desconocidos. */
        fun parse(codes: Iterable<String>): Set<Instruction> =
            codes.mapNotNull { code -> entries.firstOrNull { it.name == code.trim() } }.toSortedSet()

        fun parseCsv(csv: String?): Set<Instruction> = parse(csv.orEmpty().split(','))

        fun toCsv(instructions: Set<Instruction>): String = instructions.sorted().joinToString(",") { it.name }
    }
}
