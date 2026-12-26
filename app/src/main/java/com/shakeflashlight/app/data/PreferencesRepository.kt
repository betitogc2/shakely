package com.shakeflashlight.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSettings(
    val shakeDetectionEnabled: Boolean = true,
    /**
     * Sensitivity in [0f, 1f]:
     * 0.0f = baja (requiere agitar fuerte), 1.0f = alta (agitación suave).
     */
    val sensitivity: Float = 0.5f,
    val vibrationEnabled: Boolean = true,
    /**
     * Auto-off duration in seconds. 0 means disabled.
     */
    val autoOffSeconds: Int = 180,
    val pocketDetectionEnabled: Boolean = true,
    val startOnBoot: Boolean = false
)

class PreferencesRepository(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private fun loadSettings(): UserSettings {
        return UserSettings(
            shakeDetectionEnabled = prefs.getBoolean(KEY_SHAKE_ENABLED, true),
            sensitivity = prefs.getFloat(KEY_SENSITIVITY, 0.5f).coerceIn(0f, 1f),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION_ENABLED, true),
            autoOffSeconds = prefs.getInt(KEY_AUTO_OFF_SECONDS, 180),
            pocketDetectionEnabled = prefs.getBoolean(KEY_POCKET_DETECTION, true),
            startOnBoot = prefs.getBoolean(KEY_START_ON_BOOT, false)
        )
    }

    fun setShakeDetectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHAKE_ENABLED, enabled).apply()
        _settings.value = _settings.value.copy(shakeDetectionEnabled = enabled)
    }

    fun setSensitivity(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_SENSITIVITY, clamped).apply()
        _settings.value = _settings.value.copy(sensitivity = clamped)
    }

    fun setVibrationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIBRATION_ENABLED, enabled).apply()
        _settings.value = _settings.value.copy(vibrationEnabled = enabled)
    }

    fun setAutoOffSeconds(seconds: Int) {
        val safeSeconds = seconds.coerceAtLeast(0)
        prefs.edit().putInt(KEY_AUTO_OFF_SECONDS, safeSeconds).apply()
        _settings.value = _settings.value.copy(autoOffSeconds = safeSeconds)
    }

    fun setPocketDetectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_POCKET_DETECTION, enabled).apply()
        _settings.value = _settings.value.copy(pocketDetectionEnabled = enabled)
    }

    fun setStartOnBoot(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_START_ON_BOOT, enabled).apply()
        _settings.value = _settings.value.copy(startOnBoot = enabled)
    }

    companion object {
        private const val PREFS_NAME = "shake_flashlight_prefs"
        private const val KEY_SHAKE_ENABLED = "shake_enabled"
        private const val KEY_SENSITIVITY = "sensitivity"
        private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
        private const val KEY_AUTO_OFF_SECONDS = "auto_off_seconds"
        private const val KEY_POCKET_DETECTION = "pocket_detection_enabled"
        private const val KEY_START_ON_BOOT = "start_on_boot"

        val AUTO_OFF_OPTIONS_SECONDS = listOf(0, 60, 180, 300, 600)
    }
}
