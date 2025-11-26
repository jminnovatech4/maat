//package com.example.wbmaat
//
//import android.content.Context
//import androidx.compose.foundation.layout.*
//import androidx.compose.material3.*
//import androidx.compose.runtime.*
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.platform.LocalContext
//import androidx.compose.ui.text.input.TextFieldValue
//import androidx.compose.ui.unit.dp
//import kotlinx.coroutines.launch
//
//@Composable
//fun HomeScreen() {
//    val context = LocalContext.current
//    val scope = rememberCoroutineScope()
//
//    // Collect vehicle number from DataStore
//    val vehicleNoFlow = VehiclePrefs.getVehicleNo(context)
//    val vehicleNo by vehicleNoFlow.collectAsState(initial = "")
//
//    // Local state for editing
//    var inputVehicleNo by remember { mutableStateOf(TextFieldValue(vehicleNo ?: "")) }
//
//    Column(
//        modifier = Modifier
//            .fillMaxSize()
//            .padding(16.dp),
//        verticalArrangement = Arrangement.spacedBy(12.dp)
//    ) {
//        Text(
//            text = "Vehicle Preferences",
//            style = MaterialTheme.typography.headlineSmall
//        )
//
//        OutlinedTextField(
//            value = inputVehicleNo,
//            onValueChange = { inputVehicleNo = it },
//            label = { Text("Enter Vehicle No") },
//            modifier = Modifier.fillMaxWidth()
//        )
//
//        Button(
//            onClick = {
//                scope.launch {
//                    VehiclePrefs.saveVehicleNo(context, inputVehicleNo.text)
//                }
//            },
//            modifier = Modifier.fillMaxWidth()
//        ) {
//            Text("Save Vehicle No")
//        }
//
//        Spacer(modifier = Modifier.height(20.dp))
//
//        Text(
//            text = "Saved Vehicle No: ${vehicleNo ?: "Not Set"}",
//            style = MaterialTheme.typography.bodyLarge
//        )
//    }
//}
