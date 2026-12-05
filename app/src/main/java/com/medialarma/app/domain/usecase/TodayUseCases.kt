package com.medialarma.app.domain.usecase

import com.medialarma.app.domain.hardware.MotionRepository
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.AsNeededItem
import com.medialarma.app.domain.model.TodayItem
import com.medialarma.app.domain.repository.IntakeRepository
import com.medialarma.app.domain.repository.MedicationRepository
import com.medialarma.app.domain.repository.ReminderRepository
import com.medialarma.app.domain.repository.ScheduleRepository
import com.medialarma.app.domain.repository.TimeProvider
import com.medialarma.app.domain.schedule.TodayPlanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import javax.inject.Inject

data class TodayPlan(
    val date: LocalDate,
    val items: List<TodayItem>,
    /** Medicamentos "solo cuando lo necesito" vigentes hoy, con lo que ya se tomó. */
    val asNeeded: List<AsNeededItem> = emptyList()
)

/**
 * Tomas de hoy con su registro. Se calcula con la fecha y la hora del momento en que se pide: la pantalla lo
 * vuelve a pedir al regresar, para que cambie el día o se marquen como atrasadas las que ya pasaron.
 */
class ObserveTodayUseCase @Inject constructor(
    private val medications: MedicationRepository,
    private val schedules: ScheduleRepository,
    private val intakes: IntakeRepository,
    private val time: TimeProvider
) {
    operator fun invoke(): Flow<TodayPlan> {
        val zone = time.zone()
        val date = time.now().atZone(zone).toLocalDate()
        val from = date.atStartOfDay(zone).toInstant()
        val to = date.plusDays(1).atStartOfDay(zone).toInstant()
        return combine(
            medications.observeMedications(),
            schedules.observeAllSchedules(),
            intakes.observeIntakes(from, to)
        ) { meds, scheds, recorded ->
            TodayPlan(
                date = date,
                items = TodayPlanner.buildItems(date, meds, scheds, recorded, time.now(), zone),
                asNeeded = TodayPlanner.buildAsNeeded(date, meds, recorded)
            )
        }
    }
}

/** Registra la toma (Tomada u Omitida) y quita su notificación si seguía visible. */
class RecordDoseUseCase @Inject constructor(
    private val intakes: IntakeRepository,
    private val reminders: ReminderRepository,
    private val time: TimeProvider
) {
    suspend operator fun invoke(item: TodayItem, status: IntakeStatus) {
        val dose = item.dose
        intakes.recordDose(
            medicationId = dose.medication.id,
            scheduleId = dose.scheduleId,
            scheduledAt = dose.scheduledAt,
            status = status,
            takenAt = if (status == IntakeStatus.TAKEN) time.now() else null
        )
        reminders.dismissDose(dose.medication.id, dose.scheduleId, dose.scheduledAt)
    }
}

/**
 * "Tomé una ahora" de un medicamento "solo cuando lo necesito". Devuelve false (y no registra nada) si ya se
 * alcanzó su máximo del día: la pantalla lo avisa en lugar de dejar pasar una dosis de más.
 */
class RecordAsNeededDoseUseCase @Inject constructor(
    private val intakes: IntakeRepository,
    private val time: TimeProvider
) {
    suspend operator fun invoke(item: AsNeededItem): Boolean {
        if (item.limitReached) return false
        val now = time.now()
        intakes.recordDose(
            medicationId = item.medication.id,
            scheduleId = null,
            scheduledAt = now,
            status = IntakeStatus.TAKEN,
            takenAt = now
        )
        return true
    }
}

/** Quita la última toma "según necesidad" de hoy (por si se tocó por error). */
class UndoAsNeededDoseUseCase @Inject constructor(private val intakes: IntakeRepository) {
    suspend operator fun invoke(item: AsNeededItem) {
        item.takenToday.firstOrNull()?.let { intakes.deleteIntake(it.id) }
    }
}

/** Quita el registro: la toma vuelve a quedar pendiente. */
class UndoDoseUseCase @Inject constructor(private val intakes: IntakeRepository) {
    suspend operator fun invoke(item: TodayItem) {
        item.intake?.let { intakes.deleteIntake(it.id) }
    }
}

// ---- Acelerómetro (hardware al servicio del registro de tomas) ----

class IsShakeAvailableUseCase @Inject constructor(private val motion: MotionRepository) {
    operator fun invoke(): Boolean = motion.isShakeAvailable()
}

/** Cada sacudida del teléfono. El sensor se apaga cuando se deja de recolectar (al salir de la pantalla). */
class ObserveShakesUseCase @Inject constructor(private val motion: MotionRepository) {
    operator fun invoke(): Flow<Unit> = motion.shakes()
}

/** Toma que se confirmaría al agitar ahora: la pendiente más cercana dentro de ±60 minutos. */
class FindDoseToConfirmUseCase @Inject constructor(private val time: TimeProvider) {
    operator fun invoke(items: List<TodayItem>): TodayItem? = TodayPlanner.doseToConfirm(items, time.now())
}
