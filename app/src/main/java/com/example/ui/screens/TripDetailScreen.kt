package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ExpenseEntity
import com.example.domain.util.DateAndFormatUtils
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.expenseGroupColor
import com.example.ui.components.expenseGroupIcon
import com.example.ui.theme.LocalCabSemanticColors
import com.example.ui.viewmodel.CabLedgerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDetailScreen(
    state: CabLedgerUiState,
    tripId: Long,
    onNavigateBack: () -> Unit,
    onEditTrip: (Long) -> Unit,
    onDeleteTrip: (Long) -> Unit,
    onAddExpenseForTrip: (Long, Long) -> Unit,
    onEditExpense: (Long) -> Unit,
    onDeleteExpense: (Long) -> Unit
) {
    val semantic = LocalCabSemanticColors.current
    val tripWithProfit = remember(state.tripsWithProfit, tripId, state.allTrips, state.allExpenses) {
        state.tripsWithProfit.firstOrNull { it.trip.id == tripId }
            ?: state.allTrips.firstOrNull { it.id == tripId }?.let { trip ->
                val vName = state.vehicles.firstOrNull { it.id == trip.vehicleId }?.name ?: "Vehicle"
                val linked = state.allExpenses.filter { it.tripId == trip.id }
                com.example.domain.util.FinancialCalculator.calculateTripWithProfit(trip, linked, vName)
            }
    }

    var showDeleteTripDialog by remember { mutableStateOf(false) }
    var expenseToDelete by remember { mutableStateOf<ExpenseEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Trip Profit Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (tripWithProfit != null) {
                        IconButton(onClick = { onEditTrip(tripWithProfit.trip.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Ride")
                        }
                        IconButton(onClick = { showDeleteTripDialog = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete Ride", tint = semantic.expense)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (tripWithProfit == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Trip not found.", style = MaterialTheme.typography.titleMedium)
            }
            return@Scaffold
        }

        val trip = tripWithProfit.trip
        val netColor = if (tripWithProfit.netProfit >= 0) semantic.income else semantic.expense

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Route & Odometer Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = semantic.navyHero,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "${trip.fromLocation} → ${trip.toLocation}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${DateAndFormatUtils.formatDate(trip.tripDateMillis)} • ${tripWithProfit.vehicleName} • ${trip.platform} • ${trip.paymentMode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Odometer", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                                Text(
                                    "${trip.startingKm.toLong()} → ${trip.endingKm.toLong()} km",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Total Distance", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                                Text(
                                    DateAndFormatUtils.formatKm(trip.totalKm),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFF6EE7B7),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (trip.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Notes: ${trip.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Trip-Wise Profit Calculation Card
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
                        Text(
                            text = "Trip-Wise Profit Calculation",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        BreakdownRow(
                            label = "Total Ride Income (Fare + Extra)",
                            amount = DateAndFormatUtils.formatInr(trip.totalIncome),
                            color = semantic.income,
                            bold = true
                        )
                        BreakdownRow(
                            label = "– Fuel Expense",
                            amount = DateAndFormatUtils.formatInr(tripWithProfit.fuelExpense),
                            color = semantic.expense
                        )
                        BreakdownRow(
                            label = "– Toll Expense",
                            amount = DateAndFormatUtils.formatInr(tripWithProfit.tollExpense),
                            color = semantic.expense
                        )
                        BreakdownRow(
                            label = "– Driver Cost",
                            amount = DateAndFormatUtils.formatInr(tripWithProfit.driverExpense),
                            color = semantic.expense
                        )
                        BreakdownRow(
                            label = "– Other Trip Expenses",
                            amount = DateAndFormatUtils.formatInr(tripWithProfit.otherTripExpense),
                            color = semantic.expense
                        )
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "= Net Trip Profit",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = DateAndFormatUtils.formatInr(tripWithProfit.netProfit),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = netColor
                            )
                        }
                    }
                }
            }

            // Add Expense for This Trip CTA
            item {
                Button(
                    onClick = { onAddExpenseForTrip(trip.id, trip.vehicleId) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_expense_to_trip_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Expense Linked to This Trip", fontWeight = FontWeight.SemiBold)
                }
            }

            item {
                Text(
                    text = "Linked Trip Expenses (${tripWithProfit.linkedExpenses.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (tripWithProfit.linkedExpenses.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = expenseGroupIcon("TOLL"),
                        title = "No Linked Expenses",
                        subtitle = "Only expenses connected to this trip are deducted here. General vehicle expenses are tracked separately."
                    )
                }
            } else {
                items(tripWithProfit.linkedExpenses, key = { it.id }) { exp ->
                    val accent = expenseGroupColor(exp.categoryGroup)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onEditExpense(exp.id) },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = expenseGroupIcon(exp.categoryGroup),
                                    contentDescription = exp.subCategory,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exp.subCategory, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    exp.description.ifBlank { DateAndFormatUtils.formatDate(exp.expenseDateMillis) },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "-${DateAndFormatUtils.formatInr(exp.amount)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = semantic.expense
                            )
                            IconButton(onClick = { expenseToDelete = exp }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Delete Expense",
                                    tint = semantic.expense,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteTripDialog && tripWithProfit != null) {
        ConfirmDeleteDialog(
            title = "Delete Ride?",
            message = "Delete ${tripWithProfit.trip.fromLocation} → ${tripWithProfit.trip.toLocation}? Linked expenses will remain as general vehicle expenses.",
            onConfirm = {
                showDeleteTripDialog = false
                onDeleteTrip(tripWithProfit.trip.id)
            },
            onDismiss = { showDeleteTripDialog = false }
        )
    }

    expenseToDelete?.let { exp ->
        ConfirmDeleteDialog(
            title = "Delete Expense?",
            message = "Delete ${exp.subCategory} (${DateAndFormatUtils.formatInr(exp.amount)})?",
            onConfirm = {
                onDeleteExpense(exp.id)
                expenseToDelete = null
            },
            onDismiss = { expenseToDelete = null }
        )
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    amount: String,
    color: Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = amount,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = color
        )
    }
}
