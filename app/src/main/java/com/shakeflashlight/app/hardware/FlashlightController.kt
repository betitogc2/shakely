package com.shakeflashlight.app.hardware

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FlashlightController(context: Context) {

    private val appContext = context.applicationContext
    private val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var torchCameraId: String? = findTorchCameraId()

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val _hasFlash = MutableStateFlow(torchCameraId != null)
    val hasFlash: StateFlow<Boolean> = _hasFlash.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                _isTorchOn.value = enabled
                _lastError.value = null
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == torchCameraId) {
                _isTorchOn.value = false
                _lastError.value = appContext.getString(com.shakeflashlight.app.R.string.error_torch_in_use)
            }
        }
    }

    init {
        cameraManager.registerTorchCallback(torchCallback, mainHandler)
    }

    private fun findTorchCameraId(): String? {
        return try {
            val ids = cameraManager.cameraIdList
            // Prefer back-facing camera with flash
            val backFlashId = ids.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlashUnit = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlashUnit && isBack
            }
            backFlashId ?: ids.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: CameraAccessException) {
            _lastError.value = appContext.getString(com.shakeflashlight.app.R.string.error_camera_access)
            null
        }
    }

    fun setTorch(enabled: Boolean): Boolean {
        if (torchCameraId == null) {
            torchCameraId = findTorchCameraId()
            _hasFlash.value = torchCameraId != null
        }
        val cameraId = torchCameraId ?: run {
            _lastError.value = appContext.getString(com.shakeflashlight.app.R.string.error_no_led)
            return false
        }

        return try {
            cameraManager.setTorchMode(cameraId, enabled)
            _isTorchOn.value = enabled
            _lastError.value = null
            true
        } catch (e: CameraAccessException) {
            _lastError.value = appContext.getString(com.shakeflashlight.app.R.string.error_toggle_failed)
            false
        } catch (e: IllegalArgumentException) {
            _lastError.value = appContext.getString(com.shakeflashlight.app.R.string.error_flash_unavailable)
            false
        }
    }

    fun toggle(): Boolean {
        return setTorch(!_isTorchOn.value)
    }

    fun clearError() {
        _lastError.value = null
    }

    fun release() {
        cameraManager.unregisterTorchCallback(torchCallback)
    }
}
