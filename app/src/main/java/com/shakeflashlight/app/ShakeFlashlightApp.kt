package com.shakeflashlight.app

import android.app.Application
import com.shakeflashlight.app.data.PreferencesRepository
import com.shakeflashlight.app.hardware.FlashlightController
import com.shakeflashlight.app.hardware.FlashlightManager
import com.shakeflashlight.app.hardware.HapticFeedbackHelper

class ShakeFlashlightApp : Application() {

    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var flashlightController: FlashlightController
        private set

    lateinit var hapticFeedbackHelper: HapticFeedbackHelper
        private set

    lateinit var flashlightManager: FlashlightManager
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
        flashlightController = FlashlightController(this)
        hapticFeedbackHelper = HapticFeedbackHelper(this)
        flashlightManager = FlashlightManager(
            flashlightController = flashlightController,
            hapticFeedbackHelper = hapticFeedbackHelper,
            preferencesRepository = preferencesRepository
        )
    }

    override fun onTerminate() {
        flashlightController.release()
        super.onTerminate()
    }
}
