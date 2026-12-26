package com.shakeflashlight.app.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

object PocketDetectionMath {
    private const val NEAR_THRESHOLD_CM = 3.0f

    /**
     * Returns `true` when the proximity reading indicates the phone is covered
     * (e.g. inside a pocket, bag, or face-down on a surface).
     *
     * Handles both binary proximity sensors (reporting 0 cm vs maxRange, e.g. 5 cm)
     * and continuous distance sensors.
     */
    fun isCovered(distanceCm: Float, maxRangeCm: Float): Boolean {
        if (maxRangeCm <= 0f) return false
        return distanceCm < maxRangeCm && distanceCm < NEAR_THRESHOLD_CM
    }

    /**
     * Decides whether a shake gesture should be suppressed to prevent accidental activation.
     * Turning the flashlight OFF is never blocked so the user is never locked out.
     */
    fun shouldSuppressShake(
        isTorchCurrentlyOn: Boolean,
        pocketDetectionEnabled: Boolean,
        isProximityCovered: Boolean
    ): Boolean {
        return !isTorchCurrentlyOn && pocketDetectionEnabled && isProximityCovered
    }
}

class ProximityPocketGuard(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val proximitySensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    private var isRegistered = false

    @Volatile
    var isInPocket: Boolean = false
        private set

    val hasProximitySensor: Boolean
        get() = proximitySensor != null

    fun start() {
        val sensor = proximitySensor ?: return
        if (isRegistered) return
        isInPocket = false
        isRegistered = sensorManager.registerListener(
            this,
            sensor,
            SensorManager.SENSOR_DELAY_NORMAL
        )
    }

    fun stop() {
        if (!isRegistered) return
        sensorManager.unregisterListener(this)
        isRegistered = false
        isInPocket = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_PROXIMITY) return
        val maxRange = proximitySensor?.maximumRange ?: 0f
        isInPocket = PocketDetectionMath.isCovered(
            distanceCm = event.values[0],
            maxRangeCm = maxRange
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
