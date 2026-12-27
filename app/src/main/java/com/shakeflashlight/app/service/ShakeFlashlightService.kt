package com.shakeflashlight.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.shakeflashlight.app.MainActivity
import com.shakeflashlight.app.R
import com.shakeflashlight.app.ShakeFlashlightApp
import com.shakeflashlight.app.sensor.AccelerometerShakeListener
import com.shakeflashlight.app.sensor.PocketDetectionMath
import com.shakeflashlight.app.sensor.ProximityPocketGuard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Foreground service that listens to the accelerometer continuously so the user
 * can toggle the flashlight by shaking the phone in the background or with the screen off.
 */
class ShakeFlashlightService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var app: ShakeFlashlightApp
    private lateinit var notificationManager: NotificationManager
    private lateinit var shakeListener: AccelerometerShakeListener
    private lateinit var pocketGuard: ProximityPocketGuard

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        app = application as ShakeFlashlightApp
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()

        pocketGuard = ProximityPocketGuard(this)

        shakeListener = AccelerometerShakeListener(
            context = this,
            initialSensitivity = app.preferencesRepository.settings.value.sensitivity,
            onShakeDetected = {
                if (app.flashlightManager.isCalibrating.value) {
                    return@AccelerometerShakeListener
                }
                val suppress = PocketDetectionMath.shouldSuppressShake(
                    isTorchCurrentlyOn = app.flashlightManager.isTorchOn.value,
                    pocketDetectionEnabled = app.preferencesRepository.settings.value.pocketDetectionEnabled,
                    isProximityCovered = pocketGuard.isInPocket
                )
                if (!suppress) {
                    app.flashlightManager.toggleFlashlight(vibrate = true)
                }
            }
        )

        acquireWakeLock()
        shakeListener.start()
        if (app.preferencesRepository.settings.value.pocketDetectionEnabled) {
            pocketGuard.start()
        }
        app.flashlightManager.setServiceRunning(true)

        // Keep shake sensitivity and pocket guard synchronized with user preferences
        serviceScope.launch {
            app.preferencesRepository.settings.collect { settings ->
                shakeListener.updateSensitivity(settings.sensitivity)
                if (settings.pocketDetectionEnabled) {
                    pocketGuard.start()
                } else {
                    pocketGuard.stop()
                }
            }
        }

        // Keep notification text and toggle button synchronized with torch & countdown
        serviceScope.launch {
            combine(
                app.flashlightManager.isTorchOn,
                app.flashlightManager.remainingAutoOffSeconds
            ) { torchOn, remainingSeconds ->
                torchOn to remainingSeconds
            }.collect { (torchOn, remainingSeconds) ->
                notificationManager.notify(
                    NOTIFICATION_ID,
                    buildNotification(torchOn = torchOn, remainingSeconds = remainingSeconds)
                )
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_TORCH -> {
                app.flashlightManager.toggleFlashlight(vibrate = true)
            }

            ACTION_STOP -> {
                app.preferencesRepository.setShakeDetectionEnabled(false)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val notification = buildNotification(
            torchOn = app.flashlightManager.isTorchOn.value,
            remainingSeconds = app.flashlightManager.remainingAutoOffSeconds.value
        )

        val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            foregroundServiceType
        )

        return START_STICKY
    }

    override fun onDestroy() {
        shakeListener.stop()
        pocketGuard.stop()
        releaseWakeLock()
        app.flashlightManager.setServiceRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun acquireWakeLock() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Shakely::ShakeSensorWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { lock ->
            if (lock.isHeld) {
                lock.release()
            }
        }
        wakeLock = null
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildNotification(torchOn: Boolean, remainingSeconds: Int?): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = Intent(this, ShakeFlashlightService::class.java).apply {
            action = ACTION_TOGGLE_TORCH
        }
        val togglePendingIntent = PendingIntent.getService(
            this,
            REQUEST_TOGGLE_TORCH,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, ShakeFlashlightService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            REQUEST_STOP_SERVICE,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (torchOn) {
            getString(R.string.notification_title_on)
        } else {
            getString(R.string.notification_title_off)
        }

        val contentText = if (torchOn && remainingSeconds != null) {
            val mins = remainingSeconds / 60
            val secs = remainingSeconds % 60
            val formattedTime = "%02d:%02d".format(mins, secs)
            getString(R.string.notification_text_auto_off, formattedTime)
        } else if (torchOn) {
            getString(R.string.notification_text_on)
        } else {
            getString(R.string.notification_text_off)
        }

        val toggleActionLabel = if (torchOn) {
            getString(R.string.notification_action_turn_off)
        } else {
            getString(R.string.notification_action_turn_on)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_flashlight_notif)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppPendingIntent)
            .addAction(0, toggleActionLabel, togglePendingIntent)
            .addAction(0, getString(R.string.notification_action_stop), stopPendingIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "shake_flashlight_channel"
        private const val NOTIFICATION_ID = 1001

        private const val REQUEST_OPEN_APP = 100
        private const val REQUEST_TOGGLE_TORCH = 101
        private const val REQUEST_STOP_SERVICE = 102

        const val ACTION_START = "com.shakely.flashlight.action.START"
        const val ACTION_TOGGLE_TORCH = "com.shakely.flashlight.action.TOGGLE_TORCH"
        const val ACTION_STOP = "com.shakely.flashlight.action.STOP"

        fun start(context: Context) {
            val intent = Intent(context, ShakeFlashlightService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, ShakeFlashlightService::class.java)
            context.stopService(intent)
        }
    }
}
