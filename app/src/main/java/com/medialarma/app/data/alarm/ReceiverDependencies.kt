package com.medialarma.app.data.alarm

import android.content.Context
import com.medialarma.app.data.local.TokenStore
import com.medialarma.app.data.local.db.AppDatabase
import com.medialarma.app.domain.repository.IntakeRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import javax.inject.Named

/**
 * Dependencias de los BroadcastReceiver, pedidas a Hilt con un EntryPoint. (@AndroidEntryPoint en un receptor
 * obliga a llamar a super.onReceive, que en Kotlin no compila porque es abstracto.)
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReceiverDependencies {
    fun database(): AppDatabase
    fun intakeRepository(): IntakeRepository
    fun alarmScheduler(): AlarmScheduler
    fun doseNotifier(): DoseNotifier
    fun tokenStore(): TokenStore

    @Named("app")
    fun appScope(): CoroutineScope

    companion object {
        fun from(context: Context): ReceiverDependencies =
            EntryPointAccessors.fromApplication(context.applicationContext, ReceiverDependencies::class.java)
    }
}
