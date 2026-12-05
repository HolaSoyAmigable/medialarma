package com.medialarma.app.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Estado de cada fila frente a la API. Los cambios hechos en el teléfono quedan "pendientes" hasta que
 * SyncManager los envía; mientras tanto, la sincronización no los sobrescribe con datos del servidor.
 * Los valores se repiten en las consultas de los DAO: si cambias uno, cámbialo también allí.
 */
object SyncState {
    const val SYNCED = "SYNCED"
    const val PENDING_CREATE = "PENDING_CREATE"
    const val PENDING_UPDATE = "PENDING_UPDATE"
    const val PENDING_DELETE = "PENDING_DELETE"

    /** Estado para un cambio local sobre una fila que puede o no existir ya en la API. */
    fun afterLocalEdit(current: String?): String = when (current) {
        null, PENDING_CREATE -> PENDING_CREATE
        else -> PENDING_UPDATE
    }
}

@Entity(tableName = "medications")
data class MedicationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val dosage: String,
    val notes: String?,
    val startDate: String,
    val endDate: String?,
    val active: Boolean,
    val syncState: String,
    /** Fecha (texto ISO de la API) de la foto que tiene el servidor; null si no tiene. Agregado en la versión 2. */
    val photoUpdatedAt: String? = null,
    // Versión 3: inventario, "según necesidad" e instrucciones.
    val stock: Int? = null,
    val refillThreshold: Int? = null,
    val asNeeded: Boolean = false,
    val maxDailyDoses: Int? = null,
    /** Códigos separados por coma, por ejemplo "WITH_FOOD,BEFORE_BED". */
    val instructions: String = ""
)

@Entity(tableName = "schedules", indices = [Index("medicationId")])
data class ScheduleEntity(
    @PrimaryKey val id: String,
    val medicationId: String,
    /** HH:mm */
    val timeOfDay: String,
    /** Días ISO separados por coma, por ejemplo "1,3,5". */
    val daysOfWeek: String,
    val syncState: String
)

@Entity(tableName = "intakes", indices = [Index(value = ["medicationId", "scheduledAt"]), Index("scheduledAt")])
data class IntakeEntity(
    @PrimaryKey val id: String,
    val medicationId: String,
    val scheduleId: String?,
    /** Milisegundos desde 1970 (UTC): así las comparaciones de rango no dependen del formato del texto. */
    val scheduledAt: Long,
    val status: String,
    val takenAt: Long?,
    val syncState: String
)

/** Datos sueltos de la app: última sincronización de cada recurso y dueño de los datos locales. */
@Entity(tableName = "app_meta")
data class MetaEntity(
    @PrimaryKey val key: String,
    val value: String
)
