package com.shakeflashlight.app.sensor

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PocketDetectionMathTest {

    @Test
    fun binaryProximitySensorDetectsNearAndFar() {
        assertTrue(PocketDetectionMath.isCovered(distanceCm = 0f, maxRangeCm = 5f))
        assertFalse(PocketDetectionMath.isCovered(distanceCm = 5f, maxRangeCm = 5f))
    }

    @Test
    fun continuousProximitySensorUsesNearThreshold() {
        assertTrue(PocketDetectionMath.isCovered(distanceCm = 1.5f, maxRangeCm = 10f))
        assertFalse(PocketDetectionMath.isCovered(distanceCm = 4.0f, maxRangeCm = 10f))
        assertFalse(PocketDetectionMath.isCovered(distanceCm = 0f, maxRangeCm = 0f))
    }

    @Test
    fun suppressesTurnOnInPocketButAllowsTurnOff() {
        // Torch OFF + pocket guard enabled + covered -> suppress accidental activation
        assertTrue(
            PocketDetectionMath.shouldSuppressShake(
                isTorchCurrentlyOn = false,
                pocketDetectionEnabled = true,
                isProximityCovered = true
            )
        )

        // Torch ON + pocket guard enabled + covered -> never block turning OFF
        assertFalse(
            PocketDetectionMath.shouldSuppressShake(
                isTorchCurrentlyOn = true,
                pocketDetectionEnabled = true,
                isProximityCovered = true
            )
        )

        // Pocket guard disabled -> never suppress
        assertFalse(
            PocketDetectionMath.shouldSuppressShake(
                isTorchCurrentlyOn = false,
                pocketDetectionEnabled = false,
                isProximityCovered = true
            )
        )

        // Not covered -> allow turning ON
        assertFalse(
            PocketDetectionMath.shouldSuppressShake(
                isTorchCurrentlyOn = false,
                pocketDetectionEnabled = true,
                isProximityCovered = false
            )
        )
    }
}
