package com.example.wbmaat

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.content.Intent
import android.util.Log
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
import android.widget.Toast

class MainActivity : ComponentActivity() {
    private lateinit var db: VehicleDatabase
    private val permissions = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // ===== Permission request launcher =====
    private val requestPerms =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val fineLocationGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
            if (fineLocationGranted) {
                startTrackingService()
            } else {
                // Ask again automatically until granted
                checkAndRequestPermissions()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val savedVehicle = prefs.getString("vehicle_no", null)
        val savedMobile = prefs.getString("mobile_no", null)
        val isSync = prefs.getString("isSync", null)

        // Request permissions immediately on app start
        checkAndRequestPermissions()

        // Read existing CSV once for initial UI
        val initialHistory = readCsvData(this)
        db = VehicleDatabase.getDatabase(this)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val currentSpeed by SpeedDataManager.currentSpeed.observeAsState(0.0)
                    var isTracking by remember { mutableStateOf(hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) }
                    var showHistory by remember { mutableStateOf(false) }
                    var history by remember { mutableStateOf(initialHistory) }

                    LaunchedEffect(currentSpeed) {
                        history = readCsvData(this@MainActivity)
                        Log.e("UploadError", "$history")
                    }

                    if (!savedVehicle.isNullOrBlank() && !savedMobile.isNullOrBlank()) {
                        fetchVehicleDetails(savedVehicle) { success, dataOrMsg ->
                            if (success) {
                                val result = dataOrMsg as Map<String, Any>


                                prefs.edit()
                                    .putString("vehicle_no", result["vehicle_no"].toString())
                                    .putString("isSync",result["sync"].toString())
                                    .apply()
                                Log.d("API", "✅ vehicle details Get successfull")
                            } else {
                                Log.d("API", "✅ vehicle details Get API: $dataOrMsg")

                            }
                        }


                        HomeScreen(savedVehicle, savedMobile)

                        // ✅ Auto upload when home is loaded
                        uploadSpeedLogs(this, savedVehicle) { success, message ->
                            runOnUiThread {
                               // Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        VehicleNumberForm()
                    }




                }
            }
        }
    }

    // ===== Permission check & request =====
    private fun checkAndRequestPermissions() {
        if (!hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) {
            requestPerms.launch(permissions.toTypedArray())
        } else {
            startTrackingService()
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
