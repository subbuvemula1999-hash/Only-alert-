
package com.onlyalert.safety

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

class BootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "OnlyAlertBoot"
        private const val PREFS_NAME = "only_alert_prefs"
        private const val KEY_PROTECTION_ENABLED = "protection_enabled"
    }

    override fun onReceive(context: Context, intent: Intent?) {

        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) {
            return
        }

        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        // Start service only if user enabled protection
        val protectionEnabled = prefs.getBoolean(
            KEY_PROTECTION_ENABLED,
            false
        )

        if (!protectionEnabled) {
            Log.d(TAG, "Protection is disabled")
            return
        }

        val serviceIntent = Intent(
            context,
            OnlyAlertForegroundService::class.java
        )

        try {
            ContextCompat.startForegroundService(
                context,
                serviceIntent
            )

            Log.d(TAG, "Only Alert service start requested")

        } catch (e: Exception) {

            Log.e(
                TAG,
                "Unable to start Only Alert service",
                e
            )
        }
    }
}
