package com.medialarma.app.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.medialarma.app.data.alarm.AlarmScheduler
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Trabajo de WorkManager: sincroniza y, si llegaron cambios, reprograma las alarmas.
 * Las dependencias se piden a Hilt con un EntryPoint (así no hace falta una WorkerFactory propia).
 */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun syncManager(): SyncManager
        fun alarmScheduler(): AlarmScheduler
    }

    override suspend fun doWork(): Result {
        val deps = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java)
        return when (deps.syncManager().sync()) {
            SyncOutcome.SUCCESS -> {
                deps.alarmScheduler().rescheduleAll()
                Result.success()
            }
            SyncOutcome.RETRY -> Result.retry()
            SyncOutcome.SKIPPED -> Result.success()
        }
    }
}
