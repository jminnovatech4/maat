package com.example.wbmaat

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleNumberForm() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var vehicleNo by remember { mutableStateOf("") }
    var mobileNo by remember { mutableStateOf("") }
    var apiOtp by remember { mutableStateOf("") }
    var enteredOtp by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("") }
    var step by remember { mutableStateOf("enter_vehicle") } // states: enter_vehicle, show_vehicle, otp, home

    // Check if already logged in


    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (step) {
            "enter_vehicle" -> {
                Text("Enter Vehicle Number", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(16.dp))
                TextField(
                    value = vehicleNo,
                    onValueChange = { vehicleNo = it },
                    label = { Text("Vehicle Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (vehicleNo.isBlank()) {
                            statusMessage = "Enter vehicle number"
                            return@Button
                        }
                        statusMessage = "Fetching..."
                        fetchVehicleDetails(vehicleNo) { success, dataOrMsg ->
                            if (success) {
                                val result = dataOrMsg as Map<String, Any>
                                vehicleNo = result["vehicle_no"].toString()
                                mobileNo = result["mobile_no"].toString()
                                apiOtp = result["OTP"].toString()
                                step = "show_vehicle"
                                statusMessage = ""
                            } else {
                                statusMessage = "Error: $dataOrMsg"
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Get Vehicle Details")
                }
            }

            "show_vehicle" -> {
                Text("Vehicle Details", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(16.dp))
                Text("Vehicle Number: $vehicleNo")
               // Text("Mobile Number: $mobileNo")
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        sendOtp(mobileNo, apiOtp) // use API OTP
                        step = "otp"
                        val maskedMobile = mobileNo.replaceRange(4, mobileNo.length - 2, "****")

                       statusMessage = "OTP sent to $maskedMobile"
                       // statusMessage = "OTP sent to $mobileNo"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Get OTP")
                }
            }

            "otp" -> {
                Text("Enter OTP", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(16.dp))
                TextField(
                    value = enteredOtp,
                    onValueChange = { enteredOtp = it },
                    label = { Text("OTP") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (enteredOtp == apiOtp) {
                            prefs.edit()
                                .putString("vehicle_no", vehicleNo)
                                .putString("mobile_no", mobileNo)
                                .apply()
                            step = "home"
                            statusMessage = "OTP Verified!"

                        } else {
                            statusMessage = "Invalid OTP"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Verify OTP")
                }
            }

            "home" -> {
                HomeScreen(vehicleNo, mobileNo)

            }
        }

        Spacer(Modifier.height(20.dp))
        if (statusMessage.isNotEmpty()) {
            Text(statusMessage, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
fun fetchVehicleDetails(vehicleNo: String, onResult: (Boolean, Any) -> Unit) {
    val interceptor = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }
    val client = OkHttpClient.Builder()
        .addInterceptor(interceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val url = "http://wbjssk.emri.in/wbitApi/public/api/vehicle?vehicle_no=$vehicleNo"
    val request = Request.Builder().url(url).build()

    Thread {
        val maxRetries = 3
        var attempt = 0
        var success = false
        var lastError: String = "Something went wrong, please try again."

        while (attempt < maxRetries && !success) {
            try {
                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: "No Response"
                if (response.isSuccessful) {
                    val json = JSONObject(body).optJSONObject("data")
                    val result = mutableMapOf<String, Any>()
                    json?.keys()?.forEach { key -> result[key] = json.get(key) }
                    onResult(true, result)
                    success = true
                } else {
                    lastError = "No vehicle details found"
                }
            } catch (e: Exception) {
                lastError = "Server is taking longer to respond (Attempt ${attempt + 1})."
                // Optional: small delay before retry
                Thread.sleep(2000)
            }
            attempt++
        }

        if (!success) {
            onResult(false, lastError)
        }
    }.start()
}

fun sendOtp(mobileNo: String, otp: String) {
    val client = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS) // increase read timeout
        .build()

    val url = "https://pgapi.smartping.ai/fe/api/v1/send" +
            "?username=emrinpg.trans" +
            "&password=8uDy4" +
            "&unicode=false" +
            "&from=WBEMRI" +
            "&to=$mobileNo" +
            "&dltPrincipalEntityId=1501668610000012582" +
            "&dltContentId=1407175016229257145" +
            "&text=OTP ID : $otp - WB EMRI GHS"


    val request = Request.Builder().url(url).build()

    Thread {
        try {
            client.newCall(request).execute()
        } catch (_: IOException) {
        }
    }.start()
}
