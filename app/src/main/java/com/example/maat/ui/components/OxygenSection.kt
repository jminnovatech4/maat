package com.example.maat.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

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
//Row(
//    modifier = Modifier.padding(20.dp), verticalAlignment =  Alignment.CenterVertically
//){
//
//    Button(
//        onClick = { onShowModal() },
//        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
//    ) {
//        Icon(Icons.Default.VideoCameraFront, contentDescription = null, tint = Color.White)
//        Spacer(Modifier.width(8.dp))
//        Text("Capture Video", color = Color.White)
//    }
//
//}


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

