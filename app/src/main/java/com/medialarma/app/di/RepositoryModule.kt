package com.medialarma.app.di

import com.medialarma.app.data.local.TokenStore
import com.medialarma.app.data.local.db.AppDatabase
import com.medialarma.app.data.photo.PhotoFiles
import com.medialarma.app.data.push.PushDevices
import com.medialarma.app.data.remote.ApiErrorParser
import com.medialarma.app.data.remote.MediAlarmaApi
import com.medialarma.app.data.repository.AuthRepositoryImpl
import com.medialarma.app.data.repository.BuildConfigTesterAccountSource
import com.medialarma.app.data.repository.CareRepositoryImpl
import com.medialarma.app.data.repository.ContactRepositoryImpl
import com.medialarma.app.data.alarm.DoseNotifier
import com.medialarma.app.data.repository.IntakeRepositoryImpl
import com.medialarma.app.data.repository.MedicationPhotoRepositoryImpl
import com.medialarma.app.data.repository.MedicationRepositoryImpl
import com.medialarma.app.data.repository.ProfileRepositoryImpl
import com.medialarma.app.data.repository.ReminderRepositoryImpl
import com.medialarma.app.data.repository.ScheduleRepositoryImpl
import com.medialarma.app.data.repository.StatsRepositoryImpl
import com.medialarma.app.data.repository.SyncRepositoryImpl
import com.medialarma.app.data.repository.SystemTimeProvider
import com.medialarma.app.data.session.SessionManager
import com.medialarma.app.data.sync.LocalChangeListener
import com.medialarma.app.domain.model.TesterAccountSource
import com.medialarma.app.domain.repository.AuthRepository
import com.medialarma.app.domain.repository.CareRepository
import com.medialarma.app.domain.repository.ContactRepository
import com.medialarma.app.domain.repository.IntakeRepository
import com.medialarma.app.domain.repository.MedicationPhotoRepository
import com.medialarma.app.domain.repository.MedicationRepository
import com.medialarma.app.domain.repository.ProfileRepository
import com.medialarma.app.domain.repository.ReminderRepository
import com.medialarma.app.domain.repository.ScheduleRepository
import com.medialarma.app.domain.repository.StatsRepository
import com.medialarma.app.domain.repository.SyncRepository
import com.medialarma.app.domain.repository.TimeProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import javax.inject.Named
import javax.inject.Singleton

/** Une cada interfaz del dominio con su implementación en data. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds abstract fun careRepository(impl: CareRepositoryImpl): CareRepository
    @Binds abstract fun contactRepository(impl: ContactRepositoryImpl): ContactRepository
    @Binds abstract fun statsRepository(impl: StatsRepositoryImpl): StatsRepository
    @Binds abstract fun reminderRepository(impl: ReminderRepositoryImpl): ReminderRepository
    @Binds abstract fun syncRepository(impl: SyncRepositoryImpl): SyncRepository
    @Binds abstract fun timeProvider(impl: SystemTimeProvider): TimeProvider
    @Binds abstract fun testerAccountSource(impl: BuildConfigTesterAccountSource): TesterAccountSource

    companion object {
        @Provides @Singleton
        fun authRepository(
            api: MediAlarmaApi,
            tokenStore: TokenStore,
            errors: ApiErrorParser,
            session: SessionManager,
            push: PushDevices,
            @Named("app") scope: CoroutineScope
        ): AuthRepository = AuthRepositoryImpl(api, tokenStore, errors, session, push, scope)

        @Provides @Singleton
        fun medicationRepository(database: AppDatabase, changes: LocalChangeListener): MedicationRepository =
            MedicationRepositoryImpl(database, changes)

        @Provides @Singleton
        fun scheduleRepository(database: AppDatabase, changes: LocalChangeListener): ScheduleRepository =
            ScheduleRepositoryImpl(database, changes)

        @Provides @Singleton
        fun intakeRepository(
            database: AppDatabase,
            changes: LocalChangeListener,
            notifier: DoseNotifier
        ): IntakeRepository = IntakeRepositoryImpl(database, changes, notifier)

        @Provides @Singleton
        fun profileRepository(api: MediAlarmaApi, errors: ApiErrorParser, session: SessionManager): ProfileRepository =
            ProfileRepositoryImpl(api, errors, session)

        @Provides @Singleton
        fun photoRepository(
            files: PhotoFiles,
            api: MediAlarmaApi,
            database: AppDatabase,
            changes: LocalChangeListener
        ): MedicationPhotoRepository = MedicationPhotoRepositoryImpl(files, api, database, changes)
    }
}
