package com.medialarma.app.data.repository

import com.medialarma.app.data.local.db.AppDatabase
import com.medialarma.app.data.mapper.toDomain
import com.medialarma.app.data.remote.MediAlarmaApi
import com.medialarma.app.domain.model.Adherence
import com.medialarma.app.domain.repository.StatsRepository
import com.medialarma.app.domain.schedule.AdherenceCalculator
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import java.time.temporal.ChronoUnit

class StatsRepositoryImpl @Inject constructor(
    private val api: MediAlarmaApi,
    private val database: AppDatabase
) : StatsRepository {

    override suspend fun adherence(from: Instant, to: Instant): Adherence {
        // Con tomas sin enviar, la API daría números viejos: se calcula aquí mismo.
        if (database.intakeDao().countPending() == 0) {
            try {
                val dto = api.getAdherence(
                    from.truncatedTo(ChronoUnit.SECONDS).toString(),
                    to.truncatedTo(ChronoUnit.SECONDS).toString()
                )
                return dto.toDomain()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                // Sin conexión: se usa el cálculo local.
            } catch (e: HttpException) {
                // Error del servidor: también se usa el cálculo local.
            }
        }
        return calculateLocally(from, to)
    }

    private suspend fun calculateLocally(from: Instant, to: Instant): Adherence {
        val intakes = database.intakeDao().getBetween(from.toEpochMilli(), to.toEpochMilli()).map { it.toDomain() }
        val medications = database.medicationDao().getAll()
        val names = medications.associate { it.id to it.name }
        val asNeeded = medications.filter { it.asNeeded }.map { it.id }.toSet()
        return AdherenceCalculator.calculate(intakes, names, asNeeded)
    }
}
