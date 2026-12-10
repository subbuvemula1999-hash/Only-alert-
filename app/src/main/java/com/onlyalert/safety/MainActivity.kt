
package com.onlyalert.safety

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "OnlyAlertMain"
        private const val REQUEST_PERMISSIONS = 101
    }

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)

        setContentView(webView)

        setupWebView()

        webView.loadUrl("file:///android_asset/index.html")

        requestAppPermissions()
    }

    private fun setupWebView() {

        webView.settings.apply {

            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            setGeolocationEnabled(true)

            allowFileAccess = true
            allowContentAccess = true

            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false

            mediaPlaybackRequiresUserGesture = true

            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
        }

        webView.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {

                val url = request?.url ?: return false

                val scheme = url.scheme ?: return false

                if (
                    scheme == "tel" ||
                    scheme == "sms" ||
                    scheme == "mailto" ||
                    url.toString().startsWith("https://wa.me/") ||
                    url.toString().startsWith("https://www.google.com/maps") ||
                    url.toString().startsWith("https://maps.google.com/")
                ) {

                    try {
                        startActivity(
                            Intent(Intent.ACTION_VIEW, url)
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "Cannot open external link", e)
                    }

                    return true
                }

                return false
            }
        }

        webView.webChromeClient = object : WebChromeClient() {

            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?
            ) {

                val trustedOrigin =
                    origin?.startsWith("file://") == true

                val locationGranted =
                    hasLocationPermission()

                callback?.invoke(
                    origin,
                    trustedOrigin && locationGranted,
                    false
                )
            }

            override fun onPermissionRequest(
                request: PermissionRequest?
            ) {

                request ?: return

                runOnUiThread {

                    val trustedOrigin =
                        request.origin.toString().startsWith("file://")

                    val permissionsGranted = request.resources.all {
                        when (it) {

                            PermissionRequest.RESOURCE_VIDEO_CAPTURE ->
                                ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED

                            PermissionRequest.RESOURCE_AUDIO_CAPTURE ->
                                ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED

                            else -> false
                        }
                    }

                    if (trustedOrigin && permissionsGranted) {
                        request.grant(request.resources)
                    } else {
                        request.deny()
                    }
                }
            }
        }
    }

    private fun requestAppPermissions() {

        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.SEND_SMS,
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(
                Manifest.permission.POST_NOTIFICATIONS
            )
        }

        val missingPermissions = permissions.filter {
            ContextCompat.checkSelfPermission(
                this,
                it
            ) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {

            ActivityCompat.requestPermissions(
                this,
                missingPermissions.toTypedArray(),
                REQUEST_PERMISSIONS
            )

        } else {

            startProtectionService()
        }
    }

    private fun hasLocationPermission(): Boolean {

        val fine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fine || coarse
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {

        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == REQUEST_PERMISSIONS) {

            if (hasLocationPermission()) {
                startProtectionService()
            } else {
                Log.e(TAG, "Location permission not granted")
            }
        }
    }

    private fun startProtectionService() {

        if (!hasLocationPermission()) {
            Log.e(TAG, "Cannot start location protection")
            return
        }

        val prefs = getSharedPreferences(
            "only_alert_prefs",
            MODE_PRIVATE
        )

        prefs.edit()
            .putBoolean("protection_enabled", true)
            .apply()

        val serviceIntent = Intent(
            this,
            OnlyAlertForegroundService::class.java
        )

        try {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

                ContextCompat.startForegroundService(
                    this,
                    serviceIntent
                )

            } else {

                startService(serviceIntent)
            }

        } catch (e: Exception) {

            Log.e(TAG, "Service start failed", e)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {

        if (
            this::webView.isInitialized &&
            webView.canGoBack()
        ) {

            webView.goBack()

        } else {

            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    override fun onDestroy() {

        if (this::webView.isInitialized) {
            webView.stopLoading()
            webView.destroy()
        }

        super.onDestroy()
    }
}
