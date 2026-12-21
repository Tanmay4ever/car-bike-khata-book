package com.example.domain.util

import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.TripEntity
import com.example.data.local.entity.VehicleEntity
import com.example.domain.model.ChartBucket
import com.example.domain.model.ChartFilter
import com.example.domain.model.ExpenseGroup
import com.example.domain.model.PeriodSummary
import com.example.domain.model.TripWithProfit
import com.example.domain.model.UnifiedTransaction
import java.util.Calendar

object FinancialCalculator {

    fun calculateTripWithProfit(
        trip: TripEntity,
        expensesForTrip: List<ExpenseEntity>,
        vehicleName: String
    ): TripWithProfit {
        var fuel = 0.0
        var toll = 0.0
        var driver = 0.0
        var other = 0.0

        for (expense in expensesForTrip) {
            if (expense.tripId != trip.id) continue
            when (ExpenseGroup.fromCode(expense.categoryGroup)) {
                ExpenseGroup.FUEL -> fuel += expense.amount
                ExpenseGroup.TOLL -> toll += expense.amount
                ExpenseGroup.DRIVER -> driver += expense.amount
                ExpenseGroup.MAINTENANCE, ExpenseGroup.OTHER -> other += expense.amount
            }
        }

        val totalLinked = fuel + toll + driver + other
        val netProfit = trip.totalIncome - totalLinked

        return TripWithProfit(
            trip = trip,
            vehicleName = vehicleName,
            linkedExpenses = expensesForTrip,
            fuelExpense = fuel,
            tollExpense = toll,
            driverExpense = driver,
            otherTripExpense = other,
            totalLinkedExpense = totalLinked,
            netProfit = netProfit
        )
    }

    fun calculatePeriodSummary(
        trips: List<TripEntity>,
        expenses: List<ExpenseEntity>
    ): PeriodSummary {
        val totalTrips = trips.size
        val totalKm = trips.sumOf { (it.endingKm - it.startingKm).coerceAtLeast(0.0) }
        val totalIncome = trips.sumOf { it.totalIncome }

        var fuel = 0.0
        var toll = 0.0
        var driver = 0.0
        var maintenance = 0.0
        var other = 0.0

        for (expense in expenses) {
            when (ExpenseGroup.fromCode(expense.categoryGroup)) {
                ExpenseGroup.FUEL -> fuel += expense.amount
                ExpenseGroup.TOLL -> toll += expense.amount
                ExpenseGroup.DRIVER -> driver += expense.amount
                ExpenseGroup.MAINTENANCE -> maintenance += expense.amount
                ExpenseGroup.OTHER -> other += expense.amount
            }
        }

        val totalExpenses = fuel + toll + driver + maintenance + other
        val netProfit = totalIncome - totalExpenses

        return PeriodSummary(
            totalTrips = totalTrips,
            totalKm = totalKm,
            totalIncome = totalIncome,
            fuelCost = fuel,
            tollCost = toll,
            driverCost = driver,
            maintenanceCost = maintenance,
            otherCost = other,
            totalExpenses = totalExpenses,
            netProfit = netProfit,
            incomePerKm = DateAndFormatUtils.safeDivide(totalIncome, totalKm),
            expensePerKm = DateAndFormatUtils.safeDivide(totalExpenses, totalKm),
            profitPerKm = DateAndFormatUtils.safeDivide(netProfit, totalKm),
            fuelCostPerKm = DateAndFormatUtils.safeDivide(fuel, totalKm),
            avgTripIncome = DateAndFormatUtils.safeDivide(totalIncome, totalTrips.toDouble())
        )
    }

    fun buildChartBuckets(
        trips: List<TripEntity>,
        expenses: List<ExpenseEntity>,
        filter: ChartFilter,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ChartBucket> {
        return when (filter) {
            ChartFilter.DAILY -> {
                // Last 7 days day-by-day
                (6 downTo 0).map { daysAgo ->
                    val cal = Calendar.getInstance().apply {
                        timeInMillis = nowMillis
                        add(Calendar.DAY_OF_YEAR, -daysAgo)
                    }
                    val start = DateAndFormatUtils.startOfDay(cal.timeInMillis)
                    val end = DateAndFormatUtils.endOfDay(cal.timeInMillis)
                    val label = DateAndFormatUtils.formatShortDate(start).take(6)
                    val income = trips.filter { it.tripDateMillis in start..end }.sumOf { it.totalIncome }
                    val expense = expenses.filter { it.expenseDateMillis in start..end }.sumOf { it.amount }
                    ChartBucket(label = label, income = income, expense = expense)
                }
            }
            ChartFilter.WEEKLY -> {
                // Last 4 weeks
                (3 downTo 0).map { weeksAgo ->
                    val endCal = Calendar.getInstance().apply {
                        timeInMillis = nowMillis
                        add(Calendar.WEEK_OF_YEAR, -weeksAgo)
                    }
                    val startCal = Calendar.getInstance().apply {
                        timeInMillis = endCal.timeInMillis
                        add(Calendar.DAY_OF_YEAR, -6)
                    }
                    val start = DateAndFormatUtils.startOfDay(startCal.timeInMillis)
                    val end = DateAndFormatUtils.endOfDay(endCal.timeInMillis)
                    val label = if (weeksAgo == 0) "This Wk" else "W-${weeksAgo}"
                    val income = trips.filter { it.tripDateMillis in start..end }.sumOf { it.totalIncome }
                    val expense = expenses.filter { it.expenseDateMillis in start..end }.sumOf { it.amount }
                    ChartBucket(label = label, income = income, expense = expense)
                }
            }
            ChartFilter.MONTHLY -> {
                // Last 6 months
                (5 downTo 0).map { monthsAgo ->
                    val cal = Calendar.getInstance().apply {
                        timeInMillis = nowMillis
                        add(Calendar.MONTH, -monthsAgo)
                        set(Calendar.DAY_OF_MONTH, 1)
                    }
                    val start = DateAndFormatUtils.startOfDay(cal.timeInMillis)
                    cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                    val end = DateAndFormatUtils.endOfDay(cal.timeInMillis)
                    val label = DateAndFormatUtils.formatMonthYear(start).take(3)
                    val income = trips.filter { it.tripDateMillis in start..end }.sumOf { it.totalIncome }
                    val expense = expenses.filter { it.expenseDateMillis in start..end }.sumOf { it.amount }
                    ChartBucket(label = label, income = income, expense = expense)
                }
            }
        }
    }

    fun buildUnifiedTransactions(
        trips: List<TripEntity>,
        expenses: List<ExpenseEntity>,
        vehiclesById: Map<Long, VehicleEntity>
    ): List<UnifiedTransaction> {
        val incomeItems = trips.map { trip ->
            val vehicle = vehiclesById[trip.vehicleId]
            val vehicleName = vehicle?.name ?: "Vehicle"
            val platformPrefix = if (trip.platform.isNotBlank() && trip.platform != "Direct") "${trip.platform} • " else ""
            UnifiedTransaction(
                uniqueKey = "trip_${trip.id}",
                id = trip.id,
                isIncome = true,
                vehicleId = trip.vehicleId,
                vehicleName = vehicleName,
                title = "${trip.fromLocation} → ${trip.toLocation}",
                subtitle = "$platformPrefix$vehicleName • ${DateAndFormatUtils.formatKm(trip.totalKm)}",
                categoryOrMode = "Ride Income",
                categoryGroup = null,
                paymentMode = trip.paymentMode,
                amount = trip.totalIncome,
                dateMillis = trip.tripDateMillis,
                notes = trip.notes
            )
        }
        val expenseItems = expenses.map { exp ->
            val vehicleName = vehiclesById[exp.vehicleId]?.name ?: "Vehicle"
            val desc = exp.description.ifBlank { exp.subCategory }
            UnifiedTransaction(
                uniqueKey = "exp_${exp.id}",
                id = exp.id,
                isIncome = false,
                vehicleId = exp.vehicleId,
                vehicleName = vehicleName,
                title = exp.subCategory,
                subtitle = "$vehicleName • $desc",
                categoryOrMode = exp.subCategory,
                categoryGroup = exp.categoryGroup,
                paymentMode = exp.paymentMode,
                amount = exp.amount,
                dateMillis = exp.expenseDateMillis,
                notes = exp.notes,
                linkedTripId = exp.tripId
            )
        }
        return (incomeItems + expenseItems).sortedByDescending { it.dateMillis }
    }
}
