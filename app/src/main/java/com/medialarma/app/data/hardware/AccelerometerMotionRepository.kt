package com.medialarma.app.data.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import com.medialarma.app.domain.hardware.MotionRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.math.sqrt

/**
 * Detecta una sacudida con el acelerómetro: dos picos de más de 2.5 g en menos de medio segundo (así un
 * golpe o dejar el teléfono en la mesa no cuenta). Tras una sacudida se ignoran las siguientes 1.5 s.
 * El sensor no necesita permiso; se registra al empezar a recolectar y se libera en awaitClose.
 */
class AccelerometerMotionRepository(context: Context) : MotionRepository {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    override fun isShakeAvailable(): Boolean = accelerometer != null

    override fun shakes(): Flow<Unit> {
        val sensor = accelerometer ?: return emptyFlow()
        return callbackFlow {
            var lastPeakAt = 0L
            var lastShakeAt = 0L
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val (x, y, z) = event.values
                    val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                    if (gForce < THRESHOLD_G) return
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastShakeAt < COOLDOWN_MS) return
                    if (now - lastPeakAt in MIN_PEAK_GAP_MS..PEAK_WINDOW_MS) {
                        lastShakeAt = now
                        lastPeakAt = 0L
                        trySend(Unit)
                    } else {
                        lastPeakAt = now
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            awaitClose { sensorManager.unregisterListener(listener) }
        }
    }

    private companion object {
        const val THRESHOLD_G = 2.5f
        const val MIN_PEAK_GAP_MS = 80L
        const val PEAK_WINDOW_MS = 500L
        const val COOLDOWN_MS = 1500L
    }
}
