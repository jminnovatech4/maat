// Vehicle.kt
package com.example.wbmaat

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey val vehicleNo: String,
    val mobile: String,
    val otp: String,
    val detailsJson: String // save all vehicle data as JSON
)
