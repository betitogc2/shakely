package com.shakeflashlight.app.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Live accelerometer meter used only while the user is calibrating their preferred shake intensity.
 */
class ShakeCalibrationListener(
    context: Context,
    private val onReading: (liveMps2: Float) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val engine = ShakeDetectorEngine()

    private var isRegistered = false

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

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val magnitude = engine.filterLinearMagnitude(
            x = event.values[0],
            y = event.values[1],
            z = event.values[2]
        )
        onReading(magnitude)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
