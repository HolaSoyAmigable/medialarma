package com.medialarma.app.di

import com.medialarma.app.BuildConfig
import com.medialarma.app.data.local.TokenStore
import com.medialarma.app.data.remote.ApiErrorParser
import com.medialarma.app.data.remote.AuthInterceptor
import com.medialarma.app.data.remote.MediAlarmaApi
import com.medialarma.app.data.remote.TokenAuthenticator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * Red: Retrofit 3 + kotlinx.serialization + OkHttp. El interceptor agrega el token de acceso; el
 * Authenticator lo renueva ante un 401 y, si ya no se puede, borra la sesión (la app vuelve al login).
 * En debug se permite HTTP (sin TLS) para la API local: ver src/debug/res/xml/network_security_config.xml.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides @Singleton
    fun provideJson(): Json = Json { ignoreUnknownKeys = true }

    @Provides @Singleton
    fun provideOkHttp(tokenStore: TokenStore, json: Json): OkHttpClient {
        // Cliente base sin interceptor: lo usa TokenAuthenticator para llamar a /auth/refresh
        val base = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
        return base.newBuilder()
            .addInterceptor(AuthInterceptor(tokenStore))
            .authenticator(TokenAuthenticator(tokenStore, base, BuildConfig.API_BASE_URL, json))
            .build()
    }

    @Provides @Singleton
    fun provideApi(client: OkHttpClient, json: Json): MediAlarmaApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(MediAlarmaApi::class.java)

    @Provides @Singleton
    fun provideErrorParser(json: Json): ApiErrorParser = ApiErrorParser(json)
}
