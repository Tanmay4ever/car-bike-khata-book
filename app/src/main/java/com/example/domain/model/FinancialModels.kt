package com.example.domain.model

import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.TripEntity

enum class ExpenseGroup(val code: String, val label: String) {
    FUEL("FUEL", "Fuel"),
    TOLL("TOLL", "Toll"),
    DRIVER("DRIVER", "Driver"),
    MAINTENANCE("MAINTENANCE", "Maintenance"),
    OTHER("OTHER", "Other");

    companion object {
        fun fromCode(code: String): ExpenseGroup =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: OTHER
    }
}

enum class PaymentMode(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    OTHER("Other");

    companion object {
        val labels: List<String> = entries.map { it.label }
    }
}

enum class RidePlatform(val label: String) {
    RAPIDO("Rapido"),
    UBER("Uber"),
    OLA("Ola"),
    INDRIVE("InDrive"),
    PORTER("Porter"),
    DIRECT("Direct"),
    OTHER("Other");

    companion object {
        val labels: List<String> = entries.map { it.label }
    }
}

enum class ChartFilter(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

enum class DateRangePreset(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    LAST_7_DAYS("Last 7 Days"),
    THIS_MONTH("This Month"),
    PREVIOUS_MONTH("Previous Month"),
    CUSTOM("Custom Range"),
    ALL_TIME("All Time")
}

enum class TransactionTypeFilter(val label: String) {
    ALL("All"),
    INCOME("Income"),
    EXPENSE("Expense")
}

data class TripWithProfit(
    val trip: TripEntity,
    val vehicleName: String,
    val linkedExpenses: List<ExpenseEntity>,
    val fuelExpense: Double,
    val tollExpense: Double,
    val driverExpense: Double,
    val otherTripExpense: Double,
    val totalLinkedExpense: Double,
    val netProfit: Double
)

data class PeriodSummary(
    val totalTrips: Int = 0,
    val totalKm: Double = 0.0,
    val totalIncome: Double = 0.0,
    val fuelCost: Double = 0.0,
    val tollCost: Double = 0.0,
    val driverCost: Double = 0.0,
    val maintenanceCost: Double = 0.0,
    val otherCost: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val netProfit: Double = 0.0,
    val incomePerKm: Double = 0.0,
    val expensePerKm: Double = 0.0,
    val profitPerKm: Double = 0.0,
    val fuelCostPerKm: Double = 0.0,
    val avgTripIncome: Double = 0.0
)

data class ChartBucket(
    val label: String,
    val income: Double,
    val expense: Double
)

data class UnifiedTransaction(
    val uniqueKey: String,
    val id: Long,
    val isIncome: Boolean,
    val vehicleId: Long,
    val vehicleName: String,
    val title: String,
    val subtitle: String,
    val categoryOrMode: String,
    val categoryGroup: String?,
    val paymentMode: String,
    val amount: Double,
    val dateMillis: Long,
    val notes: String,
    val linkedTripId: Long? = null
)

data class RestoreResult(
    val vehiclesAdded: Int,
    val tripsAdded: Int,
    val expensesAdded: Int
)
