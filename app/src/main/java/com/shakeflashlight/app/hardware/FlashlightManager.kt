package com.shakeflashlight.app.hardware

import com.shakeflashlight.app.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Coordinates the flashlight hardware, haptic feedback, auto-off countdown timer,
 * and background service state as a single source of truth shared between the UI and Service.
 */
class FlashlightManager(
    private val flashlightController: FlashlightController,
    private val hapticFeedbackHelper: HapticFeedbackHelper,
    private val preferencesRepository: PreferencesRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    val isTorchOn: StateFlow<Boolean> = flashlightController.isTorchOn
    val hasFlash: StateFlow<Boolean> = flashlightController.hasFlash
    val lastError: StateFlow<String?> = flashlightController.lastError
    val settings = preferencesRepository.settings

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    /**
     * When true, the user is calibrating shake sensitivity and background shake toggles are paused.
     */
    private val _isCalibrating = MutableStateFlow(false)
    val isCalibrating: StateFlow<Boolean> = _isCalibrating.asStateFlow()

    /**
     * Remaining seconds until auto-off turns off the torch, or `null` when no timer is active.
     */
    private val _remainingAutoOffSeconds = MutableStateFlow<Int?>(null)
    val remainingAutoOffSeconds: StateFlow<Int?> = _remainingAutoOffSeconds.asStateFlow()

    private var autoOffJob: Job? = null

    init {
        scope.launch {
            isTorchOn.collect { enabled ->
                if (enabled) {
                    val autoOff = preferencesRepository.settings.value.autoOffSeconds
                    if (autoOff > 0 && autoOffJob?.isActive != true) {
                        startAutoOffTimer(autoOff)
                    }
                } else {
                    cancelAutoOffTimer()
                }
            }
        }
    }

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    fun setCalibrating(calibrating: Boolean) {
        _isCalibrating.value = calibrating
    }

    fun toggleFlashlight(vibrate: Boolean = true): Boolean {
        val targetState = !isTorchOn.value
        return setFlashlight(targetState, vibrate = vibrate)
    }

    fun setFlashlight(enabled: Boolean, vibrate: Boolean = true): Boolean {
        val changed = flashlightController.setTorch(enabled)
        if (changed) {
            if (vibrate && preferencesRepository.settings.value.vibrationEnabled) {
                hapticFeedbackHelper.vibrateForToggle(turnedOn = enabled)
            }
            if (enabled) {
                val autoOff = preferencesRepository.settings.value.autoOffSeconds
                if (autoOff > 0) {
                    startAutoOffTimer(autoOff)
                } else {
                    cancelAutoOffTimer()
                }
            } else {
                cancelAutoOffTimer()
            }
        }
        return changed
    }

    fun updateAutoOffSeconds(seconds: Int) {
        preferencesRepository.setAutoOffSeconds(seconds)
        if (isTorchOn.value) {
            if (seconds > 0) {
                startAutoOffTimer(seconds)
            } else {
                cancelAutoOffTimer()
            }
        }
    }

    fun resetAutoOffTimer() {
        val seconds = preferencesRepository.settings.value.autoOffSeconds
        if (isTorchOn.value && seconds > 0) {
            startAutoOffTimer(seconds)
        }
    }

    fun clearError() {
        flashlightController.clearError()
    }

    private fun startAutoOffTimer(totalSeconds: Int) {
        autoOffJob?.cancel()
        _remainingAutoOffSeconds.value = totalSeconds
        autoOffJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1_000L)
                remaining--
                _remainingAutoOffSeconds.value = remaining
            }
            _remainingAutoOffSeconds.value = null
            if (isTorchOn.value) {
                setFlashlight(enabled = false, vibrate = true)
            }
        }
    }

    private fun cancelAutoOffTimer() {
        autoOffJob?.cancel()
        autoOffJob = null
        _remainingAutoOffSeconds.value = null
    }
}
