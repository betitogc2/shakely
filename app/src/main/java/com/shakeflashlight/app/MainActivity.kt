package com.shakeflashlight.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.shakeflashlight.app.service.ShakeFlashlightService
import com.shakeflashlight.app.ui.FlashlightScreen
import com.shakeflashlight.app.ui.theme.ShakeFlashlightTheme

class MainActivity : ComponentActivity() {

    private lateinit var app: ShakeFlashlightApp
    private var hasNotificationPermission by mutableStateOf(true)

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (app.preferencesRepository.settings.value.shakeDetectionEnabled) {
            ShakeFlashlightService.start(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        app = application as ShakeFlashlightApp
        refreshNotificationPermissionState()

        // Automatically start foreground service if enabled in preferences
        if (app.preferencesRepository.settings.value.shakeDetectionEnabled &&
            !app.flashlightManager.isServiceRunning.value
        ) {
            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                ShakeFlashlightService.start(this)
            }
        }

        setContent {
            ShakeFlashlightTheme {
                val isTorchOn by app.flashlightManager.isTorchOn.collectAsState()
                val hasFlash by app.flashlightManager.hasFlash.collectAsState()
                val isServiceRunning by app.flashlightManager.isServiceRunning.collectAsState()
                val remainingAutoOff by app.flashlightManager.remainingAutoOffSeconds.collectAsState()
                val lastError by app.flashlightManager.lastError.collectAsState()
                val settings by app.preferencesRepository.settings.collectAsState()

                FlashlightScreen(
                    isTorchOn = isTorchOn,
                    hasFlash = hasFlash,
                    isServiceRunning = isServiceRunning,
                    remainingAutoOffSeconds = remainingAutoOff,
                    lastError = lastError,
                    needsNotificationPermission = !hasNotificationPermission,
                    settings = settings,
                    onToggleTorch = {
                        app.flashlightManager.toggleFlashlight(vibrate = true)
                    },
                    onToggleShakeDetection = { enabled ->
                        app.preferencesRepository.setShakeDetectionEnabled(enabled)
                        if (enabled) {
                            ShakeFlashlightService.start(this)
                        } else {
                            ShakeFlashlightService.stop(this)
                        }
                    },
                    onSensitivityChange = { newValue ->
                        app.preferencesRepository.setSensitivity(newValue)
                    },
                    onCalibrationActiveChanged = { active ->
                        app.flashlightManager.setCalibrating(active)
                    },
                    onValidShakeCaptured = {
                        if (app.preferencesRepository.settings.value.vibrationEnabled) {
                            app.hapticFeedbackHelper.vibrateForToggle(turnedOn = true)
                        }
                    },
                    onAutoOffChange = { seconds ->
                        app.flashlightManager.updateAutoOffSeconds(seconds)
                    },
                    onResetAutoOffTimer = {
                        app.flashlightManager.resetAutoOffTimer()
                    },
                    onTogglePocketDetection = { enabled ->
                        app.preferencesRepository.setPocketDetectionEnabled(enabled)
                    },
                    onToggleVibration = { enabled ->
                        app.preferencesRepository.setVibrationEnabled(enabled)
                    },
                    onToggleStartOnBoot = { enabled ->
                        app.preferencesRepository.setStartOnBoot(enabled)
                    },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onOpenBatterySettings = {
                        openBatteryOptimizationSettings()
                    },
                    onDismissError = {
                        app.flashlightManager.clearError()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshNotificationPermissionState()
    }

    private fun refreshNotificationPermissionState() {
        hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun openBatteryOptimizationSettings() {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }
}
