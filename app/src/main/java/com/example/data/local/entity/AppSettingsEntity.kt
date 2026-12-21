package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val selectedVehicleId: Long? = null, // null = All Vehicles
    val currencySymbol: String = "₹",
    val defaultPaymentMode: String = "UPI",
    val lastBackupMillis: Long? = null
)
