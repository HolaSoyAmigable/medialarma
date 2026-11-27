package com.medialarma.app.domain.repository

import com.medialarma.app.domain.model.Schedule
import kotlinx.coroutines.flow.Flow

interface ScheduleRepository {
    fun observeAllSchedules(): Flow<List<Schedule>>
    fun observeSchedules(medicationId: String): Flow<List<Schedule>>
    suspend fun getSchedule(id: String): Schedule?
    suspend fun countSchedules(medicationId: String): Int
    suspend fun saveSchedule(schedule: Schedule)
    suspend fun deleteSchedule(id: String)

    companion object {
        /** Máximo de la API (ScheduleRules.MAX_PER_MEDICATION). */
        const val MAX_PER_MEDICATION = 12
    }
}
