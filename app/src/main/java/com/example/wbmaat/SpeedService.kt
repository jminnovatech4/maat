package com.example.wbmaat

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*
import androidx.lifecycle.MutableLiveData
import com.google.android.gms.location.FusedLocationProviderClient

object SpeedDataManager {
    // km/h exposed to UI
    val currentSpeed: MutableLiveData<Double> = MutableLiveData(0.0)
}

class SpeedService : Service() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    private val channelId = "wbmaat_speed_channel"
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        // Foreground immediately (required)
        startForeground(1, buildNotification("Tracking speed in background"))

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            2_000L
        )
            .setMinUpdateIntervalMillis(1_000L)
            .setMinUpdateDistanceMeters(0f)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (loc in result.locations) {
                    handleLocation(loc)
                }
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(request, locationCallback, mainLooper)
        } catch (se: SecurityException) {
            // Missing permissions; stop service gracefully
            stopSelf()
        }
    }

    private fun handleLocation(location: Location) {
        val speedKmH = (location.speed * 3.6) // m/s → km/h (Double)
        SpeedDataManager.currentSpeed.postValue(speedKmH)

        val now = dateFmt.format(Date())
        val line = "$now,${"%.6f".format(location.latitude)},${"%.6f".format(location.longitude)},${"%.2f".format(speedKmH)}"
        appendCsv(line)
    }

    private fun appendCsv(line: String) {
        val file = File(getExternalFilesDir(null), "speed_log.csv")
        val newFile = !file.exists()
        FileWriter(file, true).use { fw ->
            if (newFile) {
                fw.appendLine("time,lat,lon,speed_kmh")
            }
            fw.appendLine(line)
        }
    }

    private fun buildNotification(content: String): Notification {
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("WBMAAT Speed Tracker")
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                channelId,
                "WBMAAT Speed",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try { fusedLocationClient.removeLocationUpdates(locationCallback) } catch (_: Exception) {}
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
