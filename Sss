
package com.onlyalert.safety

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.telephony.SmsManager
import android.util.Log
import kotlin.math.sqrt

class OnlyAlertForegroundService : Service(), SensorEventListener {

    companion object {
        private const val TAG = "OnlyAlertService"
        private const val CHANNEL_ID = "only_alert_channel"
        private const val NOTIFICATION_ID = 1
    }

    private var sensorManager: SensorManager? = null
    private var lastTriggerTime = 0L
    private var firstShakeTime = 0L
    private var shakeCount = 0

    override fun onCreate() {
        super.onCreate()

        try {
            startForegroundNotification()

            sensorManager =
                getSystemService(Context.SENSOR_SERVICE) as? SensorManager

            val accelerometer =
                sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

            if (accelerometer != null) {
                sensorManager?.registerListener(
                    this,
                    accelerometer,
                    SensorManager.SENSOR_DELAY_NORMAL
                )
            } else {
                Log.e(TAG, "Accelerometer not available")
            }

        } catch (e: Exception) {
            Log.e(TAG, "Service initialization failed", e)
            stopSelf()
        }
    }

    private fun startForegroundNotification() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Only Alert Protection",
                NotificationManager.IMPORTANCE_LOW
            )

            val manager =
                getSystemService(NotificationManager::class.java)

            manager?.createNotificationChannel(channel)
        }

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("Only Alert Active")
                .setContentText("Shake-to-SOS protection is running")
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setOngoing(true)
                .build()

        } else {

            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Only Alert Active")
                .setContentText("Shake-to-SOS protection is running")
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setOngoing(true)
                .build()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent?) {

        event ?: return

        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        val g = sqrt(x * x + y * y + z * z) /
                SensorManager.GRAVITY_EARTH

        val now = System.currentTimeMillis()

        if (g > 4.0f) {

            if (now - firstShakeTime > 1500L) {

                shakeCount = 1
                firstShakeTime = now

            } else if (now - firstShakeTime > 200L) {

                shakeCount++

                if (
                    shakeCount >= 2 &&
                    now - lastTriggerTime > 8000L
                ) {
                    lastTriggerTime = now
                    shakeCount = 0

                    triggerBackgroundSos()
                }
            }
        }
    }

    private fun triggerBackgroundSos() {

        playAlertTone()

        val prefs = getSharedPreferences(
            "only_alert_prefs",
            Context.MODE_PRIVATE
        )

        val contacts = prefs.getString(
            "emergency_contacts",
            ""
        ) ?: ""

        val numbers = contacts
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(20)

        if (numbers.isEmpty()) {
            Log.e(TAG, "No emergency contacts configured")
            return
        }

        if (
            checkSelfPermission(Manifest.permission.SEND_SMS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            Log.e(TAG, "SMS permission not granted")
            return
        }

        val location = getLastKnownLocation()

        val locationText = if (location != null) {
            "https://maps.google.com/?q=${location.latitude},${location.longitude}"
        } else {
            "Location unavailable"
        }

        val message =
            "ONLY ALERT SOS: I need help! Please contact me. Location: $locationText"

        sendSosMessages(numbers, message)
    }

    private fun getLastKnownLocation(): Location? {

        val hasFineLocation =
            checkSelfPermission(
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val hasCoarseLocation =
            checkSelfPermission(
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (!hasFineLocation && !hasCoarseLocation) {
            Log.e(TAG, "Location permission not granted")
            return null
        }

        val locationManager =
            getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return null

        return try {

            @Suppress("DEPRECATION")
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER
            )

            var bestLocation: Location? = null

            for (provider in providers) {

                try {
                    @Suppress("DEPRECATION")
                    val location =
                        locationManager.getLastKnownLocation(provider)

                    if (
                        location != null &&
                        (
                            bestLocation == null ||
                            location.time > bestLocation.time
                        )
                    ) {
                        bestLocation = location
                    }

                } catch (e: SecurityException) {
                    Log.e(TAG, "Location access denied", e)
                }
            }

            bestLocation

        } catch (e: Exception) {
            Log.e(TAG, "Location error", e)
            null
        }
    }

    private fun sendSosMessages(
        numbers: List<String>,
        message: String
    ) {

        try {

            val smsManager =
                getSystemService(SmsManager::class.java)

            if (smsManager == null) {
                Log.e(TAG, "SMS service unavailable")
                return
            }

            val parts = smsManager.divideMessage(message)

            for (number in numbers) {

                try {

                    if (parts.size > 1) {
                        smsManager.sendMultipartTextMessage(
                            number,
                            null,
                            parts,
                            null,
                            null
                        )
                    } else {
                        smsManager.sendTextMessage(
                            number,
                            null,
                            message,
                            null,
                            null
                        )
                    }

                    Log.d(TAG, "SOS SMS submitted to a contact")

                } catch (e: Exception) {
                    Log.e(TAG, "SMS sending failed", e)
                }
            }

        } catch (e: Exception) {
            Log.e(TAG, "SMS service error", e)
        }
    }

    private fun playAlertTone() {

        Thread {
            var tone: ToneGenerator? = null

            try {
                tone = ToneGenerator(
                    AudioManager.STREAM_ALARM,
                    80
                )

                repeat(5) {
                    tone.startTone(
                        ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD,
                        450
                    )
                    Thread.sleep(600)
                }

            } catch (e: Exception) {
                Log.e(TAG, "Alert tone error", e)

            } finally {
                tone?.release()
            }

        }.start()
    }

    override fun onAccuracyChanged(
        sensor: Sensor?,
        accuracy: Int
    ) {
        // No action required
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {

        sensorManager?.unregisterListener(this)
        sensorManager = null

        super.onDestroy()
    }
}
