package com.example.carlauncher

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper

/**
 * 100% Offline Hardware GPS Speed Manager using LocationManager.
 * Enforces accuracy gating, stationary zero-clamping, and EMA smoothing.
 */
class OfflineGpsSpeedManager(
    private val context: Context,
    private val onSpeedChanged: (Float) -> Unit,
    private val onGpsStatusChanged: (Boolean) -> Unit
) : LocationListener {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var previousSpeed = 0f
    private val alpha = 0.4f // Exponential Moving Average smoothing factor
    private var isTracking = false

    @SuppressLint("MissingPermission")
    fun start() {
        if (isTracking) return
        val hasFine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            onGpsStatusChanged(false)
            return
        }

        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    3000L, // 3 to 5 second interval (3000ms)
                    0f,
                    this,
                    Looper.getMainLooper()
                )
                isTracking = true
                onGpsStatusChanged(true)
            } else {
                onGpsStatusChanged(false)
            }
        } catch (e: Exception) {
            onGpsStatusChanged(false)
        }
    }

    fun stop() {
        if (!isTracking) return
        try {
            locationManager.removeUpdates(this)
        } catch (e: Exception) {
        }
        isTracking = false
    }

    override fun onLocationChanged(location: Location) {
        // 1. Accuracy & Drift Gate: Ignore noisy fixes where accuracy > 15m or no speed
        if (location.accuracy > 15.0f || !location.hasSpeed()) {
            return
        }

        // Convert m/s to km/h
        var rawSpeedKmh = location.speed * 3.6f

        // 2. Stationary Zero-Clamp: Clamp speeds below 3.0 km/h (~0.83 m/s) to 0
        if (rawSpeedKmh < 3.0f) {
            rawSpeedKmh = 0f
        }

        // 3. Exponential Moving Average (EMA) / Low-Pass Filter
        val smoothedSpeed = alpha * rawSpeedKmh + (1 - alpha) * previousSpeed
        previousSpeed = smoothedSpeed

        onSpeedChanged(smoothedSpeed)
        onGpsStatusChanged(true)
    }

    override fun onProviderEnabled(provider: String) {
        if (provider == LocationManager.GPS_PROVIDER) {
            onGpsStatusChanged(true)
        }
    }

    override fun onProviderDisabled(provider: String) {
        if (provider == LocationManager.GPS_PROVIDER) {
            previousSpeed = 0f
            onSpeedChanged(0f)
            onGpsStatusChanged(false)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
}
