package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "trips",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["vehicleId"]), Index(value = ["tripDateMillis"])]
)
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val vehicleId: Long,
    val tripDateMillis: Long,
    val fromLocation: String,
    val toLocation: String,
    val startingKm: Double,
    val endingKm: Double,
    val totalKm: Double,
    val fareAmount: Double,
    val extraCharges: Double = 0.0,
    val totalIncome: Double,
    val paymentMode: String,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val platform: String = "Direct"
)
