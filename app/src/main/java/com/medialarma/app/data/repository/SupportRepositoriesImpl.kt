package com.medialarma.app.data.repository

import com.medialarma.app.BuildConfig
import com.medialarma.app.data.alarm.DoseNotifier
import com.medialarma.app.data.alarm.DoseRef
import com.medialarma.app.data.sync.SyncScheduler
import com.medialarma.app.domain.model.TesterAccount
import com.medialarma.app.domain.model.TesterAccountSource
import com.medialarma.app.domain.repository.ReminderRepository
import com.medialarma.app.domain.repository.SyncRepository
import com.medialarma.app.domain.repository.TimeProvider
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

class ReminderRepositoryImpl @Inject constructor(private val notifier: DoseNotifier) : ReminderRepository {
    override fun dismissDose(medicationId: String, scheduleId: String?, scheduledAt: Instant) =
        notifier.cancel(DoseRef(medicationId, scheduleId, scheduledAt.toEpochMilli()))
}

class SyncRepositoryImpl @Inject constructor(private val scheduler: SyncScheduler) : SyncRepository {
    override fun requestSync() = scheduler.requestSync()
}

class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun now(): Instant = Instant.now()
    override fun zone(): ZoneId = ZoneId.systemDefault()
}

/** Cuenta del botón "Entrar como tester": definida en build.gradle.kts solo para debug. */
class BuildConfigTesterAccountSource @Inject constructor() : TesterAccountSource {
    override val account: TesterAccount? =
        TesterAccount.fromBuildConfig(BuildConfig.TESTER_EMAIL, BuildConfig.TESTER_PASSWORD)
}
