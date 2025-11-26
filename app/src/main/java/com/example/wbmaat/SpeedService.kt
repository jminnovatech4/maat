package com.example.wbmaat

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.location.Location
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.compose.ui.platform.LocalContext

import androidx.core.app.NotificationCompat
import androidx.lifecycle.MutableLiveData
import com.google.android.gms.location.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileWriter
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

object SpeedDataManager {
    val currentSpeed: MutableLiveData<Double> = MutableLiveData(0.0)
}

class SpeedService : Service() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    private val channelId = "wbmaat_speed_channel"
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    private var mediaPlayer: MediaPlayer? = null
    private val SPEED_LIMIT = 70.0 // km/h
    private var lastSendTime: Long = 0L
    //private val SEND_INTERVAL_MS = 60_000L // send every 1 minute
    // ⏱ Track last saved timestamp
    private var lastSaveTime: Long = 0L
   // private val SAVE_INTERVAL_MS = 60_000L // 1 minute

    private lateinit var prefs: SharedPreferences
    private var vehicleNo: String? = null
    private var mobileNo: String? = null

    private var SAVE_INTERVAL_MS: Long = 60_000L // fallback
    private var SEND_INTERVAL_MS: Long = 60_000L // fallback
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(1, buildNotification("Tracking speed in background"))

        prefs = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

        // Retrieve saved values
        vehicleNo = prefs.getString("vehicle_no", null)
        mobileNo = prefs.getString("mobile_no", null)

        SAVE_INTERVAL_MS = prefs.getLong("push_save_interval", 60_000L)
        SEND_INTERVAL_MS = prefs.getLong("push_send_interval", 60_000L)

        Log.d("SpeedService", "✅ Using SAVE_INTERVAL_MS=$SAVE_INTERVAL_MS, SEND_INTERVAL_MS=$SEND_INTERVAL_MS")



        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            2000L
        )
            .setMinUpdateIntervalMillis(2000L)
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
            stopSelf()
        }
    }

    private fun handleLocation(location: Location) {
        val speedKmH = (location.speed * 3.6) // m/s → km/h
        SpeedDataManager.currentSpeed.postValue(speedKmH)

        if (speedKmH > SPEED_LIMIT) playAlarm() else stopAlarm()
//
      // ⏱ Save only once per minute
        val nowTime = System.currentTimeMillis()
        if (nowTime - lastSaveTime >= SAVE_INTERVAL_MS) {
            lastSaveTime = nowTime

            val now = dateFmt.format(Date())
            val line = "$now,${"%.6f".format(location.latitude)},${"%.6f".format(location.longitude)},${"%.2f".format(speedKmH)}"
            appendCsv(line)
            Log.d("SpeedService lINE", line)
        }

        val now = System.currentTimeMillis()
        if (now - lastSendTime >= SEND_INTERVAL_MS) {
            lastSendTime = now
            sendToServer(speedKmH, location.latitude, location.longitude)
        }


    }

//    private fun appendCsv(line: String) {
//        prefs = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
//
//        // Retrieve saved values
//        vehicleNo = prefs.getString("vehicle_no", null)
//        val file = File(getExternalFilesDir(null), "speed_log.csv")
//        val newFile = !file.exists()
//        FileWriter(file, true).use { fw ->
//            if (newFile) {
//                fw.appendLine("vehicle_no,time,lat,lon,speed_kmh")
//
//            }
//            fw.appendLine(line)
//        }
//    }

    private fun appendCsv(line: String) {
        prefs = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        vehicleNo = prefs.getString("vehicle_no", null)

        val file = File(getExternalFilesDir(null), "speed_log.csv")
        val newFile = !file.exists()

        // ✅ Keep only last 30 days
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val cutoff = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -1)  // <-- Change here (30 days)
        }.time

        val lines = mutableListOf<String>()

        if (file.exists()) {
            file.readLines().forEachIndexed { idx, l ->
                if (idx == 0) {
                    // ✅ Keep header
                    lines.add(l)
                } else {
                    val parts = l.split(",")
                    if (parts.size >= 2) {
                        try {
                            val rowDate = sdf.parse(parts[1]) // ✅ date is 2nd column (time)
                            if (rowDate != null && rowDate.after(cutoff)) {
                                lines.add(l) // ✅ keep only rows within cutoff
                            }
                        } catch (_: Exception) {
                            // If parsing fails, still keep row
                            lines.add(l)
                        }
                    }
                }
            }
        } else {
            // ✅ If new file, write header
            lines.add("vehicle_no,time,lat,lon,speed_kmh")
        }

        // ✅ Add new line
        lines.add(line)

        // ✅ Rewrite file
        file.writeText(lines.joinToString("\n"))
    }





    private fun playAlarm() {
        if (mediaPlayer == null) {
            mediaPlayer = MediaPlayer.create(this, R.raw.alarm)
            mediaPlayer?.isLooping = true
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxVolume, 0)
            mediaPlayer?.start()
        }
    }

    private fun stopAlarm() {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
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
            val ch = NotificationChannel(channelId, "WBMAAT Speed", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    private fun sendToServer(speed: Double, lat: Double, lon: Double) {
        prefs = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)


        // 🛑 Skip API if vehicle number not set
        if (vehicleNo.isNullOrBlank()) {
            Log.w("SpeedService", "⚠️ Skipping API call — vehicle number not available")
            return
        }
        // Retrieve saved values
        vehicleNo = prefs.getString("vehicle_no", null)
        val client = OkHttpClient.Builder()
            .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS) // increase read timeout
            .build()

        val json = """
    {
        "vehicle_no": "$vehicleNo",
        "current_speed": "$speed",
        "lat": "$lat",
        "long": "$lon",
        "current_time": "${dateFmt.format(Date())}"
    }
""".trimIndent()

        Log.d("SpeedService", "➡ Sending JSON: $json")

        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("http://wbjssk.emri.in/wbitApi/public/api/vehicle/update")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e("SpeedService", "❌ Request failed: ${e.message}", e)
            }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string()
                Log.d("SpeedService", "✅ Response code: ${response.code}")
                Log.d("SpeedService", "✅ Response body: $responseBody")
                response.close()
            }
        })
        val isSync = prefs.getString("isSync", null)
        if (isSync == "YES" ) {
            try {
                // ✅ Pass both context and vehicleNo
                uploadSpeedLogs(this, vehicleNo!!) { success, message ->
                    if (success) {
                        Log.d("log sync from speed service", "Success: $message")   // ✅ Log to console
                    } else {
                        Log.e("log sync from speed service", "Error: $message")     // ❌ Log error
                    }
                }
            } catch (e: Exception) {
                Log.e("log sync from speed service", "Exception", e)   // Full stacktrace in Logcat
            }
        }
    }


    override fun onDestroy() {
        super.onDestroy()
        try { fusedLocationClient.removeLocationUpdates(locationCallback) } catch (_: Exception) {}
        stopAlarm()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
