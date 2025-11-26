package com.example.wbmaat

import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.example.wbmaat.ApiManager.getLocalVehicleList
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Check

import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorAutoComplete(
    context: Context,
    vendorName: String,
    onVendorSelected: (String) -> Unit
) {
    var query by remember { mutableStateOf(vendorName) }
    var expanded by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf(listOf<String>()) }
    var isValid by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                expanded = true
                suggestions = if (query.length >= 3) ApiManager.searchVendor(context, query) else emptyList()
                isValid = suggestions.contains(query)
            },
            label = { Text("Vendor Name") },
            singleLine = true,
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth(),
            trailingIcon = {
                Row {
                    if (isValid) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Valid",
                            tint = Color(0xFF2E7D32)
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            query = ""
                            expanded = false
                            suggestions = emptyList()
                            isValid = false
                        }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear"
                            )
                        }
                    } else {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    }
                }
            }
        )

        ExposedDropdownMenu(
            expanded = expanded && suggestions.isNotEmpty(),
            onDismissRequest = { expanded = false }
        ) {
            suggestions.forEach { suggestion ->
                DropdownMenuItem(
                    text = { Text(suggestion) },
                    onClick = {
                        query = suggestion
                        expanded = false
                        isValid = true
                        onVendorSelected(suggestion)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubVehicleAutoComplete(
    context: Context,
    onVehicleSelected: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf(listOf<String>()) }
    var isValid by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                expanded = true
                val list = ApiManager.getLocalVehicleList(context)
                suggestions = if (query.length >= 6) list.filter {
                    it.contains(query, ignoreCase = true)
                } else emptyList()
                isValid = list.contains(query)
            },
            label = { Text("Sub-Vehicle") },
            singleLine = true,
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth(),
            trailingIcon = {
                Row {
                    if (isValid) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Valid",
                            tint = Color(0xFF2E7D32)
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            query = ""
                            expanded = false
                            suggestions = emptyList()
                            isValid = false
                        }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear"
                            )
                        }
                    } else {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    }
                }
            }
        )

        ExposedDropdownMenu(
            expanded = expanded && suggestions.isNotEmpty(),
            onDismissRequest = { expanded = false }
        ) {
            suggestions.forEach { vehicle ->
                DropdownMenuItem(
                    text = { Text(vehicle) },
                    onClick = {
                        query = vehicle
                        expanded = false
                        isValid = true
                        onVehicleSelected(vehicle)
                    }
                )
            }
        }
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CylinderTypeDropdown(
    selectedType: String,
    onTypeSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf("Type A", "Type B")

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedType,
            onValueChange = { },
            readOnly = true,
            label = { Text("Cylinder Type") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type) },
                    onClick = {
                        onTypeSelected(type)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun OxygenSection(
    vehicleNo: String,
    statusMessage: String,
    showModal: Boolean,
    onShowModal: () -> Unit,
    fetchHistory: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(5.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F9FF)) // light blue
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "🚑 Welcome!",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1565C0) // deep blue
            )

            Spacer(Modifier.height(12.dp))

            Text(
                "Your Vehicle Number:",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.Gray
            )
            Text(
                vehicleNo,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF2E7D32) // green
            )

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = { onShowModal() },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
            ) {
                Icon(Icons.Default.MedicalServices, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Get Oxygen ID", color = Color.White)
            }

            Spacer(Modifier.height(16.dp))

            if (statusMessage.isNotEmpty()) {
                Text(
                    statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (statusMessage.contains("Success", true)) Color(0xFF2E7D32) else Color.Red,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = { fetchHistory() },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF1565C0))
            ) {
                Icon(Icons.Default.History, contentDescription = null, tint = Color(0xFF1565C0))
                Spacer(Modifier.width(6.dp))
                Text("Show History", color = Color(0xFF1565C0))
            }
        }
    }
}


