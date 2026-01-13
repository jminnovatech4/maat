package com.example.maat.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.maat.system.SpeedService
import com.example.maat.ui.screen.DashboardScreen
import kotlinx.coroutines.delay

@Composable
fun DashboardScreenFromPrefs() {

    val context = LocalContext.current

    // 🔔 ASK NOTIFICATION PERMISSION (ONCE, AFTER UI IS STABLE)
    LaunchedEffect("ask_notification_once") {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            delay(500) // ✅ UI fully rendered
            (context as Activity).requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                2001
            )
        }
    }

    // 📍 START SERVICE IF LOCATION GRANTED
    LaunchedEffect(Unit) {

        val hasFine =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val hasCoarse =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            val intent = Intent(context, SpeedService::class.java)
            ContextCompat.startForegroundService(context, intent)
        } else {
            Log.w("Dashboard", "Location permission not granted – service not started")
        }
    }

    // 🚗 LOAD USER DATA
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    val vehicleNo = prefs.getString("vehicle_no", "") ?: ""
    val mobileNo = prefs.getString("mobile_no", "") ?: ""

    DashboardScreen(vehicleNo, mobileNo)
}
