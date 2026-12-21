package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "expense_categories",
    indices = [Index(value = ["groupType", "name"], unique = true)]
)
data class ExpenseCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val groupType: String, // FUEL, TOLL, DRIVER, MAINTENANCE, OTHER
    val name: String,
    val isDefault: Boolean = true
)
