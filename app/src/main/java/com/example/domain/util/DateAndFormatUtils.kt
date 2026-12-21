package com.example.domain.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object DateAndFormatUtils {
    private val indianLocale = Locale("en", "IN")

    fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun todayRange(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        return startOfDay(nowMillis) to endOfDay(nowMillis)
    }

    fun yesterdayRange(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return startOfDay(cal.timeInMillis) to endOfDay(cal.timeInMillis)
    }

    fun last7DaysRange(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -6)
        }
        return startOfDay(cal.timeInMillis) to endOfDay(nowMillis)
    }

    fun thisWeekRange(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }
        return startOfDay(cal.timeInMillis) to endOfDay(nowMillis)
    }

    fun thisMonthRange(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return startOfDay(cal.timeInMillis) to endOfDay(nowMillis)
    }

    fun previousMonthRange(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val startCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.MONTH, -1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = startCal.timeInMillis
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        }
        return startOfDay(startCal.timeInMillis) to endOfDay(endCal.timeInMillis)
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun formatMonthYear(millis: Long): String {
        val sdf = SimpleDateFormat("MMM yy", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun formatInr(amount: Double, showDecimalsIfNonZero: Boolean = false): String {
        val negative = amount < -0.004
        val absVal = abs(amount)
        val hasDecimals = showDecimalsIfNonZero && (absVal % 1.0) >= 0.01
        val formattedNumber = formatIndianNumber(absVal, decimals = if (hasDecimals) 2 else 0)
        return if (negative) "-₹$formattedNumber" else "₹$formattedNumber"
    }

    fun formatInrPrecise(amount: Double): String {
        val negative = amount < -0.004
        val absVal = abs(amount)
        val formattedNumber = formatIndianNumber(absVal, decimals = 2)
        return if (negative) "-₹$formattedNumber" else "₹$formattedNumber"
    }

    fun formatKm(km: Double): String {
        val hasDecimals = (km % 1.0) >= 0.05
        val df = if (hasDecimals) {
            DecimalFormat("#,##0.0", DecimalFormatSymbols(indianLocale))
        } else {
            DecimalFormat("#,##0", DecimalFormatSymbols(indianLocale))
        }
        return "${df.format(km)} km"
    }

    private fun formatIndianNumber(value: Double, decimals: Int): String {
        val rounded = if (decimals == 0) {
            kotlin.math.round(value).toLong().toString()
        } else {
            String.format(Locale.US, "%.${decimals}f", value)
        }
        val parts = rounded.split(".")
        val intPart = parts[0]
        val groupedInt = if (intPart.length <= 3) {
            intPart
        } else {
            val lastThree = intPart.takeLast(3)
            val remaining = intPart.dropLast(3)
            val pairs = remaining.reversed().chunked(2).joinToString(",").reversed()
            "$pairs,$lastThree"
        }
        return if (parts.size > 1) "$groupedInt.${parts[1]}" else groupedInt
    }

    fun safeDivide(numerator: Double, denominator: Double): Double {
        return if (denominator > 0.0001) numerator / denominator else 0.0
    }
}
