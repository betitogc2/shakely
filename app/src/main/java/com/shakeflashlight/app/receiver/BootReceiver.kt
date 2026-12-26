package com.shakeflashlight.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shakeflashlight.app.data.PreferencesRepository
import com.shakeflashlight.app.service.ShakeFlashlightService

/**
 * Optionally restarts the background shake detection service when the device boots.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            val prefs = PreferencesRepository(context)
            val settings = prefs.settings.value
            if (settings.startOnBoot && settings.shakeDetectionEnabled) {
                ShakeFlashlightService.start(context)
            }
        }
    }
}
