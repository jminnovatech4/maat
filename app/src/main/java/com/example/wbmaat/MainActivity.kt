package com.example.wbmaat

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.runtime.livedata.observeAsState

class MainActivity : ComponentActivity() {

    private val permissions = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        // Background location (Android 10+). You still must guide users to grant it in Settings after first grant.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
        // Notifications (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private val requestPerms =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
            // if fine location granted, we can start service
            if (hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) {
                startTrackingService()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Read existing CSV once for initial UI
        val initialHistory = readCsvData(this)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val currentSpeed by SpeedDataManager.currentSpeed.observeAsState(0.0)
                    var isTracking by remember { mutableStateOf(false) }
                    var showHistory by remember { mutableStateOf(false) }
                    var history by remember { mutableStateOf(initialHistory) }

                    // Update history whenever speed changes (appends in service)
                    LaunchedEffect(currentSpeed) {
                        history = readCsvData(this@MainActivity)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Current Speed: ${"%.2f".format(currentSpeed)} km/h",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Spacer(Modifier.height(16.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(onClick = {
                                if (!isTracking) {
                                    if (hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) {
                                        startTrackingService()
                                        isTracking = true
                                    } else {
                                        requestPerms.launch(permissions.toTypedArray())
                                    }
                                } else {
                                    stopTrackingService()
                                    isTracking = false
                                }
                            }) {
                                Text(if (isTracking) "Stop Tracking" else "Start Tracking")
                            }

                            Spacer(Modifier.width(12.dp))

                            Button(onClick = { showHistory = !showHistory }) {
                                Text(if (showHistory) "Hide History" else "Show History")
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        if (showHistory) {
                            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                                items(history) { line ->
                                    Text(line)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun hasPermission(p: String): Boolean =
        ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

    private fun startTrackingService() {
        val intent = Intent(this, SpeedService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopTrackingService() {
        stopService(Intent(this, SpeedService::class.java))
    }
}
