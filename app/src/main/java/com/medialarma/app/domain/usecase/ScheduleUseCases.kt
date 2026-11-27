package com.medialarma.app.domain.usecase

import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.repository.ScheduleRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveSchedulesUseCase @Inject constructor(private val schedules: ScheduleRepository) {
    operator fun invoke(medicationId: String): Flow<List<Schedule>> = schedules.observeSchedules(medicationId)
}

class GetScheduleUseCase @Inject constructor(private val schedules: ScheduleRepository) {
    suspend operator fun invoke(id: String): Schedule? = schedules.getSchedule(id)
}

sealed interface SaveScheduleResult {
    data object Saved : SaveScheduleResult
    data class QuotaExceeded(val max: Int) : SaveScheduleResult
}

/** Guarda el horario respetando el máximo por medicamento de la API (solo al crear). */
class SaveScheduleUseCase @Inject constructor(private val schedules: ScheduleRepository) {
    suspend operator fun invoke(schedule: Schedule, isNew: Boolean): SaveScheduleResult {
        if (isNew && schedules.countSchedules(schedule.medicationId) >= ScheduleRepository.MAX_PER_MEDICATION) {
            return SaveScheduleResult.QuotaExceeded(ScheduleRepository.MAX_PER_MEDICATION)
        }
        schedules.saveSchedule(schedule)
        return SaveScheduleResult.Saved
    }
}

class DeleteScheduleUseCase @Inject constructor(private val schedules: ScheduleRepository) {
    suspend operator fun invoke(id: String) = schedules.deleteSchedule(id)
}
