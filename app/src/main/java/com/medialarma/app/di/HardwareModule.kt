package com.medialarma.app.di

import android.content.Context
import com.medialarma.app.data.hardware.AccelerometerMotionRepository
import com.medialarma.app.data.hardware.AndroidBiometricRepository
import com.medialarma.app.data.hardware.CameraXCameraRepository
import com.medialarma.app.data.local.SettingsStore
import com.medialarma.app.domain.hardware.BiometricRepository
import com.medialarma.app.domain.hardware.CameraRepository
import com.medialarma.app.domain.hardware.MotionRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Cámara, biometría y acelerómetro: el dominio solo ve las interfaces. */
@Module
@InstallIn(SingletonComponent::class)
object HardwareModule {

    @Provides @Singleton
    fun camera(@ApplicationContext context: Context): CameraRepository = CameraXCameraRepository(context)

    @Provides @Singleton
    fun biometrics(@ApplicationContext context: Context, settings: SettingsStore): BiometricRepository =
        AndroidBiometricRepository(context, settings)

    @Provides @Singleton
    fun motion(@ApplicationContext context: Context): MotionRepository = AccelerometerMotionRepository(context)
}
