package com.example.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.roundToInt
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class StepCounterHelper(context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    val isHardwareSensorAvailable: Boolean
        get() = stepSensor != null

    fun observeSessionSteps(): Flow<Int> = callbackFlow {
        val sensor = stepSensor
        if (sensorManager == null || sensor == null) {
            trySend(0)
            close()
            return@callbackFlow
        }

        var baselineSteps: Float? = null
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val totalSinceBoot = event?.values?.firstOrNull() ?: return
                val baseline = baselineSteps ?: totalSinceBoot
                if (baselineSteps == null) {
                    baselineSteps = totalSinceBoot
                }
                val sessionDelta = (totalSinceBoot - baseline).coerceAtLeast(0f)
                trySend(sessionDelta.roundToInt())
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}
