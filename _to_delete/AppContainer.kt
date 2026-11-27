package com.medialarma.app.di

import android.content.Context
import com.medialarma.app.BuildConfig
import com.medialarma.app.data.alarm.AlarmScheduler
import com.medialarma.app.data.alarm.DoseNotifier
import com.medialarma.app.data.local.DataStoreTokenStore
import com.medialarma.app.data.local.TokenStore
import com.medialarma.app.data.local.db.AppDatabase
import com.medialarma.app.data.local.sessionDataStore
import com.medialarma.app.data.remote.ApiErrorParser
import com.medialarma.app.data.remote.AuthInterceptor
import com.medialarma.app.data.remote.MediAlarmaApi
import com.medialarma.app.data.remote.TokenAuthenticator
import com.medialarma.app.data.repository.AuthRepositoryImpl
import com.medialarma.app.data.repository.IntakeRepositoryImpl
import com.medialarma.app.data.repository.MedicationRepositoryImpl
import com.medialarma.app.data.repository.ProfileRepositoryImpl
import com.medialarma.app.data.repository.ScheduleRepositoryImpl
import com.medialarma.app.data.repository.StatsRepositoryImpl
import com.medialarma.app.data.session.SessionManager
import com.medialarma.app.data.sync.LocalChangeListener
import com.medialarma.app.data.sync.SyncManager
import com.medialarma.app.data.sync.SyncScheduler
import com.medialarma.app.domain.model.TesterAccount
import com.medialarma.app.domain.repository.AuthRepository
import com.medialarma.app.domain.repository.IntakeRepository
import com.medialarma.app.domain.repository.MedicationRepository
import com.medialarma.app.domain.repository.ProfileRepository
import com.medialarma.app.domain.repository.ScheduleRepository
import com.medialarma.app.domain.repository.StatsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** Contenedor de dependencias manual. Se crea una sola vez en MediAlarmaApp. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    /** Para trabajo que debe terminar aunque se cierre la pantalla (receptores de alarmas, reprogramación). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val json = Json { ignoreUnknownKeys = true }

    val tokenStore: TokenStore = DataStoreTokenStore(appContext.sessionDataStore)

    // Cliente base sin interceptor: lo usa TokenAuthenticator para llamar a /auth/refresh
    private val baseHttpClient = OkHttpClient()

    private val httpClient: OkHttpClient = baseHttpClient.newBuilder()
        .addInterceptor(AuthInterceptor(tokenStore))
        .authenticator(TokenAuthenticator(tokenStore, baseHttpClient, BuildConfig.API_BASE_URL, json))
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(httpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    private val api: MediAlarmaApi = retrofit.create(MediAlarmaApi::class.java)
    private val errorParser = ApiErrorParser(json)

    // ---- Datos locales, sincronización y alarmas ----
    val database: AppDatabase = AppDatabase.create(appContext)
    val doseNotifier = DoseNotifier(appContext)
    val alarmScheduler = AlarmScheduler(appContext, database)
    val syncScheduler = SyncScheduler(appContext)
    val syncManager = SyncManager(api, database, tokenStore)
    val sessionManager = SessionManager(database, tokenStore, alarmScheduler, syncScheduler, doseNotifier)

    /** Tras cada cambio local: enviarlo a la API cuando haya red y reprogramar las alarmas. */
    private val localChanges = LocalChangeListener {
        syncScheduler.requestSync()
        appScope.launch { alarmScheduler.rescheduleAll() }
    }

    // ---- Repositorios ----
    val authRepository: AuthRepository = AuthRepositoryImpl(api, tokenStore, errorParser, sessionManager)
    val medicationRepository: MedicationRepository = MedicationRepositoryImpl(database, localChanges)
    val scheduleRepository: ScheduleRepository = ScheduleRepositoryImpl(database, localChanges)
    val intakeRepository: IntakeRepository = IntakeRepositoryImpl(database, localChanges)
    val statsRepository: StatsRepository = StatsRepositoryImpl(api, database)
    val profileRepository: ProfileRepository = ProfileRepositoryImpl(api, errorParser, sessionManager)

    /** Cuenta del botón "Entrar como tester"; null en release. */
    val testerAccount: TesterAccount? =
        TesterAccount.fromBuildConfig(BuildConfig.TESTER_EMAIL, BuildConfig.TESTER_PASSWORD)

    /** Al abrir la app con sesión: sincroniza y reprograma las alarmas. */
    fun onAppStart() {
        doseNotifier.createChannel()
        if (tokenStore.refreshToken() == null) return
        syncScheduler.requestSync()
        syncScheduler.schedulePeriodic()
        appScope.launch { alarmScheduler.rescheduleAll() }
    }
}
