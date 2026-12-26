package com.shakeflashlight.app.sensor

import kotlin.math.sqrt

/**
 * Pure-Kotlin double-shake detection engine.
 *
 * Uses a low-pass filter to isolate gravity so orientation does not skew results,
 * then requires [REQUIRED_SHAKE_COUNT] acceleration spikes within [SHAKE_WINDOW_MS]
 * (spaced at least [MIN_TIME_BETWEEN_PEAKS_MS] apart) to minimize accidental triggers
 * while walking or placing the phone in a pocket.
 */
class ShakeDetectorEngine(
    initialSensitivity: Float = 0.5f
) {
    private var gravityInitialized = false
    private val gravity = FloatArray(3)

    private var sensitivity: Float = initialSensitivity.coerceIn(0f, 1f)
    private var shakeCount = 0
    private var lastPeakTimestampMs = 0L
    private var lastTriggerTimestampMs = 0L

    fun updateSensitivity(newSensitivity: Float) {
        sensitivity = newSensitivity.coerceIn(0f, 1f)
    }

    /**
     * Threshold in m/s² of linear acceleration (gravity removed).
     * Higher sensitivity -> lower threshold needed to trigger.
     */
    fun currentThresholdMps2(): Float {
        return MAX_THRESHOLD_MPS2 - sensitivity * (MAX_THRESHOLD_MPS2 - MIN_THRESHOLD_MPS2)
    }

    fun reset() {
        gravityInitialized = false
        shakeCount = 0
        lastPeakTimestampMs = 0L
    }

    /**
     * Computes gravity-filtered linear acceleration magnitude (in m/s²) for a single sample
     * without triggering shake toggles — ideal for live calibration meters.
     */
    fun filterLinearMagnitude(x: Float, y: Float, z: Float): Float {
        if (!gravityInitialized) {
            gravity[0] = x
            gravity[1] = y
            gravity[2] = z
            gravityInitialized = true
            return 0f
        }

        gravity[0] = GRAVITY_ALPHA * gravity[0] + (1f - GRAVITY_ALPHA) * x
        gravity[1] = GRAVITY_ALPHA * gravity[1] + (1f - GRAVITY_ALPHA) * y
        gravity[2] = GRAVITY_ALPHA * gravity[2] + (1f - GRAVITY_ALPHA) * z

        val linearX = x - gravity[0]
        val linearY = y - gravity[1]
        val linearZ = z - gravity[2]
        return sqrt(linearX * linearX + linearY * linearY + linearZ * linearZ)
    }

    /**
     * Processes one raw accelerometer sample (x, y, z in m/s²) at [timestampMs].
     * Returns `true` when a complete shake gesture is detected.
     */
    fun onSample(x: Float, y: Float, z: Float, timestampMs: Long): Boolean {
        val magnitude = filterLinearMagnitude(x, y, z)
        if (magnitude == 0f && shakeCount == 0 && lastPeakTimestampMs == 0L) {
            return false
        }

        // Respect cooldown right after a successful toggle
        if (lastTriggerTimestampMs != 0L && (timestampMs - lastTriggerTimestampMs) < TRIGGER_COOLDOWN_MS) {
            return false
        }

        // Reset partial gesture if too much time elapsed since the previous peak
        if (shakeCount > 0 && (timestampMs - lastPeakTimestampMs) > SHAKE_WINDOW_MS) {
            shakeCount = 0
        }

        val threshold = currentThresholdMps2()
        if (magnitude >= threshold) {
            val timeSinceLastPeak = timestampMs - lastPeakTimestampMs
            if (lastPeakTimestampMs == 0L || timeSinceLastPeak >= MIN_TIME_BETWEEN_PEAKS_MS) {
                shakeCount++
                lastPeakTimestampMs = timestampMs

                if (shakeCount >= REQUIRED_SHAKE_COUNT) {
                    shakeCount = 0
                    lastPeakTimestampMs = 0L
                    lastTriggerTimestampMs = timestampMs
                    return true
                }
            }
        }

        return false
    }

    companion object {
        private const val GRAVITY_ALPHA = 0.8f
        const val MIN_THRESHOLD_MPS2 = 10.5f // Highest sensitivity (1.0f)
        const val MAX_THRESHOLD_MPS2 = 24.5f // Lowest sensitivity (0.0f)
        const val MIN_CALIBRATION_PEAK_MPS2 = 8.5f
        const val CALIBRATION_SAFETY_FACTOR = 0.85f
        const val REQUIRED_SHAKE_COUNT = 2
        const val MIN_TIME_BETWEEN_PEAKS_MS = 120L
        const val SHAKE_WINDOW_MS = 700L
        const val TRIGGER_COOLDOWN_MS = 1100L

        /**
         * Converts a measured user shake peak (in m/s²) into the recommended sensitivity [0f..1f].
         * Applies a 15% safety margin below the measured peak so natural shakes trigger reliably.
         */
        fun sensitivityForPeakMps2(peakMps2: Float): Float {
            val targetThreshold = (peakMps2 * CALIBRATION_SAFETY_FACTOR)
                .coerceIn(MIN_THRESHOLD_MPS2, MAX_THRESHOLD_MPS2)
            val normalized = (MAX_THRESHOLD_MPS2 - targetThreshold) / (MAX_THRESHOLD_MPS2 - MIN_THRESHOLD_MPS2)
            return normalized.coerceIn(0f, 1f)
        }
    }
}
