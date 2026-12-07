package com.m6.tracker.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Registers hardware step sensors ONLY during active Walk sessions.
 * Never counts background steps outside an explicit Walk session.
 */
class StepCounterManager(
    private val context: Context,
    private val onStepCounterReading: (totalSinceBoot: Int) -> Unit,
    private val onStepDetectedFallback: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private var activeSensor: Sensor? = null
    private var usingCounterSensor = false
    private var isRegistered = false

    fun hasActivityPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasStepSensor(): Boolean {
        return sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null ||
            sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null
    }

    fun start() {
        if (isRegistered || !hasActivityPermission()) return
        val counter = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (counter != null) {
            activeSensor = counter
            usingCounterSensor = true
            isRegistered = sensorManager.registerListener(
                this,
                counter,
                SensorManager.SENSOR_DELAY_NORMAL
            )
            return
        }

        val detector = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
        if (detector != null) {
            activeSensor = detector
            usingCounterSensor = false
            isRegistered = sensorManager.registerListener(
                this,
                detector,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }
    }

    fun stop() {
        if (!isRegistered) return
        sensorManager.unregisterListener(this)
        isRegistered = false
        activeSensor = null
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        if (usingCounterSensor && event.sensor.type == Sensor.TYPE_STEP_COUNTER) {
            val total = event.values.firstOrNull()?.toInt() ?: return
            onStepCounterReading(total)
        } else if (!usingCounterSensor && event.sensor.type == Sensor.TYPE_STEP_DETECTOR) {
            onStepDetectedFallback()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
