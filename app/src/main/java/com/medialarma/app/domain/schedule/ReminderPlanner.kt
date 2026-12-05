package com.medialarma.app.domain.schedule

import java.time.Duration
import java.time.Instant

/**
 * Re-aviso de una toma que sigue pendiente. La alarma suena a la hora; si nadie la registra, vuelve a sonar a
 * los 15 y a los 30 minutos y, a los 45, la toma se marca como OLVIDADA (la API avisa al cuidador).
 *
 * Función pura: recibe la hora de la toma y "ahora" y dice cuál es el siguiente paso.
 */
object ReminderPlanner {
    val INTERVAL: Duration = Duration.ofMinutes(15)
    const val REMINDERS = 2

    /** Momento en que la toma se da por olvidada: hora + 15 × (2 + 1) = 45 minutos. */
    val MISSED_AFTER: Duration = INTERVAL.multipliedBy((REMINDERS + 1).toLong())

    enum class Kind { REMINDER, MARK_MISSED }

    /** Paso pendiente: re-aviso número [attempt] (1 o 2) o marcar olvidada; [at] es cuándo debe ocurrir. */
    data class Step(val kind: Kind, val attempt: Int, val at: Instant)

    /**
     * Siguiente paso para una toma de las [scheduledAt] que aún no se registra, estrictamente después de [now].
     * null si ya pasó la ventana de 45 minutos (entonces no se hace nada: no se marcan olvidadas tomas viejas,
     * por ejemplo si el teléfono estuvo apagado).
     */
    fun nextStep(scheduledAt: Instant, now: Instant): Step? {
        for (attempt in 1..REMINDERS + 1) {
            val at = scheduledAt.plus(INTERVAL.multipliedBy(attempt.toLong()))
            if (at.isAfter(now)) {
                return if (attempt <= REMINDERS) Step(Kind.REMINDER, attempt, at) else Step(Kind.MARK_MISSED, attempt, at)
            }
        }
        return null
    }
}
