package com.nabda.couples.service

import android.Manifest
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.IBinder
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.nabda.couples.data.NabdaRepository
import com.nabda.couples.util.NotificationHelper

class LocationTrackingService : Service() {

    private lateinit var fusedClient: FusedLocationProviderClient
    private lateinit var repository: NabdaRepository

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location: Location = result.lastLocation ?: return
            repository.refreshMyDeviceStatus()
            repository.updateMyLocation(
                lat = location.latitude,
                lon = location.longitude,
                accuracy = location.accuracy,
                label = "GPS"
            )
        }
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        repository = NabdaRepository.getInstance(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = NotificationHelper.buildLocationServiceNotification(
            context = this,
            subtitle = "يتم تحديث موقعك وحالة هاتفك تلقائياً لشريكك"
        )
        startForeground(NotificationHelper.LOCATION_SERVICE_NOTIFICATION_ID, notification)

        if (hasLocationPermission()) {
            val intervalMs = (repository.state.value.profile.locationIntervalMinutes.coerceAtLeast(1) * 60_000L)
            val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, intervalMs)
                .setMinUpdateIntervalMillis(30_000L)
                .build()
            try {
                fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
            } catch (_: SecurityException) {
                stopSelf()
            }
        } else {
            stopSelf()
        }

        return START_STICKY
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { fusedClient.removeLocationUpdates(locationCallback) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.nabda.couples.action.START_LOCATION"
        const val ACTION_STOP = "com.nabda.couples.action.STOP_LOCATION"

        fun start(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
