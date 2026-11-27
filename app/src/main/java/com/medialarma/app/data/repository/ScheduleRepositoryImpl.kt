package com.medialarma.app.data.repository

import com.medialarma.app.data.local.db.AppDatabase
import com.medialarma.app.data.local.db.SyncState
import com.medialarma.app.data.mapper.toDomain
import com.medialarma.app.data.mapper.toEntity
import com.medialarma.app.data.sync.LocalChangeListener
import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.repository.ScheduleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ScheduleRepositoryImpl(
    database: AppDatabase,
    private val changes: LocalChangeListener
) : ScheduleRepository {

    private val schedules = database.scheduleDao()

    override fun observeAllSchedules(): Flow<List<Schedule>> =
        schedules.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeSchedules(medicationId: String): Flow<List<Schedule>> =
        schedules.observeByMedication(medicationId).map { list -> list.map { it.toDomain() } }

    override suspend fun getSchedule(id: String): Schedule? =
        schedules.getById(id)?.takeIf { it.syncState != SyncState.PENDING_DELETE }?.toDomain()

    override suspend fun countSchedules(medicationId: String): Int = schedules.countByMedication(medicationId)

    override suspend fun saveSchedule(schedule: Schedule) {
        val current = schedules.getById(schedule.id)
        schedules.upsert(schedule.toEntity(SyncState.afterLocalEdit(current?.syncState)))
        changes.onLocalChange()
    }

    override suspend fun deleteSchedule(id: String) {
        val current = schedules.getById(id) ?: return
        if (current.syncState == SyncState.PENDING_CREATE) {
            schedules.deleteById(id)
        } else {
            schedules.upsert(current.copy(syncState = SyncState.PENDING_DELETE))
        }
        changes.onLocalChange()
    }
}
