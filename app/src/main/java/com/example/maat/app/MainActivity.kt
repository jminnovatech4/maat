package com.example.maat.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.core.content.ContextCompat
import com.example.maat.data.VehicleDatabase
import com.example.maat.system.SpeedService
import com.example.maat.util.PermissionUtils

class MainActivity : ComponentActivity() {

    private lateinit var db: VehicleDatabase

    // 🔑 TWO launchers (required)
    private lateinit var locationLauncher: ActivityResultLauncher<Array<String>>
    private lateinit var notificationLauncher: ActivityResultLauncher<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = VehicleDatabase.getDatabase(this)

        // 1️⃣ LOCATION launcher
        locationLauncher =
            registerForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { result ->
                val locationGranted =
                    result[Manifest.permission.ACCESS_FINE_LOCATION] == true

                if (locationGranted) {
                    startTrackingService()

                    // Ask notification AFTER service start
                    askNotificationPermissionIfNeeded()
                }
            }

        // 2️⃣ NOTIFICATION launcher (Android 13+)
        notificationLauncher =
            registerForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { /* user choice respected */ }

        setContent {
            MaterialTheme {
                AppScaffold(
                    onDashboardReady = {

                        // Ask ONLY when dashboard opens
                        if (!PermissionUtils.hasLocationPermissions(this)) {
                            locationLauncher.launch(
                                PermissionUtils.locationPermissions()
                            )
                        } else {
                            startTrackingService()

                        }
                    }
                )
            }
        }
    }

    // ===============================
    // Helpers
    // ===============================

    private fun askNotificationPermissionIfNeeded() {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PermissionUtils.hasNotificationPermission(this)
        ) {
            notificationLauncher.launch(
                Manifest.permission.POST_NOTIFICATIONS
            )
        }
    }

    private fun startTrackingService() {
        val intent = Intent(this, SpeedService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }
}
