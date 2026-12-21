package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.TripEntity
import com.example.domain.model.PeriodSummary
import com.example.domain.util.DateAndFormatUtils
import com.example.domain.util.FinancialCalculator
import com.example.ui.components.ScrollToBottomOrTopButton
import com.example.ui.components.VehicleSelectorChip
import com.example.ui.theme.LocalCabSemanticColors
import com.example.ui.viewmodel.CabLedgerUiState
import kotlinx.coroutines.launch

private enum class ReportScope(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    CUSTOM("Custom Range")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    state: CabLedgerUiState,
    onSelectVehicle: (Long?) -> Unit,
    onManageVehicles: () -> Unit,
    onOpenTransactionHistory: () -> Unit,
    onExportCsv: (Uri, String, PeriodSummary, List<TripEntity>, List<ExpenseEntity>) -> Unit,
    onExportPdf: (Uri, String, PeriodSummary, List<TripEntity>, List<ExpenseEntity>) -> Unit,
    onShareReport: (Boolean, String, PeriodSummary, List<TripEntity>, List<ExpenseEntity>) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalCabSemanticColors.current
    var selectedScope by remember { mutableStateOf(ReportScope.MONTHLY) }
    var customStart by remember { mutableStateOf<Long?>(null) }
    var customEnd by remember { mutableStateOf<Long?>(null) }
    var showDateRangePicker by remember { mutableStateOf(false) }

    val now = remember { System.currentTimeMillis() }
    val activeRange = remember(selectedScope, customStart, customEnd, now) {
        when (selectedScope) {
            ReportScope.DAILY -> DateAndFormatUtils.todayRange(now)
            ReportScope.WEEKLY -> DateAndFormatUtils.thisWeekRange(now)
            ReportScope.MONTHLY -> DateAndFormatUtils.thisMonthRange(now)
            ReportScope.CUSTOM -> {
                val s = customStart
                val e = customEnd
                if (s != null && e != null) {
                    DateAndFormatUtils.startOfDay(s) to DateAndFormatUtils.endOfDay(e)
                } else {
                    DateAndFormatUtils.thisMonthRange(now)
                }
            }
        }
    }

    val scopedTrips = remember(state.filteredTrips, activeRange) {
        state.filteredTrips.filter { it.tripDateMillis in activeRange.first..activeRange.second }
    }
    val scopedExpenses = remember(state.filteredExpenses, activeRange) {
        state.filteredExpenses.filter { it.expenseDateMillis in activeRange.first..activeRange.second }
    }
    val scopedSummary = remember(scopedTrips, scopedExpenses) {
        FinancialCalculator.calculatePeriodSummary(scopedTrips, scopedExpenses)
    }

    val scopeTitle = remember(selectedScope, activeRange, state.selectedVehicle) {
        val vName = state.selectedVehicle?.name ?: "All Vehicles"
        "$vName • ${selectedScope.label} (${DateAndFormatUtils.formatShortDate(activeRange.first)} - ${DateAndFormatUtils.formatShortDate(activeRange.second)})"
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) onExportCsv(uri, scopeTitle, scopedSummary, scopedTrips, scopedExpenses)
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onExportPdf(uri, scopeTitle, scopedSummary, scopedTrips, scopedExpenses)
    }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 76.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Reports & Analytics",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = state.selectedVehicle?.name ?: "All Vehicles",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                VehicleSelectorChip(
                    vehicles = state.vehicles,
                    selectedVehicleId = state.selectedVehicleId,
                    onSelectVehicle = onSelectVehicle,
                    onManageVehicles = onManageVehicles
                )
            }
        }

        // Scope filter chips + Transaction History shortcut
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportScope.entries.forEach { scope ->
                    FilterChip(
                        selected = selectedScope == scope,
                        onClick = {
                            if (scope == ReportScope.CUSTOM) {
                                showDateRangePicker = true
                            } else {
                                selectedScope = scope
                            }
                        },
                        label = { Text(scope.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        // Daily, Weekly, Monthly Report Cards
        item {
            when (selectedScope) {
                ReportScope.DAILY -> {
                    ReportSummaryCard(
                        title = "Daily Report (Today)",
                        rows = listOf(
                            Triple("Total Trips", "${state.todaySummary.totalTrips}", MaterialTheme.colorScheme.onSurface),
                            Triple("Total KM", DateAndFormatUtils.formatKm(state.todaySummary.totalKm), MaterialTheme.colorScheme.onSurface),
                            Triple("Total Income", DateAndFormatUtils.formatInr(state.todaySummary.totalIncome), semantic.income),
                            Triple("Total Expenses", DateAndFormatUtils.formatInr(state.todaySummary.totalExpenses), semantic.expense),
                            Triple(
                                "Net Profit",
                                DateAndFormatUtils.formatInr(state.todaySummary.netProfit),
                                if (state.todaySummary.netProfit >= 0) semantic.income else semantic.expense
                            )
                        )
                    )
                }
                ReportScope.WEEKLY -> {
                    ReportSummaryCard(
                        title = "Weekly Report (This Week)",
                        rows = listOf(
                            Triple("Weekly Income", DateAndFormatUtils.formatInr(state.weekSummary.totalIncome), semantic.income),
                            Triple("Weekly Expenses", DateAndFormatUtils.formatInr(state.weekSummary.totalExpenses), semantic.expense),
                            Triple(
                                "Weekly Profit",
                                DateAndFormatUtils.formatInr(state.weekSummary.netProfit),
                                if (state.weekSummary.netProfit >= 0) semantic.income else semantic.expense
                            ),
                            Triple("Total KM", DateAndFormatUtils.formatKm(state.weekSummary.totalKm), MaterialTheme.colorScheme.onSurface),
                            Triple("Total Trips", "${state.weekSummary.totalTrips}", MaterialTheme.colorScheme.onSurface)
                        )
                    )
                }
                ReportScope.MONTHLY, ReportScope.CUSTOM -> {
                    val title = if (selectedScope == ReportScope.MONTHLY) "Monthly Report (This Month)" else "Custom Period Report"
                    ReportSummaryCard(
                        title = title,
                        rows = listOf(
                            Triple("Total Income", DateAndFormatUtils.formatInr(scopedSummary.totalIncome), semantic.income),
                            Triple("Fuel Cost", DateAndFormatUtils.formatInr(scopedSummary.fuelCost), semantic.fuelAccent),
                            Triple("Toll Cost", DateAndFormatUtils.formatInr(scopedSummary.tollCost), semantic.tollAccent),
                            Triple("Driver Cost", DateAndFormatUtils.formatInr(scopedSummary.driverCost), semantic.driverAccent),
                            Triple("Maintenance Cost", DateAndFormatUtils.formatInr(scopedSummary.maintenanceCost), semantic.maintenanceAccent),
                            Triple("Other Expenses", DateAndFormatUtils.formatInr(scopedSummary.otherCost), semantic.otherAccent),
                            Triple("Total Expenses", DateAndFormatUtils.formatInr(scopedSummary.totalExpenses), semantic.expense),
                            Triple(
                                "Net Profit",
                                DateAndFormatUtils.formatInr(scopedSummary.netProfit),
                                if (scopedSummary.netProfit >= 0) semantic.income else semantic.expense
                            )
                        )
                    )
                }
            }
        }

        // Performance Analytics Grid
        item {
            Text("Unit Economics & Analytics", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticTile(
                        label = "Fuel Cost / KM",
                        value = DateAndFormatUtils.formatInrPrecise(scopedSummary.fuelCostPerKm),
                        valueColor = semantic.fuelAccent,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticTile(
                        label = "Income / KM",
                        value = DateAndFormatUtils.formatInrPrecise(scopedSummary.incomePerKm),
                        valueColor = semantic.income,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticTile(
                        label = "Expense / KM",
                        value = DateAndFormatUtils.formatInrPrecise(scopedSummary.expensePerKm),
                        valueColor = semantic.expense,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticTile(
                        label = "Profit / KM",
                        value = DateAndFormatUtils.formatInrPrecise(scopedSummary.profitPerKm),
                        valueColor = if (scopedSummary.profitPerKm >= 0) semantic.income else semantic.expense,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticTile(
                        label = "Avg Trip Income",
                        value = DateAndFormatUtils.formatInr(scopedSummary.avgTripIncome),
                        valueColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticTile(
                        label = "Monthly KM",
                        value = DateAndFormatUtils.formatKm(state.monthSummary.totalKm),
                        valueColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Expense Category Breakdown Visual Bars
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Expense Category Breakdown", style = MaterialTheme.typography.titleMedium)
                    val totalExp = scopedSummary.totalExpenses.coerceAtLeast(1.0)
                    val items = listOf(
                        Triple("Fuel", scopedSummary.fuelCost, semantic.fuelAccent),
                        Triple("Toll", scopedSummary.tollCost, semantic.tollAccent),
                        Triple("Driver", scopedSummary.driverCost, semantic.driverAccent),
                        Triple("Maintenance", scopedSummary.maintenanceCost, semantic.maintenanceAccent),
                        Triple("Other", scopedSummary.otherCost, semantic.otherAccent)
                    )
                    items.forEach { (label, amount, barColor) ->
                        val ratio = (amount / totalExp).toFloat().coerceIn(0f, 1f)
                        val pct = if (scopedSummary.totalExpenses > 0) (ratio * 100).toInt() else 0
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("$label ($pct%)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(DateAndFormatUtils.formatInr(amount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(ratio)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(barColor)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Export & Transaction History Actions
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Export & History", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { csvLauncher.launch("CarKhata_Report.csv") },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reports_export_csv_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CSV")
                        }
                        Button(
                            onClick = { pdfLauncher.launch("CarKhata_Report.pdf") },
                            colors = ButtonDefaults.buttonColors(containerColor = semantic.navyHeroSecondary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reports_export_pdf_button")
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onShareReport(true, scopeTitle, scopedSummary, scopedTrips, scopedExpenses) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share PDF")
                        }
                        OutlinedButton(
                            onClick = onOpenTransactionHistory,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("History")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

        ScrollToBottomOrTopButton(
            listState = listState,
            onJumpBottom = {
                coroutineScope.launch {
                    val lastIdx = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                    listState.animateScrollToItem(lastIdx)
                }
            },
            onJumpTop = {
                coroutineScope.launch {
                    listState.animateScrollToItem(0)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showDateRangePicker) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStart,
            initialSelectedEndDateMillis = customEnd
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = rangeState.selectedStartDateMillis
                        val e = rangeState.selectedEndDateMillis ?: s
                        if (s != null && e != null) {
                            customStart = s
                            customEnd = e
                            selectedScope = ReportScope.CUSTOM
                        }
                        showDateRangePicker = false
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(state = rangeState, modifier = Modifier.height(440.dp))
        }
    }
}

@Composable
private fun ReportSummaryCard(
    title: String,
    rows: List<Triple<String, String, Color>>
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            HorizontalDivider()
            rows.forEachIndexed { index, (label, value, color) ->
                val isLast = index == rows.lastIndex
                if (isLast) HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        style = if (isLast) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal
                    )
                    Text(
                        text = value,
                        style = if (isLast) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyticTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
    }
}
