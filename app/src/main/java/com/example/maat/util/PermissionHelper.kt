package com.example.maat.utils

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

object PermissionHelper {

    fun checkAndRequestAll(
        activity: Activity,
        onAllGranted: () -> Unit
    ) {

        // 1️⃣ Foreground location (MANDATORY)
        if (!hasPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION)) {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                REQ_LOCATION
            )
            return
        }

        // 2️⃣ Notification permission (Android 13+)
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasPermission(activity, Manifest.permission.POST_NOTIFICATIONS)
        ) {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                REQ_NOTIFICATION
            )
            return
        }

        // 3️⃣ Background location (Android 10+)


        // ✅ ALL PERMISSIONS GRANTED
        onAllGranted()
    }

    fun handleResult(
        activity: Activity,
        requestCode: Int,
        grantResults: IntArray,
        onAllGranted: () -> Unit
    ) {
        if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            checkAndRequestAll(activity, onAllGranted)
        }
    }

    private fun hasPermission(activity: Activity, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(
            activity,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    private const val REQ_LOCATION = 1001
    private const val REQ_NOTIFICATION = 1002
}
