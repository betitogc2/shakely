package com.shakeflashlight.app.sensor

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShakeDetectorEngineTest {

    private fun warmUpGravity(engine: ShakeDetectorEngine, startTimeMs: Long = 0L): Long {
        var t = startTimeMs
        repeat(5) {
            assertFalse(engine.onSample(0f, 0f, 9.81f, t))
            t += 20L
        }
        return t
    }

    @Test
    fun gentleMovementDoesNotTrigger() {
        val engine = ShakeDetectorEngine(initialSensitivity = 0.5f)
        var t = warmUpGravity(engine)

        repeat(20) { i ->
            val gentleAccel = if (i % 2 == 0) 3.0f else -3.0f
            assertFalse(engine.onSample(gentleAccel, 0.5f, 9.81f, t))
            t += 50L
        }
    }

    @Test
    fun singleBumpDoesNotTrigger() {
        val engine = ShakeDetectorEngine(initialSensitivity = 0.5f)
        var t = warmUpGravity(engine)

        // One strong peak alone should not trigger (requires 2 opposing peaks)
        assertFalse(engine.onSample(28f, 0f, 9.81f, t))
        t += 800L
        // After the shake window expires, another single peak should still not trigger
        assertFalse(engine.onSample(-28f, 0f, 9.81f, t))
    }

    @Test
    fun doubleShakeWithinWindowTriggersAndRespectsCooldown() {
        val engine = ShakeDetectorEngine(initialSensitivity = 0.5f)
        var t = warmUpGravity(engine)

        // First shake peak (+X)
        assertFalse(engine.onSample(26f, 0f, 9.81f, t))
        t += 160L
        // Second opposing shake peak (-X) within window -> triggers!
        assertTrue(engine.onSample(-26f, 0f, 9.81f, t))

        // Immediate extra shakes during cooldown must NOT re-trigger
        t += 160L
        assertFalse(engine.onSample(28f, 0f, 9.81f, t))
        t += 160L
        assertFalse(engine.onSample(-28f, 0f, 9.81f, t))

        // After cooldown (> 1100ms), another double shake SHOULD trigger again
        t += 1200L
        assertFalse(engine.onSample(26f, 0f, 9.81f, t))
        t += 180L
        assertTrue(engine.onSample(-26f, 0f, 9.81f, t))
    }

    @Test
    fun sameDirectionBouncesDoNotTrigger() {
        val engine = ShakeDetectorEngine(initialSensitivity = 0.8f)
        var t = warmUpGravity(engine)

        // Two impacts in the same direction (+Z / mattress bounce without opposite reversal)
        assertFalse(engine.onSample(0f, 0f, 34f, t))
        t += 160L
        assertFalse(engine.onSample(0f, 0f, 34f, t))
        t += 160L
        assertFalse(engine.onSample(0f, 0f, 32f, t))
    }

    @Test
    fun droppingPhoneOntoBedWithBounceDoesNotTrigger() {
        val engine = ShakeDetectorEngine(initialSensitivity = 0.8f)
        var t = warmUpGravity(engine)

        // 1. Sustained free-fall (~140 ms at ~0.5 m/s² total acceleration)
        repeat(8) {
            assertFalse(engine.onSample(0.2f, -0.3f, 0.3f, t))
            t += 20L
        }

        // 2. Mattress landing impact (+28 m/s² along Z)
        assertFalse(engine.onSample(2f, 1f, 34f, t))
        t += 160L

        // 3. Mattress rebound in opposite direction (-25 m/s² along Z) -> still locked out!
        assertFalse(engine.onSample(-2f, -1f, -22f, t))
        t += 180L

        // 4. Secondary settling bounce -> still locked out!
        assertFalse(engine.onSample(1f, 0f, 28f, t))

        // 5. After lockout expires (> 900 ms) and gravity settles, intentional shake works again!
        t += 1000L
        t = warmUpGravity(engine, startTimeMs = t)
        assertFalse(engine.onSample(26f, 0f, 9.81f, t))
        t += 160L
        assertTrue(engine.onSample(-26f, 0f, 9.81f, t))
    }

    @Test
    fun briefZeroCrossingDoesNotPreventIntentionalShake() {
        val engine = ShakeDetectorEngine(initialSensitivity = 0.6f)
        var t = warmUpGravity(engine)

        // Single brief 20 ms near-zero sample (NOT sustained free-fall)
        assertFalse(engine.onSample(0f, 0f, 1.5f, t))
        t += 20L
        // Immediately followed by intentional back-and-forth shake -> SHOULD trigger
        assertFalse(engine.onSample(26f, 0f, 9.81f, t))
        t += 160L
        assertTrue(engine.onSample(-26f, 0f, 9.81f, t))
    }

    @Test
    fun higherSensitivityLowersThreshold() {
        val lowSens = ShakeDetectorEngine(initialSensitivity = 0.0f)
        val highSens = ShakeDetectorEngine(initialSensitivity = 1.0f)

        assertTrue(highSens.currentThresholdMps2() < lowSens.currentThresholdMps2())

        // A moderate shake (~16 m/s² linear) triggers high sensitivity but not low sensitivity
        var tLow = warmUpGravity(lowSens)
        assertFalse(lowSens.onSample(16f, 0f, 9.81f, tLow))
        tLow += 180L
        assertFalse(lowSens.onSample(-16f, 0f, 9.81f, tLow))

        var tHigh = warmUpGravity(highSens)
        assertFalse(highSens.onSample(16f, 0f, 9.81f, tHigh))
        tHigh += 180L
        assertTrue(highSens.onSample(-16f, 0f, 9.81f, tHigh))
    }

    @Test
    fun calibrationMapsGentleShakeToHighSensitivityAndStrongShakeToLow() {
        val gentleSensitivity = ShakeDetectorEngine.sensitivityForPeakMps2(12.0f)
        val mediumSensitivity = ShakeDetectorEngine.sensitivityForPeakMps2(20.0f)
        val strongSensitivity = ShakeDetectorEngine.sensitivityForPeakMps2(30.0f)

        assertTrue(gentleSensitivity > 0.9f)
        assertTrue(mediumSensitivity in 0.4f..0.7f)
        assertTrue(strongSensitivity < 0.1f)
    }

    @Test
    fun calibratedSensitivityReliablyTriggersAtMeasuredForce() {
        val measuredPeak = 18.0f
        val calibrated = ShakeDetectorEngine.sensitivityForPeakMps2(measuredPeak)
        val engine = ShakeDetectorEngine(initialSensitivity = calibrated)

        // Because of the 15% safety margin, threshold must be strictly below the user's measured peak
        assertTrue(engine.currentThresholdMps2() < measuredPeak)
    }
}
