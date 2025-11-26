package com.example.wbmaat

import android.content.Context
import android.util.Log
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException

fun uploadSpeedLogs(context: Context, vehicleNo: String, onResult: (Boolean, String) -> Unit) {

    val file = File(context.getExternalFilesDir(null), "speed_log.csv")
    if (!file.exists()) {
        onResult(false, "No log file found")
        return
    }

    val lines = file.readLines()
    if (lines.size <= 1) { // only header
        onResult(false, "No data to upload")
        return
    }

    val jsonArray = JSONArray()
    // Skip header (index 0)
    for (i in 1 until lines.size) {
        val parts = lines[i].split(",")
        if (parts.size < 4) continue

        val obj = JSONObject().apply {
            put("vehicle_no", vehicleNo)
            put("time", parts[0])
            put("lat", parts[1])
            put("long", parts[2])
            put("speed", parts[3])
        }
        jsonArray.put(obj)
    }

    val body = jsonArray.toString()
        .toRequestBody("application/json".toMediaTypeOrNull())

    val request = Request.Builder()
        .url("http://wbjssk.emri.in/wbitApi/public/api/vehicle/log")
        .post(body)
        .addHeader("Content-Type", "application/json")
        .addHeader("Accept", "application/json")
        .build()

    Log.d("UploadLogs", "Request JSON: $jsonArray")
    val client = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS) // increase read timeout
        .build()


    client.newCall(request).enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            onResult(false, e.message ?: "Error")
        }

        override fun onResponse(call: Call, response: Response) {
            response.use {
                val responseBody = it.body?.string() ?: ""
                if (it.isSuccessful) {
                    onResult(true, responseBody)
                } else {
                    onResult(false, "Failed: ${it.code}, $responseBody")
                }
            }
        }
    })
}

