package com.example.maat.data

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.maat.data.VehicleDao
import com.example.maat.data.VehicleEntity

@Database(entities = [VehicleEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
}