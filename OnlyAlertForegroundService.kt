package com.onlyalert.safety

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.telephony.SmsManager
import kotlin.math.sqrt

class OnlyAlertForegroundService : Service(), SensorEventListener {
    private var sensorManager: SensorManager? = null
    private var lastTriggerTime = 0L
    private var firstShakeTime = 0L
    private var shakeCount = 0

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    private fun startForegroundNotification() {
        val channelId = "only_alert_channel"
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel(
                    channelId,
                    "Only Alert Protection",
                    NotificationManager.IMPORTANCE_LOW
                )
                getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
            }
            val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, channelId)
                    .setContentTitle("Only Alert Active")
                    .setContentText("Shake-to-SOS protection is running")
                    .setSmallIcon(android.R.drawable.ic_dialog_alert)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
                    .setContentTitle("Only Alert Active")
                    .setSmallIcon(android.R.drawable.ic_dialog_alert)
                    .build()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(1, notif)
            }
        } catch (_: Exception) {}
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val g = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        val now = System.currentTimeMillis()

        if (g > 4.0f) {
            if (now - firstShakeTime > 1500L) {
                shakeCount = 1
                firstShakeTime = now
            } else if (now - firstShakeTime > 200L) {
                shakeCount++
                if (shakeCount >= 2 && now - lastTriggerTime > 8000L) {
                    lastTriggerTime = now
                    shakeCount = 0
                    triggerBackgroundSos()
                }
            }
        }
    }

    private fun triggerBackgroundSos() {
        val am = getSystemService(AUDIO_SERVICE) as? AudioManager
        try {
            am?.setStreamVolume(
                AudioManager.STREAM_ALARM,
                am.getStreamMaxVolume(AudioManager.STREAM_ALARM),
                0
            )
        } catch (_: Exception) {}

        Thread {
            try {
                val tone = ToneGenerator(AudioManager.STREAM_ALARM, 100)
                repeat(8) {
                    tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 450)
                    Thread.sleep(500)
                }
                tone.release()
            } catch (_: Exception) {}
        }.start()

        val prefs = getSharedPreferences("only_alert_prefs", MODE_PRIVATE)
        val contacts = (prefs.getString("emergency_contacts", "") ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(20)
            .ifEmpty { listOf("112") }

        val lm = getSystemService(LOCATION_SERVICE) as? LocationManager
        val loc = try {
            lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        } catch (_: SecurityException) {
            null
        }

        val locText = if (loc != null) {
            "https://maps.google.com/?q=${loc.latitude},${loc.longitude}"
        } else {
            "Location unavailable"
        }

        val msg = "ONLY_ALERT_SOS: Shake detected! I need help!\nLocation: $locText"
        val sms = getSystemService(SmsManager::class.java)
        for (num in contacts) {
            try {
                sms?.sendTextMessage(num, null, msg, null, null)
            } catch (_: Exception) {}
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() {
        super.onDestroy()
        sensorManager?.unregisterListener(this)
    }
}
