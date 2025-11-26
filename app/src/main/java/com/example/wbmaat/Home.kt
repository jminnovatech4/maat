package com.example.wbmaat

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.*
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.String
import android.graphics.Color as AndroidColor

// -------------------- HOME SCREEN --------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vehicleNo: String, mobileNo: String) {
    val context = LocalContext.current
    var showModal by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    var historyRecords by remember { mutableStateOf<List<HistoryRecord>>(emptyList()) }
    var loadingHistory by remember { mutableStateOf(false) }
    var isSync by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        ApiManager.fetchAppControl(context) { success, msg ->
            if (success) {
                Log.d("HomeScreen", "✅ App Control fetched: $msg")
            } else {
                Log.e("HomeScreen", "❌ Failed: $msg")
            }
        }

        ApiManager.fetchVendors(context) { success, msg ->
            if (success) {
                Log.d("Main", "Vendors saved locally")
            } else {
                Log.e("Main", "Error: $msg")
            }
        }

        val results = ApiManager.searchVendor(context, "oxygen")
        Log.d("Main", "Search Results: $results")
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
            Log.d("home", "✅ vehicle details Get API: $dataOrMsg")
        }
    }

    fun fetchHistory() {
        loadingHistory = true
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = URL("http://wbjssk.emri.in/wbitApi/public/api/oxigen/history?vehicle_no=$vehicleNo")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val jsonArray = org.json.JSONArray(response)
                val list = mutableListOf<HistoryRecord>()
                for (i in 0 until minOf(5, jsonArray.length())) {
                    val obj = jsonArray.getJSONObject(i)
                    list.add(
                        HistoryRecord(

                            pilotName = obj.optString("pilot_name"),
                            vendorName = obj.optString("vendor_name"),
                            oxygenId = obj.optString("id"),
                            no_of_cylinder = obj.optString("no_of_cylinder"),
                            updatedAt = obj.optString("updated_at")

                        )
                    )
                }
                withContext(Dispatchers.Main) {
                    historyRecords = list
                    loadingHistory = false
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) { loadingHistory = false }
            }
        }
    }

    Spacer(Modifier.height(16.dp))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OxygenSection(
            vehicleNo = vehicleNo,
            statusMessage = statusMessage,
            showModal = showModal,
            onShowModal = { showModal = true },
            fetchHistory = { fetchHistory() }
        )

        if (loadingHistory) {
            CircularProgressIndicator()
        } else if (historyRecords.isEmpty()) {
            Text(
                "",
                color = Color.Gray,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            Text(
                "Last 5 Oxygen ID History",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp), // fixed height for horizontal cards
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(historyRecords) { record ->
                    Card(
                        modifier = Modifier
                            .width(200.dp) // compact horizontal width
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F7FA))
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {


                            Text(
                                "Oxy ID: ${record.oxygenId} (Cyl- ${record.no_of_cylinder})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    tint = Color(0xFF00796B),
                                    modifier = Modifier.size(18.dp) // smaller icon
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(" ${record.pilotName}", style = MaterialTheme.typography.bodySmall)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Work,
                                    contentDescription = null,
                                    tint = Color(0xFF00796B),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(" ${record.vendorName}", style = MaterialTheme.typography.bodySmall)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color(0xFF00796B),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(" ${record.updatedAt}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

    }

    if (showModal) {
        OxygenModalPopup(context, vehicleNo) { success, message ->
            statusMessage = if (success) "✅ Oxygen ID: $message" else " $message"
            showModal = false
            fetchHistory()
        }
    }
}

// -------------------- DATA MODEL --------------------
data class HistoryRecord(
    val oxygenId: String,
    val pilotName: String,
    val vendorName: String,
    val no_of_cylinder: String,
    val updatedAt: String

)

// -------------------- OXYGEN MODAL --------------------
@Composable
fun OxygenModalPopup(
    context: Context,
    vehicleNo: String,
    onResult: (Boolean, String) -> Unit
) {
    var pilotId by remember { mutableStateOf("") }
    var pilotName by remember { mutableStateOf("") }
    var vehicleODO by remember { mutableStateOf("") }
    var vendorName by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var billNo by remember { mutableStateOf("") }
    var billAmount by remember { mutableStateOf("") }
    var uploading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    var currentLocation by remember { mutableStateOf("Lat: --, Lng: --") }

    // ✅ Sub-vehicles state (SnapshotStateList for Compose)
    val subVehicles = remember {
        mutableStateListOf(
            SubVehicleInput(
                subVehicleNo = vehicleNo,
                subVehicleODO = ""
            ) // <-- first row defaulted to main vehicle
        )
    }

    // ✅ Get location + vendors
    LaunchedEffect(Unit) {
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    currentLocation = "Lat: ${location.latitude}, Lng: ${location.longitude}"
                }
            }
        }
        ApiManager.fetchVendors(context) { success, msg ->
            if (success) Log.d("Popup", "Vendors saved locally") else Log.e("Main", "Error: $msg")
        }

        ApiManager.fetchVehicleList(context) { success, msg ->
            if (success) Log.d("Popup", "VehicleList saved locally") else Log.e("Main", "Error: $msg")
        }


    }

    val photoUri = remember {
        val file = File(context.cacheDir, "captured_image.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) selectedImageUri = addWatermarkToImage(context, photoUri, currentLocation)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) selectedImageUri = addWatermarkToImage(context, uri, currentLocation)
    }

    Dialog(onDismissRequest = { }) {
        Surface(
            shape = RoundedCornerShape(0.dp),
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Text(
                        "X",
                        modifier = Modifier
                            .clickable { onResult(false, "") }
                            .padding(8.dp),
                        color = Color.Red,
                        style = MaterialTheme.typography.headlineSmall
                    )
                }

                Spacer(Modifier.height(16.dp))
                Text("Enter Details", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(16.dp))
                Text(vehicleNo)
                Spacer(Modifier.height(3.dp))

                OutlinedTextField(
                    value = vehicleODO,
                    onValueChange = { newValue ->
                        if (newValue.all { it.isDigit() }) {
                            vehicleODO = newValue
                            // 👇 keep first sub vehicle ODO in sync
//                            if (subVehicles.isNotEmpty()) {
//                                subVehicles[0] = subVehicles[0].copy(subVehicleODO = newValue)
//                            }
                        }
                    },
                    label = { Text("Vehicle ODO") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )


                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = pilotId,
                    onValueChange = { if (it.all { c -> c.isDigit() }) pilotId = it },
                    label = { Text("Pilot ID") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = pilotName,
                    onValueChange = { pilotName = it },
                    label = { Text("Pilot Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                VendorAutoComplete(
                    context = context,
                    vendorName = vendorName,
                    onVendorSelected = { selected -> vendorName = selected }
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = billNo,
                    onValueChange = { billNo = it },
                    label = { Text("Bill No") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = billAmount,
                    onValueChange = { newValue ->
                        if (newValue.all { it.isDigit() || it == '.' }) {
                            billAmount = newValue
                        }
                    },
                    label = { Text("Bill Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )



                Spacer(Modifier.height(16.dp))

                Text("Sub Vehicles", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("Total Cylinders: ${subVehicles.size}", style = MaterialTheme.typography.titleMedium)

                subVehicles.forEachIndexed { index, sub ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                    ) {
                        Column(Modifier.padding(12.dp)) {


                            SubVehicleAutoComplete(
                                context = context,
                                onVehicleSelected = { selectedVehicle ->
                                    subVehicles[index] = subVehicles[index].copy(subVehicleNo = selectedVehicle)
                                }
                            )



                            Spacer(Modifier.height(8.dp))

                            OutlinedTextField(
                                value = sub.subVehicleODO,
                                onValueChange = { newValue ->
                                    if (newValue.all { it.isDigit() }) {
                                        subVehicles[index] = sub.copy(subVehicleODO = newValue)

                                    }
                                },
                                label = { Text("Sub Vehicle ODO") },
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )



                            Spacer(Modifier.height(8.dp))

                            CylinderTypeDropdown(
                                selectedType = sub.cylinderType,
                                onTypeSelected = { newValue ->
                                    subVehicles[index] = sub.copy(cylinderType = newValue)
                                }
                            )

                            Spacer(Modifier.height(8.dp))

                            // 👇 Show Remove button only for rows beyond the first one
                            if (index != 0) {
                                Button(
                                    onClick = { subVehicles.removeAt(index) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                                ) {
                                    Text("➖ Remove", color = Color.White)
                                }
                            }
                        }
                    }
                }


                Spacer(Modifier.height(8.dp))
// ➕ Add Sub Vehicle button
                Button(
                    onClick = { subVehicles.add(SubVehicleInput()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50), // Green
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    elevation = ButtonDefaults.buttonElevation(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Vehicle",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Vehicle")
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Your existing content here...

                    // Snackbar host (usually at bottom)
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }


                Spacer(Modifier.height(16.dp))

                selectedImageUri?.let {
                    val bitmap = BitmapFactory.decodeStream(context.contentResolver.openInputStream(it))
                    bitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .size(150.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { galleryLauncher.launch("image/*") }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // 📷 Camera Button
                    Button(
                        onClick = { cameraLauncher.launch(photoUri)  },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2196F3), // Blue
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        elevation = ButtonDefaults.buttonElevation(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Capture Bill",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Capture Bill")
                    }
                    // Button(onClick = { galleryLauncher.launch("image/*") }) { Text("🖼 Gallery") }
                }

                Spacer(Modifier.height(24.dp))
                if (errorMessage.isNotEmpty()) {
                    Text(
                        text = errorMessage,
                        color = Color.Red,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }


                Button(
                    onClick = {
                        when {
                            vehicleODO.isBlank() -> {
                                errorMessage = "❌ Vehicle ODO is required"
                            }
                            pilotId.isBlank() -> {
                                errorMessage = "❌ Pilot ID is required"
                            }
                            pilotName.isBlank() -> {
                                errorMessage = "❌ Pilot Name is required"
                            }
                            vendorName.isBlank() -> {
                                errorMessage = "❌ Vendor Name is required or Invalid"
                            }
                            billNo.isBlank() -> {
                                errorMessage = "❌ Bill No is required"
                            }
                            billAmount.isBlank() -> {
                                errorMessage = "❌ Bill Amount is required"
                            }
                            selectedImageUri == null -> {
                                errorMessage = "❌ Please select an image"
                            }
                            subVehicles.isEmpty() -> {
                                errorMessage = "❌ At least one Sub Vehicle is required "
                            }
//                            subVehicles.any { it.subVehicleNo.isBlank() || it.subVehicleODO.isBlank() || it.cylinderType.isBlank() } -> {
//                                errorMessage = "❌ All Sub Vehicle fields are required"
//                            }
                            else -> {
                                // 🔹 Check Sub Vehicle fields individually
                                var invalidFound = false
                                subVehicles.forEachIndexed { index, sub ->
                                    when {
                                        sub.subVehicleNo.isBlank() -> {
                                            errorMessage = "❌ Sub Vehicle ${index + 1}: Number is required or Invalid"
                                            invalidFound = true
                                            return@forEachIndexed
                                        }
                                        sub.subVehicleODO.isBlank() -> {
                                            errorMessage = "❌ Sub Vehicle ${index + 1}: ODO is required"
                                            invalidFound = true
                                            return@forEachIndexed
                                        }
                                        sub.cylinderType.isBlank() -> {
                                            errorMessage = "❌ Sub Vehicle ${index + 1}: Cylinder Type is required"
                                            invalidFound = true
                                            return@forEachIndexed
                                        }
                                    }
                                }

                                if (!invalidFound) {
                                    uploading = true
                                    errorMessage = ""
                                    val subList = subVehicles.filter { it.subVehicleNo.isNotBlank() }
                                    CoroutineScope(Dispatchers.IO).launch {
                                        val result = uploadOxygenData(
                                            context,
                                            vehicleNo,
                                            vehicleODO,
                                            pilotId,
                                            pilotName,
                                            vendorName,
                                            billNo,
                                            billAmount,
                                            selectedImageUri,
                                            subList
                                        )

                                        withContext(Dispatchers.Main) {
                                            uploading = false
                                            if (result.first) {
                                                onResult(true, result.second)
                                            } else {
                                                // ❌ Failed — show snackbar with retry
                                                scope.launch {
                                                    val snackbarResult = snackbarHostState.showSnackbar(
                                                        message = "❌ Upload failed: ${result.second}",
                                                        //actionLabel = "Try Again",
                                                        duration = SnackbarDuration.Long
                                                    )
                                                    if (snackbarResult == SnackbarResult.ActionPerformed) {
                                                        // 🌀 Retry upload
                                                        uploading = true
                                                        scope.launch(Dispatchers.IO) {
                                                            val retryResult = uploadOxygenData(
                                                                context,
                                                                vehicleNo,
                                                                vehicleODO,
                                                                pilotId,
                                                                pilotName,
                                                                vendorName,
                                                                billNo,
                                                                billAmount,
                                                                selectedImageUri,
                                                                subVehicles
                                                            )

                                                            withContext(Dispatchers.Main) {
                                                                uploading = false
                                                                if (retryResult.first) {
                                                                    onResult(true, retryResult.second)
                                                                } else {
                                                                    scope.launch {
                                                                        snackbarHostState.showSnackbar(
                                                                            "Server is busy now, please try again later."
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                    }
                                }
                            }
                        }
                    },
                    enabled = !uploading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (uploading) "Uploading..." else "Submit")
                }


            }
        }
    }
}

data class SubVehicleInput(
    var subVehicleNo: String = "",
    var subVehicleODO: String = "",
    var cylinderType: String = ""
)

// -------------------- WATERMARK --------------------
fun addWatermarkToImage(context: Context, imageUri: Uri, location: String): Uri? {
    return try {
        val inputStream = context.contentResolver.openInputStream(imageUri)
        val originalBitmap = BitmapFactory.decodeStream(inputStream)
        inputStream?.close()

        val maxSize = 2000
        val ratio: Float = minOf(maxSize.toFloat() / originalBitmap.width, maxSize.toFloat() / originalBitmap.height, 1f)
        val resizedBitmap = Bitmap.createScaledBitmap(
            originalBitmap,
            (originalBitmap.width * ratio).toInt(),
            (originalBitmap.height * ratio).toInt(),
            true
        )

        val mutableBitmap = resizedBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutableBitmap)
        val paint = Paint().apply {
            color = AndroidColor.RED
            textSize = 36f
            isAntiAlias = true
            setShadowLayer(1.5f, -1f, 1f, AndroidColor.BLACK)
        }

        val sdf = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault())
        val dateTime = sdf.format(Date())
        val watermarkText = "$dateTime | $location"
        canvas.drawText(watermarkText, 40f, mutableBitmap.height - 40f, paint)

        val file = File(context.cacheDir, "watermarked_${System.currentTimeMillis()}.jpg")
        val out = FileOutputStream(file)
        mutableBitmap.compress(Bitmap.CompressFormat.JPEG, 70, out)
        out.flush()
        out.close()
        FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

// -------------------- UPLOAD FUNCTION --------------------
fun uploadOxygenData(
    context: Context,
    vehicleNo: String,
    vehicleODO: String,
    pilotId: String,
    pilotName: String,
    vendorName: String,
    billNo: String,
    billAmount: String,
    imageUri: Uri?,
    subVehicles: List<SubVehicleInput> = emptyList()
): Pair<Boolean, String> {
    return try {
        // Before writing output
        Log.d("UPLOAD_DEBUG", "=== Uploading Oxygen Data ===")
        Log.d("UPLOAD_DEBUG", "vehicle_no: $vehicleNo")
        Log.d("UPLOAD_DEBUG", "ODO: $vehicleODO")
        Log.d("UPLOAD_DEBUG", "pilot_id: $pilotId")
        Log.d("UPLOAD_DEBUG", "pilot_name: $pilotName")
        Log.d("UPLOAD_DEBUG", "vendor_name: $vendorName")
        Log.d("UPLOAD_DEBUG", "no_of_cylinder: ${subVehicles.size}")

        subVehicles.forEachIndexed { index, sub ->
            Log.d("UPLOAD_DEBUG", "SubVehicle[$index]: vehicle_no=${sub.subVehicleNo}, odo=${sub.subVehicleODO}, type=${sub.cylinderType}")
        }

        if (imageUri != null) {
            Log.d("UPLOAD_DEBUG", "Image URI: $imageUri")
        } else {
            Log.d("UPLOAD_DEBUG", "No image selected")
        }


        val boundary = "Boundary-" + System.currentTimeMillis()
        val url = URL("http://wbjssk.emri.in/wbitApi/public/api/oxigen/upload")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }

        val output = DataOutputStream(connection.outputStream)

        fun writeFormField(name: String, value: String) {
            Log.d("UPLOAD_FIELD", "$name = $value")
            output.writeBytes("--$boundary\r\n")
            output.writeBytes("Content-Disposition: form-data; name=\"$name\"\r\n\r\n")
            output.writeBytes("$value\r\n")
        }

        // 🔹 Main fields
        writeFormField("vehicle_no", vehicleNo)
        writeFormField("ODO", vehicleODO)
        writeFormField("pilot_id", pilotId)
        writeFormField("pilot_name", pilotName)
        writeFormField("vendor_name", vendorName)
        writeFormField("no_of_cylinder", subVehicles.size.toString())
// 🔹 Required Bill fields
        writeFormField("bill_no", billNo)
        writeFormField("bill_amount", billAmount)

        // 🔹 Sub Vehicles
        subVehicles.forEachIndexed { index, sub ->
            writeFormField("sub_vehicles[$index][vehicle_no]", sub.subVehicleNo)
            writeFormField("sub_vehicles[$index][odo]", sub.subVehicleODO)
            writeFormField("sub_vehicles[$index][type]", sub.cylinderType)
        }

        // 🔹 Image (BMP)
        imageUri?.let { uri ->
            val inputStream = context.contentResolver.openInputStream(uri)
            val fileBytes = inputStream?.readBytes() ?: ByteArray(0)
            inputStream?.close()

            output.writeBytes("--$boundary\r\n")
            output.writeBytes("Content-Disposition: form-data; name=\"image\"; filename=\"image.jpg\"\r\n")
            output.writeBytes("Content-Type: image/jpeg\r\n\r\n")

            output.write(fileBytes)
            output.writeBytes("\r\n")
        }

        // 🔹 End of multipart
        output.writeBytes("--$boundary--\r\n")
        output.flush()
        output.close()

        // 🔹 Response
        val responseCode = connection.responseCode
        val responseMsg = try {
            connection.inputStream.bufferedReader().readText()
        } catch (e: Exception) {
            connection.errorStream?.bufferedReader()?.readText() ?: e.message
        }

        Log.d("UPLOAD_RESPONSE", "Code: $responseCode, Body: $responseMsg")

        if (responseCode == 200 && !responseMsg.isNullOrEmpty()) {
            val json = JSONObject(responseMsg)
            val success = json.optString("status") == "success"
            val oxygenId = json.optString("oxygenId")

            return if (success) {
                Pair(true, oxygenId.ifEmpty { "Success but no oxygenId" })
            } else {
                Pair(false, json.optString("message", "Upload failed"))
            }
        } else {
            Log.e("Upload failed", "Exception:$responseCode): $responseMsg")
          //  Pair(false, "Upload failed ($responseCode): $responseMsg")
            Pair(false, "Upload failed ...")

        }
    } catch (e: Exception) {
        e.printStackTrace()
        Log.e("UPLOAD_ERROR", "Exception: ${e.localizedMessage}", e)
        Pair(false,  "Something went wrong")
    }
}


