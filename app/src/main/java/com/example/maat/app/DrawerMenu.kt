package com.example.maat.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun DrawerMenu(
    selected: String = "dashboard",
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {

        // 🔹 HEADER
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "MAAT",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Vehicle Monitoring",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        // 🔹 MENU ITEMS
        DrawerItem(
            title = "Dashboard",
            icon = Icons.Default.Dashboard,
            selected = selected == "dashboard"
        ) { onSelect("dashboard") }

        DrawerItem(
            title = "Oxygen Filing",
            icon = Icons.Default.MedicalServices,
            selected = selected == "oxygen"
        ) { onSelect("oxygen") }

        DrawerItem(
            title = "Pending Uploads",
            icon = Icons.Default.CloudUpload,
            selected = selected == "pending"
        ) { onSelect("pending") }

        DrawerItem(
            title = "History",
            icon = Icons.Default.History,
            selected = selected == "history"
        ) { onSelect("history") }

        Spacer(Modifier.weight(1f))

        Divider()

        DrawerItem(
            title = "Settings",
            icon = Icons.Default.Settings,
            selected = selected == "settings"
        ) { onSelect("settings") }
    }
}
