package com.example.carlauncher

import android.app.*
import android.content.Intent
import android.location.*
import android.os.Bundle
import android.os.IBinder

/** Counts GPS distance and driving time, even while Maps is open. */
class TripService : Service(), LocationListener {
    private var last: Location? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("trip", "Trip", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, "trip").setContentTitle("Tracking trip")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation).build())
        try {
            getSystemService(LocationManager::class.java)
                .requestLocationUpdates(LocationManager.GPS_PROVIDER, 3000L, 10f, this)
        } catch (e: Exception) { stopSelf() }
    }

    override fun onLocationChanged(l: Location) {
        if (l.accuracy > 30) return
        val prev = last
        last = l
        if (prev == null || l.speed < 1.5f) return
        val p = getSharedPreferences("car", MODE_PRIVATE)
        val m = prev.distanceTo(l)
        val e = p.edit()
        for (key in listOf("trip", "total", "d" + stamp("yyyyMMdd"), "m" + stamp("yyyyMM")))
            e.putFloat(key, p.getFloat(key, 0f) + m)
        val gap = l.time - prev.time
        if (gap in 1..30000) e.putLong("tripMs", p.getLong("tripMs", 0L) + gap)
        e.apply()
    }

    private fun stamp(f: String) = java.text.SimpleDateFormat(f, java.util.Locale.US).format(java.util.Date())
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}
    @Deprecated("Needed on old Android") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
    override fun onBind(i: Intent?): IBinder? = null
    override fun onDestroy() { getSystemService(LocationManager::class.java).removeUpdates(this) }
}
