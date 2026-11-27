package com.medialarma.app.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicationDao {
    @Query("SELECT * FROM medications WHERE syncState != 'PENDING_DELETE' ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications WHERE id = :id AND syncState != 'PENDING_DELETE'")
    fun observeById(id: String): Flow<MedicationEntity?>

    @Query("SELECT * FROM medications WHERE syncState != 'PENDING_DELETE'")
    suspend fun getAll(): List<MedicationEntity>

    /** Incluye las filas marcadas para borrar. */
    @Query("SELECT * FROM medications WHERE id = :id")
    suspend fun getById(id: String): MedicationEntity?

    @Query("SELECT * FROM medications WHERE syncState != 'SYNCED'")
    suspend fun getPending(): List<MedicationEntity>

    @Upsert
    suspend fun upsert(entity: MedicationEntity)

    @Query("DELETE FROM medications WHERE id = :id")
    suspend fun deleteById(id: String)

    /** Marca como sincronizada solo si nadie la cambió mientras se enviaba. */
    @Query("UPDATE medications SET syncState = 'SYNCED' WHERE id = :id AND syncState = :expected")
    suspend fun markSynced(id: String, expected: String): Int

    @Query("UPDATE medications SET photoUpdatedAt = :photoUpdatedAt WHERE id = :id")
    suspend fun setPhotoUpdatedAt(id: String, photoUpdatedAt: String?)

    @Query("DELETE FROM medications")
    suspend fun clear()
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules WHERE syncState != 'PENDING_DELETE'")
    fun observeAll(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE medicationId = :medicationId AND syncState != 'PENDING_DELETE' ORDER BY timeOfDay")
    fun observeByMedication(medicationId: String): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE syncState != 'PENDING_DELETE'")
    suspend fun getAll(): List<ScheduleEntity>

    @Query("SELECT * FROM schedules WHERE id = :id")
    suspend fun getById(id: String): ScheduleEntity?

    @Query("SELECT COUNT(*) FROM schedules WHERE medicationId = :medicationId AND syncState != 'PENDING_DELETE'")
    suspend fun countByMedication(medicationId: String): Int

    @Query("SELECT * FROM schedules WHERE syncState != 'SYNCED'")
    suspend fun getPending(): List<ScheduleEntity>

    @Upsert
    suspend fun upsert(entity: ScheduleEntity)

    @Query("DELETE FROM schedules WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM schedules WHERE medicationId = :medicationId")
    suspend fun deleteByMedication(medicationId: String)

    @Query("UPDATE schedules SET syncState = 'SYNCED' WHERE id = :id AND syncState = :expected")
    suspend fun markSynced(id: String, expected: String): Int

    @Query("DELETE FROM schedules")
    suspend fun clear()
}

@Dao
interface IntakeDao {
    @Query(
        "SELECT * FROM intakes WHERE scheduledAt >= :from AND scheduledAt < :to " +
            "AND syncState != 'PENDING_DELETE' ORDER BY scheduledAt DESC"
    )
    fun observeBetween(from: Long, to: Long): Flow<List<IntakeEntity>>

    @Query(
        "SELECT * FROM intakes WHERE scheduledAt >= :from AND scheduledAt < :to " +
            "AND syncState != 'PENDING_DELETE' ORDER BY scheduledAt DESC"
    )
    suspend fun getBetween(from: Long, to: Long): List<IntakeEntity>

    /** Incluye las marcadas para borrar, para reutilizar la fila si el usuario vuelve a registrar esa toma. */
    @Query("SELECT * FROM intakes WHERE medicationId = :medicationId AND scheduledAt = :scheduledAt LIMIT 1")
    suspend fun findBySlot(medicationId: String, scheduledAt: Long): IntakeEntity?

    @Query("SELECT * FROM intakes WHERE id = :id")
    suspend fun getById(id: String): IntakeEntity?

    @Query("SELECT * FROM intakes WHERE syncState != 'SYNCED'")
    suspend fun getPending(): List<IntakeEntity>

    @Query("SELECT COUNT(*) FROM intakes WHERE syncState != 'SYNCED'")
    suspend fun countPending(): Int

    @Upsert
    suspend fun upsert(entity: IntakeEntity)

    @Query("DELETE FROM intakes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE intakes SET syncState = 'SYNCED' WHERE id = :id AND syncState = :expected")
    suspend fun markSynced(id: String, expected: String): Int

    @Query("DELETE FROM intakes")
    suspend fun clear()
}

@Dao
interface MetaDao {
    @Query("SELECT value FROM app_meta WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Upsert
    suspend fun set(entity: MetaEntity)

    @Query("DELETE FROM app_meta WHERE `key` = :key")
    suspend fun delete(key: String)

    @Query("DELETE FROM app_meta")
    suspend fun clear()
}
