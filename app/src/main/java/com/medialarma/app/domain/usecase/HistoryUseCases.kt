package com.medialarma.app.domain.usecase

import com.medialarma.app.domain.model.Adherence
import com.medialarma.app.domain.model.IntakeRecord
import com.medialarma.app.domain.repository.IntakeRepository
import com.medialarma.app.domain.repository.MedicationRepository
import com.medialarma.app.domain.repository.StatsRepository
import com.medialarma.app.domain.repository.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Instant
import javax.inject.Inject

/** Rango de los últimos [days] días: desde el inicio del primero hasta el inicio de mañana (incluye todo hoy). */
class LastDaysRangeUseCase @Inject constructor(private val time: TimeProvider) {
    operator fun invoke(days: Long): Pair<Instant, Instant> {
        val zone = time.zone()
        val today = time.now().atZone(zone).toLocalDate()
        return Pair(
            today.minusDays(days - 1).atStartOfDay(zone).toInstant(),
            today.plusDays(1).atStartOfDay(zone).toInstant()
        )
    }
}

class ObserveIntakeHistoryUseCase @Inject constructor(
    private val intakes: IntakeRepository,
    private val medications: MedicationRepository
) {
    operator fun invoke(from: Instant, to: Instant): Flow<List<IntakeRecord>> =
        combine(intakes.observeIntakes(from, to), medications.observeMedications()) { list, meds ->
            val names = meds.associate { it.id to it.name }
            list.map { IntakeRecord(it, names[it.medicationId]) }
        }
}

class GetAdherenceUseCase @Inject constructor(private val stats: StatsRepository) {
    suspend operator fun invoke(from: Instant, to: Instant): Adherence = stats.adherence(from, to)
}
