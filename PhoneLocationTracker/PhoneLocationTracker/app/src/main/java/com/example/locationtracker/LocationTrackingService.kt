package com.example.locationtracker

import android.Manifest
import android.app.*
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.IBinder
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.google.android.gms.location.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Runs continuously in the background and logs GPS fixes to the local
 * Room database. This works with ZERO network connectivity — GPS itself
 * doesn't need internet or cell signal, only local storage.
 *
 * Android requires a visible (but low-priority) notification for any
 * foreground location service — that's an OS rule, not something this
 * app can opt out of.
 */
class LocationTrackingService : Service() {

    private lateinit var fusedClient: FusedLocationProviderClient
    private lateinit var callback: LocationCallback
    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        startForeground(NOTIF_ID, buildNotification())

        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { saveLocation(it) }
            }
        }
        requestLocationUpdates()
        scheduleSyncOnceOnline()
    }

    private fun requestLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val request = LocationRequest.Builder(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            TimeUnit.MINUTES.toMillis(10) // adjust: shorter = more accurate trail, more battery
        ).setMinUpdateIntervalMillis(TimeUnit.MINUTES.toMillis(5))
            .build()

        fusedClient.requestLocationUpdates(request, callback, mainLooper)
    }

    private fun saveLocation(location: Location) {
        scope.launch {
            val db = LocationDatabase.getInstance(applicationContext)
            db.locationDao().insert(
                LocationEntity(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracyMeters = location.accuracy,
                    timestampMillis = System.currentTimeMillis()
                )
            )
            // Keep the local log from growing forever
            db.locationDao().pruneOlderThan(
                System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)
            )
        }
    }

    /** Queues a sync job that only runs once the device actually has connectivity. */
    private fun scheduleSyncOnceOnline() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<SyncWorker>(1, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "location_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private fun buildNotification(): Notification {
        val channelId = "location_tracking_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Location tracking",
                NotificationManager.IMPORTANCE_MIN // quiet: no sound, minimal visual weight
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.tracking_notification_title))
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        fusedClient.removeLocationUpdates(callback)
    }

    override fun onBind(intent: android.content.Intent?): IBinder? = null

    companion object {
        private const val NOTIF_ID = 42
    }
}
