package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ExpenseCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["vehicleId"]),
        Index(value = ["tripId"]),
        Index(value = ["categoryId"]),
        Index(value = ["expenseDateMillis"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val vehicleId: Long,
    val tripId: Long? = null, // null = general vehicle expense; non-null = linked to a trip
    val categoryId: Long,
    val categoryGroup: String, // FUEL, TOLL, DRIVER, MAINTENANCE, OTHER
    val subCategory: String,
    val expenseDateMillis: Long,
    val amount: Double,
    val paymentMode: String,
    val description: String,
    val notes: String = "",
    // Fuel-specific optional metadata
    val fuelType: String? = null,
    val fuelQuantity: Double? = null,
    val pricePerUnit: Double? = null,
    val odometerKm: Double? = null,
    val fuelStationName: String? = null,
    // Toll-specific optional metadata
    val tollPlazaName: String? = null,
    val routeLocation: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)
