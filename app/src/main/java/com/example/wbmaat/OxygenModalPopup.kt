package com.example.wbmaat

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OxygenModalPopup(
    context: Context,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, Uri?, List<String>) -> Unit
) {
    var vehicleNo by remember { mutableStateOf("") }
    var odo by remember { mutableStateOf("") }
    var pilotId by remember { mutableStateOf("") }
    var pilotName by remember { mutableStateOf("") }
    var vendorName by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    // ✅ Sub vehicle list
    var subVehicles by remember { mutableStateOf(mutableListOf<String>()) }

    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Oxygen Record") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = vehicleNo,
                    onValueChange = { vehicleNo = it },
                    label = { Text("Vehicle No") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = odo,
                    onValueChange = { odo = it },
                    label = { Text("ODO") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = pilotId,
                    onValueChange = { pilotId = it },
                    label = { Text("Pilot ID") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = pilotName,
                    onValueChange = { pilotName = it },
                    label = { Text("Pilot Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                // ✅ Vendor auto-complete
                VendorAutoComplete(
                    context = context,
                    vendorName = vendorName,
                    onVendorSelected = { vendorName = it }
                )
                Spacer(Modifier.height(12.dp))

                // ✅ Sub vehicle entry section
                SubVehicleEntrySection(
                    subVehicles = subVehicles,
                    onAdd = { subVehicles = (subVehicles + "").toMutableList() },
                    onRemove = { index -> subVehicles = subVehicles.toMutableList().also { it.removeAt(index) } },
                    onUpdate = { index, value ->
                        subVehicles = subVehicles.toMutableList().also { it[index] = value }
                    }
                )

                Spacer(Modifier.height(16.dp))

                // Image picker (pseudo – তুমি যেভাবে আগে করেছিলে 그대로 ব্যবহার করবে)
                Button(
                    onClick = {
                        // pickImageLauncher.launch("image/*")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Upload Image")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        onSubmit(vehicleNo, odo, pilotId, pilotName, selectedImageUri, subVehicles)
                        onDismiss()
                    }
                }
            ) {
                Text("Submit")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)) {
                Text("Cancel")
            }
        }
    )
}

// ---------------- SUB VEHICLE ENTRY ----------------
@Composable
fun SubVehicleEntrySection(
    subVehicles: List<String>,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
    onUpdate: (Int, String) -> Unit
) {
    Column {
        Text("Sub Vehicles", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        subVehicles.forEachIndexed { index, subVehicle ->
            OutlinedTextField(
                value = subVehicle,
                onValueChange = { onUpdate(index, it) },
                label = { Text("Sub Vehicle ${index + 1}") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onRemove(index) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Remove Sub Vehicle")
            }
            Spacer(Modifier.height(12.dp))
        }

        Button(
            onClick = { onAdd() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("➕ Add Sub Vehicle")
        }
    }
}
