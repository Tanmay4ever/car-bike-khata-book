package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val registrationNumber: String,
    val vehicleType: String,
    val fuelType: String,
    val model: String,
    val startingOdometerKm: Double,
    val purchaseDateMillis: Long? = null,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val defaultPlatform: String = "Direct"
)
