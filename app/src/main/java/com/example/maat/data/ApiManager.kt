package com.example.maat.data

import android.content.Context
import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object ApiManager {

    private val interceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val client = OkHttpClient.Builder()
        .addInterceptor(interceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    fun fetchVendors(context: Context, onResult: (Boolean, String) -> Unit) {
        val url = "http://wbjssk.emri.in/wbitApi/public/api/vendor/search" // should return all vendors
        val request = Request.Builder().url(url).build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                val body = response.body?.string()
                Log.d("ApiManager", "Vendor Fetch Response: $body")

                if (!response.isSuccessful || body.isNullOrEmpty()) {
                    onResult(false, "Failed to fetch vendors")
                    return@Thread
                }

                // ✅ Save JSON locally
                saveVendors(context, body)

                onResult(true, body)
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false, e.message ?: "Error")
            }
        }.start()
    }


    // ✅ Fetch Vehicle Details API
    fun fetchVehicleDetails(context: Context, vehicleNo: String, onResult: (Boolean, String) -> Unit) {
        val url = "http://wbjssk.emri.in/wbitApi/public/api/vehicle?vehicle_no=$vehicleNo"
        val request = Request.Builder().url(url).build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                val body = response.body?.string()
                Log.d("ApiManager", "Vehicle API Response: $body")

                if (!response.isSuccessful || body.isNullOrEmpty()) {
                    onResult(false, "Failed to fetch vehicle details")
                    return@Thread
                }

                val json = JSONObject(body)
                val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

                // ✅ Save in local storage
                prefs.edit()
                    .putString("vehicle_no", json.optString("vehicle_no"))
                    .putString("sync", json.optString("sync"))
                    .apply()

                onResult(true, body)
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false, e.message ?: "Error")
            }
        }.start()
    }

    // ✅ Fetch App Control Values (push intervals)
    fun fetchAppControl(context: Context, onResult: (Boolean, String) -> Unit) {
        val url = "http://wbjssk.emri.in/wbitApi/public/api/app-control"
        val request = Request.Builder().url(url).build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                val body = response.body?.string()
                Log.d("ApiManager", "App Control API Response: $body")

                if (!response.isSuccessful || body.isNullOrEmpty()) {
                    onResult(false, "Failed to fetch app control")
                    return@Thread
                }

                val json = JSONObject(body)
                val data = json.optJSONArray("data")?.optJSONObject(0)

                val saveInterval = data?.optLong("push_save_SAVE_INTERVAL_MS", 60000)
                val sendInterval = data?.optLong("push_SEND_INTERVAL_MS", 60000)

                // ⭐ NEW
                val galleryEnabled = data?.optInt("Oxy_Gallery", 0) ?: 0

                val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                prefs.edit()
                    .putLong("push_save_interval", saveInterval ?: 60000)
                    .putLong("push_send_interval", sendInterval ?: 60000)
                    .putInt("oxy_gallery", galleryEnabled)   // ⭐ SAVE GALLERY CONTROL
                    .apply()

                onResult(true, body)
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false, e.message ?: "Error")
            }
        }.start()
    }

    fun isGalleryEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        return prefs.getInt("oxy_gallery", 0) == 1
    }


    fun fetchVehicleList(context: Context, onResult: (Boolean, String) -> Unit) {
        val url = "http://wbjssk.emri.in/wbitApi/public/api/vehicleList/"
        val request = Request.Builder().url(url).build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                val body = response.body?.string()
                Log.d("ApiManager", "VehicleList API Response: $body")

                if (!response.isSuccessful || body.isNullOrEmpty()) {
                    onResult(false, "Failed to fetch VehicleList")
                    return@Thread
                }

                val json = JSONObject(body)
                val dataArray = json.optJSONArray("data")

                if (dataArray == null || dataArray.length() == 0) {
                    onResult(false, "No vehicles found")
                    return@Thread
                }

                // ✅ Save vehicle list JSON array locally
                val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                prefs.edit()
                    .putString("localVehicleList", dataArray.toString())
                    .apply()

                onResult(true, body)

            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false, e.message ?: "Error")
            }
        }.start()
    }

    fun getLocalVehicleList(context: Context): List<String> {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val jsonString = prefs.getString("localVehicleList", null) ?: return emptyList()

        val jsonArray = JSONArray(jsonString)
        val list = mutableListOf<String>()
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.optJSONObject(i)
            val vehicleNo = obj?.optString("vehicle_no")
            if (!vehicleNo.isNullOrEmpty()) list.add(vehicleNo)
        }
        return list
    }


    // ✅ Read Local Saved Values (use defaults if not available)
    fun getPushIntervals(context: Context): Pair<Long, Long> {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val saveInterval = prefs.getLong("push_save_interval", 60000)
        val sendInterval = prefs.getLong("push_send_interval", 60000)
        return Pair(saveInterval, sendInterval)
    }

    private fun saveVendors(context: Context, json: String) {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("vendors_json", json).apply()
    }

    // ✅ Load vendors JSON from SharedPreferences
    fun loadVendors(context: Context): String? {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        return prefs.getString("vendors_json", null)
    }

    // ✅ Search vendor locally from saved JSON
    fun searchVendor(context: Context, query: String): List<String> {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val json = prefs.getString("vendors_json", null) ?: return emptyList()

        return try {
            val obj = JSONObject(json)
            val array = obj.getJSONArray("data")
            val results = mutableListOf<String>()

            for (i in 0 until array.length()) {
                val vendor = array.getJSONObject(i).getString("vendor_name")
                if (vendor.contains(query, ignoreCase = true)) {
                    results.add(vendor)
                }
            }
            results
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }




}