package com.example.maat.ui.screen

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.maat.data.ApiManager
import com.example.maat.system.SpeedService

import com.example.maat.ui.components.OxygenModalPopup
import com.example.maat.ui.components.OxygenSection

import com.example.maat.ui.components.OxygenSection
import com.example.maat.utils.PermissionHelper

// ==========================
// Final integrated HomeScreen + Modal + Upload logic (fixed)
// ==========================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(vehicleNo: String, mobileNo: String) {




    val context = LocalContext.current
    var showModal by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }

    var loadingHistory by remember { mutableStateOf(false) }

    var loadingPending by remember { mutableStateOf(false) }
    var isSync by remember { mutableStateOf<String?>(null) }

    // local helpers to load and update Compose state
    fun loadHistory() {
        loadingHistory = true

    }

    fun loadPending() {
        loadingPending = true

    }

    val activity = context as Activity

    LaunchedEffect(Unit) {
        PermissionHelper.checkAndRequestAll(
            activity = activity,
            onAllGranted = {
                startTrackingService(activity)
            }
        )
    }

// Save vehicle number immediately when HomeScreen opens
    LaunchedEffect("save_vehicle") {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("vehicle_no", vehicleNo).apply()
    }

    // initial load
    LaunchedEffect(Unit) {
//        ApiManager.fetchVehicleList(context) { success, msg ->
//            Log.d("VehicleList", "Loaded = $success")
//        }
//        ApiManager.fetchVendors(context) { success, msg ->
//            Log.d("VendorList", "Vendors loaded = $success")
//        }

        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("vehicle_no", vehicleNo).apply()
        ApiManager.fetchAppControl(context) { success, msg ->
            if (success) {
                Log.d("HomeScreen", "✅ App Control fetched: $msg")
            } else {
                Log.e("HomeScreen", "❌ Failed: $msg")
            }
        }
       // loadHistory()
        loadPending()

    }

    fetchVehicleDetails(vehicleNo) { success, dataOrMsg ->
        if (success) {
            val result = dataOrMsg as Map<String, Any>
            val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            isSync = result["sync"].toString()
            prefs.edit()
                .putString("vehicle_no", result["vehicle_no"].toString())
                .putString("isSync", result["sync"].toString())
                .apply()
            Log.d("home", "✅ vehicle details Get successfull")
        } else {
            Log.d("home", "vehicle details Get API: $dataOrMsg")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OxygenSection(
            vehicleNo = vehicleNo,
            statusMessage = statusMessage,
            showModal = showModal,
            onShowModal = { showModal = true },
            fetchHistory = { loadHistory() }
        )

        Spacer(Modifier.height(12.dp))

        // Pending images small header
// Pending images small header
        Text("Pending Image Uploads", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))






    }


}



// -------------------- Placeholder UI components used in original project --------------------

fun startTrackingService(activity: Activity) {
    val intent = Intent(activity, SpeedService::class.java)
    ContextCompat.startForegroundService(activity, intent)
}
