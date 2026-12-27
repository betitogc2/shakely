package com.shakeflashlight.app.sensor

import kotlin.math.sqrt

/**
 * Pure-Kotlin double-shake detection engine with anti-drop protection.
 *
 * Uses a low-pass filter to isolate gravity so orientation does not skew results,
 * then enforces three layers of false-positive protection:
 * 1) Sustained free-fall guard: if raw acceleration drops near 0 g (< 3.5 m/s²) for >= 70 ms
 *    (e.g. tossing/dropping the phone onto a bed or couch), triggers are locked out for 900 ms
 *    to ignore the landing impact and mattress bounce.
 * 2) Direction reversal check: consecutive shake peaks must oppose each other in 3D space
 *    (dot product <= -0.25), rejecting repeated impacts or bounces in the same direction.
 * 3) Timing window + cooldown: requires [REQUIRED_SHAKE_COUNT] opposing peaks within
 *    [SHAKE_WINDOW_MS] (spaced >= [MIN_TIME_BETWEEN_PEAKS_MS] apart), followed by a 1.1 s cooldown.
 */
class ShakeDetectorEngine(
    initialSensitivity: Float = 0.5f
) {
    private var gravityInitialized = false
    private val gravity = FloatArray(3)
    private val lastLinear = FloatArray(3)

    private var sensitivity: Float = initialSensitivity.coerceIn(0f, 1f)
    private var shakeCount = 0
    private var lastPeakTimestampMs = 0L
    private var lastTriggerTimestampMs = 0L

    private var lastPeakDirX = 0f
    private var lastPeakDirY = 0f
    private var lastPeakDirZ = 0f

    private var freeFallStartTimestampMs = 0L
    private var freeFallLockoutUntilMs = 0L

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
        lastPeakDirX = 0f
        lastPeakDirY = 0f
        lastPeakDirZ = 0f
        freeFallStartTimestampMs = 0L
        freeFallLockoutUntilMs = 0L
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
            lastLinear[0] = 0f
            lastLinear[1] = 0f
            lastLinear[2] = 0f
            gravityInitialized = true
            return 0f
        }

        gravity[0] = GRAVITY_ALPHA * gravity[0] + (1f - GRAVITY_ALPHA) * x
        gravity[1] = GRAVITY_ALPHA * gravity[1] + (1f - GRAVITY_ALPHA) * y
        gravity[2] = GRAVITY_ALPHA * gravity[2] + (1f - GRAVITY_ALPHA) * z

        val linearX = x - gravity[0]
        val linearY = y - gravity[1]
        val linearZ = z - gravity[2]
        lastLinear[0] = linearX
        lastLinear[1] = linearY
        lastLinear[2] = linearZ
        return sqrt(linearX * linearX + linearY * linearY + linearZ * linearZ)
    }

    /**
     * Processes one raw accelerometer sample (x, y, z in m/s²) at [timestampMs].
     * Returns `true` when a complete intentional back-and-forth shake gesture is detected.
     */
    fun onSample(x: Float, y: Float, z: Float, timestampMs: Long): Boolean {
        val rawMagnitude = sqrt(x * x + y * y + z * z)
        val magnitude = filterLinearMagnitude(x, y, z)
        if (magnitude == 0f && shakeCount == 0 && lastPeakTimestampMs == 0L) {
            return false
        }

        // 1. Sustained free-fall detection (phone tossed or dropped onto a bed/sofa)
        if (rawMagnitude < FREE_FALL_THRESHOLD_MPS2) {
            if (freeFallStartTimestampMs == 0L) {
                freeFallStartTimestampMs = timestampMs
            } else if ((timestampMs - freeFallStartTimestampMs) >= MIN_FREE_FALL_DURATION_MS) {
                freeFallLockoutUntilMs = timestampMs + FREE_FALL_LOCKOUT_MS
                shakeCount = 0
                lastPeakTimestampMs = 0L
            }
            return false
        } else {
            freeFallStartTimestampMs = 0L
        }

        // Ignore impact & mattress rebound spikes right after a detected free-fall
        if (freeFallLockoutUntilMs != 0L && timestampMs < freeFallLockoutUntilMs) {
            shakeCount = 0
            lastPeakTimestampMs = 0L
            return false
        }

        // Respect cooldown right after a successful toggle
        if (lastTriggerTimestampMs != 0L && (timestampMs - lastTriggerTimestampMs) < TRIGGER_COOLDOWN_MS) {
            return false
        }

        // Reset partial gesture if too much time elapsed since the previous peak
        if (shakeCount > 0 && (timestampMs - lastPeakTimestampMs) > SHAKE_WINDOW_MS) {
            shakeCount = 0
            lastPeakTimestampMs = 0L
        }

        val threshold = currentThresholdMps2()
        if (magnitude >= threshold) {
            val dirX = lastLinear[0] / magnitude
            val dirY = lastLinear[1] / magnitude
            val dirZ = lastLinear[2] / magnitude

            if (shakeCount == 0 || lastPeakTimestampMs == 0L) {
                shakeCount = 1
                lastPeakTimestampMs = timestampMs
                lastPeakDirX = dirX
                lastPeakDirY = dirY
                lastPeakDirZ = dirZ
            } else {
                val timeSinceLastPeak = timestampMs - lastPeakTimestampMs
                if (timeSinceLastPeak >= MIN_TIME_BETWEEN_PEAKS_MS) {
                    val dot = dirX * lastPeakDirX + dirY * lastPeakDirY + dirZ * lastPeakDirZ
                    if (dot <= MAX_REVERSAL_DOT_PRODUCT) {
                        // Valid direction reversal (true back-and-forth shake)
                        shakeCount++
                        lastPeakTimestampMs = timestampMs
                        lastPeakDirX = dirX
                        lastPeakDirY = dirY
                        lastPeakDirZ = dirZ

                        if (shakeCount >= REQUIRED_SHAKE_COUNT) {
                            shakeCount = 0
                            lastPeakTimestampMs = 0L
                            lastTriggerTimestampMs = timestampMs
                            return true
                        }
                    } else {
                        // Same-direction bump/bounce: treat as a fresh first peak instead of triggering
                        shakeCount = 1
                        lastPeakTimestampMs = timestampMs
                        lastPeakDirX = dirX
                        lastPeakDirY = dirY
                        lastPeakDirZ = dirZ
                    }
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
        const val FREE_FALL_THRESHOLD_MPS2 = 3.5f
        const val MIN_FREE_FALL_DURATION_MS = 70L
        const val FREE_FALL_LOCKOUT_MS = 900L
        const val MAX_REVERSAL_DOT_PRODUCT = -0.25f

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
