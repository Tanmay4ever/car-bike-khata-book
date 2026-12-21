package com.example.domain.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.entity.AppSettingsEntity
import com.example.data.local.entity.ExpenseCategoryEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.PaymentRecordEntity
import com.example.data.local.entity.TripEntity
import com.example.data.local.entity.VehicleEntity
import com.example.data.repository.BackupSnapshot
import com.example.domain.model.PeriodSummary
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object ExportBackupManager {

    fun buildCsvReport(
        title: String,
        summary: PeriodSummary,
        trips: List<TripEntity>,
        expenses: List<ExpenseEntity>,
        vehiclesById: Map<Long, VehicleEntity>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Car / Bike Khata - Expense Tracker Report,$title")
        sb.appendLine("Generated,${DateAndFormatUtils.formatDateTime(System.currentTimeMillis())}")
        sb.appendLine()
        sb.appendLine("SUMMARY METRICS")
        sb.appendLine("Total Trips,${summary.totalTrips}")
        sb.appendLine("Total KM,${"%.1f".format(summary.totalKm)}")
        sb.appendLine("Total Income (INR),${"%.2f".format(summary.totalIncome)}")
        sb.appendLine("Fuel Cost (INR),${"%.2f".format(summary.fuelCost)}")
        sb.appendLine("Toll Cost (INR),${"%.2f".format(summary.tollCost)}")
        sb.appendLine("Driver Cost (INR),${"%.2f".format(summary.driverCost)}")
        sb.appendLine("Maintenance Cost (INR),${"%.2f".format(summary.maintenanceCost)}")
        sb.appendLine("Other Expenses (INR),${"%.2f".format(summary.otherCost)}")
        sb.appendLine("Total Expenses (INR),${"%.2f".format(summary.totalExpenses)}")
        sb.appendLine("Net Profit (INR),${"%.2f".format(summary.netProfit)}")
        sb.appendLine("Income Per KM (INR),${"%.2f".format(summary.incomePerKm)}")
        sb.appendLine("Profit Per KM (INR),${"%.2f".format(summary.profitPerKm)}")
        sb.appendLine()

        sb.appendLine("TRIPS")
        sb.appendLine("Date,Vehicle,Platform,From,To,Start KM,End KM,Total KM,Fare,Extra,Total Income,Payment Mode,Notes")
        for (t in trips) {
            val vName = csvEscape(vehiclesById[t.vehicleId]?.name ?: "Vehicle")
            sb.appendLine(
                listOf(
                    csvEscape(DateAndFormatUtils.formatDate(t.tripDateMillis)),
                    vName,
                    csvEscape(t.platform),
                    csvEscape(t.fromLocation),
                    csvEscape(t.toLocation),
                    "%.1f".format(t.startingKm),
                    "%.1f".format(t.endingKm),
                    "%.1f".format(t.totalKm),
                    "%.2f".format(t.fareAmount),
                    "%.2f".format(t.extraCharges),
                    "%.2f".format(t.totalIncome),
                    csvEscape(t.paymentMode),
                    csvEscape(t.notes)
                ).joinToString(",")
            )
        }

        sb.appendLine()
        sb.appendLine("EXPENSES")
        sb.appendLine("Date,Vehicle,Category Group,Sub Category,Amount,Payment Mode,Trip Linked,Description,Notes")
        for (e in expenses) {
            val vName = csvEscape(vehiclesById[e.vehicleId]?.name ?: "Vehicle")
            sb.appendLine(
                listOf(
                    csvEscape(DateAndFormatUtils.formatDate(e.expenseDateMillis)),
                    vName,
                    csvEscape(e.categoryGroup),
                    csvEscape(e.subCategory),
                    "%.2f".format(e.amount),
                    csvEscape(e.paymentMode),
                    if (e.tripId != null) "Trip #${e.tripId}" else "General Vehicle",
                    csvEscape(e.description),
                    csvEscape(e.notes)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun writePdfReportBytes(
        title: String,
        summary: PeriodSummary,
        trips: List<TripEntity>,
        expenses: List<ExpenseEntity>,
        vehiclesById: Map<Long, VehicleEntity>
    ): ByteArray {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f

        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 48f

        val headerBgPaint = Paint().apply { color = Color.rgb(13, 27, 62) }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            textSize = 11f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(13, 27, 62)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10.5f
            isAntiAlias = true
        }
        val incomePaint = Paint().apply {
            color = Color.rgb(14, 159, 110)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val expensePaint = Paint().apply {
            color = Color.rgb(220, 38, 38)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 40f) {
                document.finishPage(page)
                pageNum++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
        }

        // Header banner
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 88f, headerBgPaint)
        canvas.drawText("Car / Bike Khata Report", margin, 38f, titlePaint)
        canvas.drawText("$title  •  Generated ${DateAndFormatUtils.formatDate(System.currentTimeMillis())}", margin, 62f, subtitlePaint)
        y = 116f

        // Summary
        canvas.drawText("Summary", margin, y, sectionPaint)
        y += 18f
        val summaryRows = listOf(
            "Total Trips: ${summary.totalTrips}" to "Total KM: ${DateAndFormatUtils.formatKm(summary.totalKm)}",
            "Total Income: ${DateAndFormatUtils.formatInr(summary.totalIncome)}" to "Total Expenses: ${DateAndFormatUtils.formatInr(summary.totalExpenses)}",
            "Net Profit: ${DateAndFormatUtils.formatInr(summary.netProfit)}" to "Income / KM: ${DateAndFormatUtils.formatInrPrecise(summary.incomePerKm)}",
            "Fuel: ${DateAndFormatUtils.formatInr(summary.fuelCost)}" to "Toll: ${DateAndFormatUtils.formatInr(summary.tollCost)}",
            "Driver: ${DateAndFormatUtils.formatInr(summary.driverCost)}" to "Maintenance: ${DateAndFormatUtils.formatInr(summary.maintenanceCost)}",
            "Other Expenses: ${DateAndFormatUtils.formatInr(summary.otherCost)}" to "Profit / KM: ${DateAndFormatUtils.formatInrPrecise(summary.profitPerKm)}"
        )
        for ((left, right) in summaryRows) {
            ensureSpace(20f)
            canvas.drawText(left, margin, y, bodyPaint)
            canvas.drawText(right, 310f, y, bodyPaint)
            y += 18f
        }

        y += 8f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 22f

        // Trips
        ensureSpace(30f)
        canvas.drawText("Rides & Income (${trips.size})", margin, y, sectionPaint)
        y += 18f
        if (trips.isEmpty()) {
            canvas.drawText("No trips recorded in this selection.", margin, y, bodyPaint)
            y += 18f
        } else {
            for (t in trips.take(100)) {
                ensureSpace(22f)
                val vName = vehiclesById[t.vehicleId]?.name ?: ""
                val line = "${DateAndFormatUtils.formatShortDate(t.tripDateMillis)} | $vName | ${t.fromLocation} -> ${t.toLocation} (${DateAndFormatUtils.formatKm(t.totalKm)})"
                canvas.drawText(line.take(66), margin, y, bodyPaint)
                canvas.drawText("+${DateAndFormatUtils.formatInr(t.totalIncome)}", 470f, y, incomePaint)
                y += 17f
            }
        }

        y += 10f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 22f

        // Expenses
        ensureSpace(30f)
        canvas.drawText("Vehicle Expenses (${expenses.size})", margin, y, sectionPaint)
        y += 18f
        if (expenses.isEmpty()) {
            canvas.drawText("No expenses recorded in this selection.", margin, y, bodyPaint)
            y += 18f
        } else {
            for (e in expenses.take(100)) {
                ensureSpace(22f)
                val vName = vehiclesById[e.vehicleId]?.name ?: ""
                val desc = e.description.ifBlank { e.subCategory }
                val line = "${DateAndFormatUtils.formatShortDate(e.expenseDateMillis)} | $vName | ${e.subCategory}: $desc"
                canvas.drawText(line.take(66), margin, y, bodyPaint)
                canvas.drawText("-${DateAndFormatUtils.formatInr(e.amount)}", 470f, y, expensePaint)
                y += 17f
            }
        }

        document.finishPage(page)
        val out = java.io.ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return out.toByteArray()
    }

    fun serializeBackupJson(snapshot: BackupSnapshot): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("appName", "Car / Bike Khata - Expense Tracker")
        root.put("exportedAtMillis", System.currentTimeMillis())

        val vehiclesArray = JSONArray()
        for (v in snapshot.vehicles) {
            vehiclesArray.put(JSONObject().apply {
                put("id", v.id)
                put("name", v.name)
                put("registrationNumber", v.registrationNumber)
                put("vehicleType", v.vehicleType)
                put("fuelType", v.fuelType)
                put("model", v.model)
                put("startingOdometerKm", v.startingOdometerKm)
                put("purchaseDateMillis", v.purchaseDateMillis ?: JSONObject.NULL)
                put("isActive", v.isActive)
                put("createdAtMillis", v.createdAtMillis)
                put("defaultPlatform", v.defaultPlatform)
            })
        }
        root.put("vehicles", vehiclesArray)

        val tripsArray = JSONArray()
        for (t in snapshot.trips) {
            tripsArray.put(JSONObject().apply {
                put("id", t.id)
                put("vehicleId", t.vehicleId)
                put("tripDateMillis", t.tripDateMillis)
                put("fromLocation", t.fromLocation)
                put("toLocation", t.toLocation)
                put("startingKm", t.startingKm)
                put("endingKm", t.endingKm)
                put("totalKm", t.totalKm)
                put("fareAmount", t.fareAmount)
                put("extraCharges", t.extraCharges)
                put("totalIncome", t.totalIncome)
                put("paymentMode", t.paymentMode)
                put("notes", t.notes)
                put("createdAtMillis", t.createdAtMillis)
                put("platform", t.platform)
            })
        }
        root.put("trips", tripsArray)

        val categoriesArray = JSONArray()
        for (c in snapshot.categories) {
            categoriesArray.put(JSONObject().apply {
                put("id", c.id)
                put("groupType", c.groupType)
                put("name", c.name)
                put("isDefault", c.isDefault)
            })
        }
        root.put("expenseCategories", categoriesArray)

        val expensesArray = JSONArray()
        for (e in snapshot.expenses) {
            expensesArray.put(JSONObject().apply {
                put("id", e.id)
                put("vehicleId", e.vehicleId)
                put("tripId", e.tripId ?: JSONObject.NULL)
                put("categoryId", e.categoryId)
                put("categoryGroup", e.categoryGroup)
                put("subCategory", e.subCategory)
                put("expenseDateMillis", e.expenseDateMillis)
                put("amount", e.amount)
                put("paymentMode", e.paymentMode)
                put("description", e.description)
                put("notes", e.notes)
                put("fuelType", e.fuelType ?: JSONObject.NULL)
                put("fuelQuantity", e.fuelQuantity ?: JSONObject.NULL)
                put("pricePerUnit", e.pricePerUnit ?: JSONObject.NULL)
                put("odometerKm", e.odometerKm ?: JSONObject.NULL)
                put("fuelStationName", e.fuelStationName ?: JSONObject.NULL)
                put("tollPlazaName", e.tollPlazaName ?: JSONObject.NULL)
                put("routeLocation", e.routeLocation ?: JSONObject.NULL)
                put("createdAtMillis", e.createdAtMillis)
            })
        }
        root.put("expenses", expensesArray)

        val paymentsArray = JSONArray()
        for (p in snapshot.paymentRecords) {
            paymentsArray.put(JSONObject().apply {
                put("id", p.id)
                put("vehicleId", p.vehicleId)
                put("referenceType", p.referenceType)
                put("referenceId", p.referenceId)
                put("amount", p.amount)
                put("paymentMode", p.paymentMode)
                put("recordDateMillis", p.recordDateMillis)
                put("description", p.description)
            })
        }
        root.put("paymentRecords", paymentsArray)

        root.put("appSettings", JSONObject().apply {
            put("selectedVehicleId", snapshot.settings.selectedVehicleId ?: JSONObject.NULL)
            put("currencySymbol", snapshot.settings.currencySymbol)
            put("defaultPaymentMode", snapshot.settings.defaultPaymentMode)
        })

        return root.toString(2)
    }

    fun parseBackupJson(jsonString: String): BackupSnapshot {
        val root = JSONObject(jsonString)
        val vehicles = mutableListOf<VehicleEntity>()
        val vArr = root.optJSONArray("vehicles") ?: JSONArray()
        for (i in 0 until vArr.length()) {
            val o = vArr.getJSONObject(i)
            vehicles.add(
                VehicleEntity(
                    id = o.optLong("id"),
                    name = o.getString("name"),
                    registrationNumber = o.getString("registrationNumber"),
                    vehicleType = o.optString("vehicleType", "Sedan"),
                    fuelType = o.optString("fuelType", "Petrol"),
                    model = o.optString("model", ""),
                    startingOdometerKm = o.optDouble("startingOdometerKm", 0.0),
                    purchaseDateMillis = if (o.isNull("purchaseDateMillis")) null else o.optLong("purchaseDateMillis"),
                    isActive = o.optBoolean("isActive", true),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                    defaultPlatform = o.optString("defaultPlatform", "Direct")
                )
            )
        }

        val trips = mutableListOf<TripEntity>()
        val tArr = root.optJSONArray("trips") ?: JSONArray()
        for (i in 0 until tArr.length()) {
            val o = tArr.getJSONObject(i)
            trips.add(
                TripEntity(
                    id = o.optLong("id"),
                    vehicleId = o.getLong("vehicleId"),
                    tripDateMillis = o.getLong("tripDateMillis"),
                    fromLocation = o.getString("fromLocation"),
                    toLocation = o.getString("toLocation"),
                    startingKm = o.optDouble("startingKm", 0.0),
                    endingKm = o.optDouble("endingKm", 0.0),
                    totalKm = o.optDouble("totalKm", 0.0),
                    fareAmount = o.optDouble("fareAmount", 0.0),
                    extraCharges = o.optDouble("extraCharges", 0.0),
                    totalIncome = o.optDouble("totalIncome", 0.0),
                    paymentMode = o.optString("paymentMode", "Cash"),
                    notes = o.optString("notes", ""),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                    platform = o.optString("platform", "Direct")
                )
            )
        }

        val categories = mutableListOf<ExpenseCategoryEntity>()
        val cArr = root.optJSONArray("expenseCategories") ?: JSONArray()
        for (i in 0 until cArr.length()) {
            val o = cArr.getJSONObject(i)
            categories.add(
                ExpenseCategoryEntity(
                    id = o.optLong("id"),
                    groupType = o.getString("groupType"),
                    name = o.getString("name"),
                    isDefault = o.optBoolean("isDefault", true)
                )
            )
        }

        val expenses = mutableListOf<ExpenseEntity>()
        val eArr = root.optJSONArray("expenses") ?: JSONArray()
        for (i in 0 until eArr.length()) {
            val o = eArr.getJSONObject(i)
            expenses.add(
                ExpenseEntity(
                    id = o.optLong("id"),
                    vehicleId = o.getLong("vehicleId"),
                    tripId = if (o.isNull("tripId")) null else o.optLong("tripId"),
                    categoryId = o.optLong("categoryId", 0L),
                    categoryGroup = o.getString("categoryGroup"),
                    subCategory = o.getString("subCategory"),
                    expenseDateMillis = o.getLong("expenseDateMillis"),
                    amount = o.optDouble("amount", 0.0),
                    paymentMode = o.optString("paymentMode", "Cash"),
                    description = o.optString("description", ""),
                    notes = o.optString("notes", ""),
                    fuelType = if (o.isNull("fuelType")) null else o.optString("fuelType"),
                    fuelQuantity = if (o.isNull("fuelQuantity")) null else o.optDouble("fuelQuantity"),
                    pricePerUnit = if (o.isNull("pricePerUnit")) null else o.optDouble("pricePerUnit"),
                    odometerKm = if (o.isNull("odometerKm")) null else o.optDouble("odometerKm"),
                    fuelStationName = if (o.isNull("fuelStationName")) null else o.optString("fuelStationName"),
                    tollPlazaName = if (o.isNull("tollPlazaName")) null else o.optString("tollPlazaName"),
                    routeLocation = if (o.isNull("routeLocation")) null else o.optString("routeLocation"),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
            )
        }

        val payments = mutableListOf<PaymentRecordEntity>()
        val pArr = root.optJSONArray("paymentRecords") ?: JSONArray()
        for (i in 0 until pArr.length()) {
            val o = pArr.getJSONObject(i)
            payments.add(
                PaymentRecordEntity(
                    id = o.optLong("id"),
                    vehicleId = o.getLong("vehicleId"),
                    referenceType = o.getString("referenceType"),
                    referenceId = o.getLong("referenceId"),
                    amount = o.optDouble("amount", 0.0),
                    paymentMode = o.optString("paymentMode", "Cash"),
                    recordDateMillis = o.getLong("recordDateMillis"),
                    description = o.optString("description", "")
                )
            )
        }

        val settingsObj = root.optJSONObject("appSettings")
        val settings = AppSettingsEntity(
            id = 1,
            selectedVehicleId = if (settingsObj == null || settingsObj.isNull("selectedVehicleId")) null else settingsObj.optLong("selectedVehicleId"),
            currencySymbol = settingsObj?.optString("currencySymbol", "₹") ?: "₹",
            defaultPaymentMode = settingsObj?.optString("defaultPaymentMode", "UPI") ?: "UPI"
        )

        return BackupSnapshot(
            vehicles = vehicles,
            trips = trips,
            categories = categories,
            expenses = expenses,
            paymentRecords = payments,
            settings = settings
        )
    }

    fun shareFile(context: Context, fileName: String, mimeType: String, bytes: ByteArray) {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "CabLedger Report - $fileName")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share via")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun csvEscape(value: String): String {
        val cleaned = value.replace("\n", " ").replace("\r", " ")
        return if (cleaned.contains(",") || cleaned.contains("\"")) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }
}
