package com.medialarma.app.di

import android.content.Context
import com.medialarma.app.data.alarm.AlarmScheduler
import com.medialarma.app.data.alarm.DoseNotifier
import com.medialarma.app.data.report.PdfReportExporter
import com.medialarma.app.domain.model.ReportExporter
import com.medialarma.app.data.local.DataStoreTokenStore
import com.medialarma.app.data.local.SettingsStore
import com.medialarma.app.data.local.TokenStore
import com.medialarma.app.data.local.db.AppDatabase
import com.medialarma.app.data.local.sessionDataStore
import com.medialarma.app.data.local.settingsDataStore
import com.medialarma.app.data.photo.PhotoFiles
import com.medialarma.app.data.push.CaregiverAlertNotifier
import com.medialarma.app.data.push.PushDevices
import com.medialarma.app.data.remote.MediAlarmaApi
import com.medialarma.app.data.session.SessionManager
import com.medialarma.app.data.sync.LocalChangeListener
import com.medialarma.app.data.sync.SyncManager
import com.medialarma.app.data.sync.SyncScheduler
import com.medialarma.app.domain.repository.SessionRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Named
import javax.inject.Singleton

/** Datos locales (Room, DataStore, fotos), sesión, sincronización, alarmas y push. */
@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    /** Para trabajo que debe terminar aunque se cierre la pantalla (receptores, registro push, reprogramación). */
    @Provides @Singleton @Named("app")
    fun provideAppScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides @Singleton
    fun provideTokenStore(@ApplicationContext context: Context): DataStoreTokenStore =
        DataStoreTokenStore(context.sessionDataStore)

    @Provides
    fun bindTokenStore(store: DataStoreTokenStore): TokenStore = store

    @Provides
    fun bindSessionRepository(store: DataStoreTokenStore): SessionRepository = store

    @Provides @Singleton
    fun provideSettings(@ApplicationContext context: Context): SettingsStore = SettingsStore(context.settingsDataStore)

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase = AppDatabase.create(context)

    @Provides @Singleton
    fun providePhotoFiles(@ApplicationContext context: Context): PhotoFiles = PhotoFiles(context.filesDir)

    @Provides @Singleton
    fun provideDoseNotifier(@ApplicationContext context: Context): DoseNotifier = DoseNotifier(context)

    /** Reporte para el médico en PDF (se arma con los datos del teléfono y se comparte con FileProvider). */
    @Provides @Singleton
    fun provideReportExporter(@ApplicationContext context: Context): ReportExporter = PdfReportExporter(context)

    @Provides @Singleton
    fun provideCaregiverNotifier(@ApplicationContext context: Context): CaregiverAlertNotifier = CaregiverAlertNotifier(context)

    @Provides @Singleton
    fun provideAlarmScheduler(@ApplicationContext context: Context, database: AppDatabase): AlarmScheduler =
        AlarmScheduler(context, database)

    @Provides @Singleton
    fun provideSyncScheduler(@ApplicationContext context: Context): SyncScheduler = SyncScheduler(context)

    @Provides @Singleton
    fun provideSyncManager(api: MediAlarmaApi, database: AppDatabase, tokenStore: TokenStore, photos: PhotoFiles): SyncManager =
        SyncManager(api, database, tokenStore, photos)

    @Provides @Singleton
    fun provideSessionManager(
        database: AppDatabase,
        tokenStore: TokenStore,
        alarms: AlarmScheduler,
        sync: SyncScheduler,
        notifier: DoseNotifier,
        photos: PhotoFiles
    ): SessionManager = SessionManager(database, tokenStore, alarms, sync, notifier, photos)

    @Provides @Singleton
    fun providePushDevices(@ApplicationContext context: Context, api: MediAlarmaApi): PushDevices = PushDevices(context, api)

    /** Tras cada cambio local: enviarlo a la API cuando haya red y reprogramar las alarmas. */
    @Provides @Singleton
    fun provideLocalChanges(
        sync: SyncScheduler,
        alarms: AlarmScheduler,
        @Named("app") scope: CoroutineScope
    ): LocalChangeListener = LocalChangeListener {
        sync.requestSync()
        scope.launch { alarms.rescheduleAll() }
    }
}
