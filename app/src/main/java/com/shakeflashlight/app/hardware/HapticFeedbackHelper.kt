package com.shakeflashlight.app.hardware

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticFeedbackHelper(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun vibrateForToggle(turnedOn: Boolean) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return

        if (turnedOn) {
            // Single crisp pulse when turning ON
            val effect = VibrationEffect.createOneShot(65L, VibrationEffect.DEFAULT_AMPLITUDE)
            v.vibrate(effect)
        } else {
            // Double subtle pulse when turning OFF
            val timings = longArrayOf(0L, 40L, 60L, 40L)
            val amplitudes = intArrayOf(0, 140, 0, 100)
            val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
            v.vibrate(effect)
        }
    }
}
