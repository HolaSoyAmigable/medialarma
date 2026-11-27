package com.medialarma.app.domain.repository

import com.medialarma.app.domain.model.Adherence
import java.time.Instant

interface StatsRepository {
    /**
     * Cumplimiento en [from, to). Usa GET /stats/adherence; si no hay conexión o hay tomas sin sincronizar,
     * lo calcula con los datos del teléfono (Adherence.calculatedOffline = true).
     */
    suspend fun adherence(from: Instant, to: Instant): Adherence
}
