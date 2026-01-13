package com.example.maat.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey val vehicleNo: String,
    val mobile: String,
    val otp: String,
    val detailsJson: String
)