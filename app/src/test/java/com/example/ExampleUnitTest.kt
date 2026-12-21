package com.example

import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.TripEntity
import com.example.data.local.entity.VehicleEntity
import com.example.domain.model.ChartFilter
import com.example.domain.util.DateAndFormatUtils
import com.example.domain.util.ExportBackupManager
import com.example.domain.util.FinancialCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `trip wise profit excludes general unlinked expenses and computes net profit accurately`() {
        val trip = TripEntity(
            id = 10L,
            vehicleId = 1L,
            tripDateMillis = 1_700_000_000_000L,
            fromLocation = "Mumbai Airport",
            toLocation = "Pune",
            startingKm = 12000.0,
            endingKm = 12200.0,
            totalKm = 200.0,
            fareAmount = 4000.0,
            extraCharges = 200.0,
            totalIncome = 4200.0,
            paymentMode = "UPI"
        )

        val linkedExpenses = listOf(
            ExpenseEntity(
                id = 1L, vehicleId = 1L, tripId = 10L, categoryId = 1L,
                categoryGroup = "FUEL", subCategory = "Petrol",
                expenseDateMillis = 1_700_000_000_000L, amount = 1200.0,
                paymentMode = "Cash", description = "Fuel"
            ),
            ExpenseEntity(
                id = 2L, vehicleId = 1L, tripId = 10L, categoryId = 5L,
                categoryGroup = "TOLL", subCategory = "Toll Plaza",
                expenseDateMillis = 1_700_000_000_000L, amount = 320.0,
                paymentMode = "UPI", description = "Expressway toll"
            ),
            ExpenseEntity(
                id = 3L, vehicleId = 1L, tripId = 10L, categoryId = 8L,
                categoryGroup = "DRIVER", subCategory = "Driver Allowance",
                expenseDateMillis = 1_700_000_000_000L, amount = 300.0,
                paymentMode = "Cash", description = "Bhatta"
            ),
            ExpenseEntity(
                id = 4L, vehicleId = 1L, tripId = null, categoryId = 12L,
                categoryGroup = "MAINTENANCE", subCategory = "Engine Oil",
                expenseDateMillis = 1_700_000_000_000L, amount = 1500.0,
                paymentMode = "Cash", description = "Oil change"
            )
        )

        val result = FinancialCalculator.calculateTripWithProfit(trip, linkedExpenses, "Dzire")
        assertEquals(1200.0, result.fuelExpense, 0.01)
        assertEquals(320.0, result.tollExpense, 0.01)
        assertEquals(300.0, result.driverExpense, 0.01)
        assertEquals(0.0, result.otherTripExpense, 0.01)
        assertEquals(1820.0, result.totalLinkedExpense, 0.01)
        assertEquals(2380.0, result.netProfit, 0.01)
    }

    @Test
    fun `period summary avoids division by zero and computes unit economics accurately`() {
        val empty = FinancialCalculator.calculatePeriodSummary(emptyList(), emptyList())
        assertEquals(0, empty.totalTrips)
        assertEquals(0.0, empty.totalKm, 0.001)
        assertEquals(0.0, empty.incomePerKm, 0.001)
        assertEquals(0.0, empty.expensePerKm, 0.001)
        assertEquals(0.0, empty.profitPerKm, 0.001)
        assertEquals(0.0, empty.avgTripIncome, 0.001)

        val trips = listOf(
            TripEntity(
                id = 1L, vehicleId = 1L, tripDateMillis = 1_700_000_000_000L,
                fromLocation = "A", toLocation = "B",
                startingKm = 100.0, endingKm = 200.0, totalKm = 100.0,
                fareAmount = 2000.0, extraCharges = 500.0, totalIncome = 2500.0,
                paymentMode = "Cash"
            )
        )
        val expenses = listOf(
            ExpenseEntity(
                id = 1L, vehicleId = 1L, tripId = null, categoryId = 1L,
                categoryGroup = "FUEL", subCategory = "Diesel",
                expenseDateMillis = 1_700_000_000_000L, amount = 600.0,
                paymentMode = "UPI", description = "Diesel"
            ),
            ExpenseEntity(
                id = 2L, vehicleId = 1L, tripId = 1L, categoryId = 5L,
                categoryGroup = "TOLL", subCategory = "Toll Plaza",
                expenseDateMillis = 1_700_000_000_000L, amount = 100.0,
                paymentMode = "UPI", description = "Toll"
            )
        )
        val summary = FinancialCalculator.calculatePeriodSummary(trips, expenses)
        assertEquals(1, summary.totalTrips)
        assertEquals(100.0, summary.totalKm, 0.01)
        assertEquals(2500.0, summary.totalIncome, 0.01)
        assertEquals(700.0, summary.totalExpenses, 0.01)
        assertEquals(1800.0, summary.netProfit, 0.01)
        assertEquals(25.0, summary.incomePerKm, 0.01)
        assertEquals(7.0, summary.expensePerKm, 0.01)
        assertEquals(18.0, summary.profitPerKm, 0.01)
        assertEquals(6.0, summary.fuelCostPerKm, 0.01)
        assertEquals(2500.0, summary.avgTripIncome, 0.01)
    }

    @Test
    fun `chart buckets and csv export generate expected structures`() {
        val now = 1_700_000_000_000L
        val vehicle = VehicleEntity(
            id = 1L, name = "Ertiga", registrationNumber = "MH 01 XY 9999",
            vehicleType = "SUV", fuelType = "CNG", model = "2024", startingOdometerKm = 5000.0
        )
        val trip = TripEntity(
            id = 1L, vehicleId = 1L, tripDateMillis = now,
            fromLocation = "Dadar", toLocation = "Lonavala",
            startingKm = 5000.0, endingKm = 5100.0, totalKm = 100.0,
            fareAmount = 3000.0, extraCharges = 0.0, totalIncome = 3000.0,
            paymentMode = "UPI"
        )
        val expense = ExpenseEntity(
            id = 1L, vehicleId = 1L, tripId = 1L, categoryId = 3L,
            categoryGroup = "FUEL", subCategory = "CNG",
            expenseDateMillis = now, amount = 500.0,
            paymentMode = "Cash", description = "CNG fill"
        )

        val dailyBuckets = FinancialCalculator.buildChartBuckets(listOf(trip), listOf(expense), ChartFilter.DAILY, now)
        assertEquals(7, dailyBuckets.size)
        assertEquals(3000.0, dailyBuckets.last().income, 0.01)
        assertEquals(500.0, dailyBuckets.last().expense, 0.01)

        val bike = VehicleEntity(
            id = 2L, name = "Splendor", registrationNumber = "DL 01 AB 4321",
            vehicleType = "Bike", fuelType = "Petrol", model = "2024",
            startingOdometerKm = 1000.0, defaultPlatform = "Rapido"
        )
        val bikeTrip = TripEntity(
            id = 2L, vehicleId = 2L, tripDateMillis = now,
            fromLocation = "Noida Sec 18", toLocation = "Connaught Place",
            startingKm = 1000.0, endingKm = 1018.0, totalKm = 18.0,
            fareAmount = 140.0, extraCharges = 10.0, totalIncome = 150.0,
            paymentMode = "UPI", platform = "Rapido"
        )

        val unified = FinancialCalculator.buildUnifiedTransactions(
            listOf(trip, bikeTrip),
            listOf(expense),
            mapOf(1L to vehicle, 2L to bike)
        )
        assertEquals(3, unified.size)
        assertTrue(unified.any { it.subtitle.contains("Rapido") })

        val summary = FinancialCalculator.calculatePeriodSummary(listOf(trip, bikeTrip), listOf(expense))
        val csv = ExportBackupManager.buildCsvReport("Test Report", summary, listOf(trip, bikeTrip), listOf(expense), mapOf(1L to vehicle, 2L to bike))
        assertTrue(csv.contains("Dadar"))
        assertTrue(csv.contains("Lonavala"))
        assertTrue(csv.contains("CNG fill"))
        assertTrue(csv.contains("Rapido"))
    }

    @Test
    fun `indian rupee formatting uses indian comma grouping`() {
        assertEquals("₹4,200", DateAndFormatUtils.formatInr(4200.0))
        assertEquals("₹1,24,500", DateAndFormatUtils.formatInr(124500.0))
        assertEquals("-₹500", DateAndFormatUtils.formatInr(-500.0))
    }
}
