package com.shakeflashlight.app.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock

class AccelerometerShakeListener(
    context: Context,
    initialSensitivity: Float,
    private val onShakeDetected: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val engine = ShakeDetectorEngine(initialSensitivity)

    private var isRegistered = false

    val hasAccelerometer: Boolean
        get() = accelerometer != null

    fun start(): Boolean {
        val sensor = accelerometer ?: return false
        if (isRegistered) return true
        engine.reset()
        isRegistered = sensorManager.registerListener(
            this,
            sensor,
            SensorManager.SENSOR_DELAY_GAME
        )
        return isRegistered
    }

    fun stop() {
        if (!isRegistered) return
        sensorManager.unregisterListener(this)
        isRegistered = false
        engine.reset()
    }

    fun updateSensitivity(sensitivity: Float) {
        engine.updateSensitivity(sensitivity)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val timestampMs = SystemClock.elapsedRealtime()
        val triggered = engine.onSample(
            x = event.values[0],
            y = event.values[1],
            z = event.values[2],
            timestampMs = timestampMs
        )
        if (triggered) {
            onShakeDetected()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
