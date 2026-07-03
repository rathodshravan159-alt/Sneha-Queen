package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "location_logs")
data class LocationLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val type: String, // "GPS" or "PHONE_TRACE"
    val target: String, // "My Device" or Phone Number
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val extraInfo: String // "Speed: 1.2m/s, Acc: 4.5m" or "Carrier: Verizon, Country: US"
)
