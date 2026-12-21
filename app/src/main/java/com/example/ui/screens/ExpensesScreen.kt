package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ExpenseEntity
import com.example.domain.model.ExpenseGroup
import com.example.domain.util.DateAndFormatUtils
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VehicleSelectorChip
import com.example.ui.components.expenseGroupColor
import com.example.ui.components.expenseGroupIcon
import com.example.ui.theme.LocalCabSemanticColors
import com.example.ui.viewmodel.CabLedgerUiState

@Composable
fun ExpensesScreen(
    state: CabLedgerUiState,
    onSelectVehicle: (Long?) -> Unit,
    onManageVehicles: () -> Unit,
    onAddExpense: (String?) -> Unit,
    onEditExpense: (Long) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalCabSemanticColors.current
    var selectedGroup by remember { mutableStateOf<ExpenseGroup?>(null) }
    var expenseToDelete by remember { mutableStateOf<ExpenseEntity?>(null) }

    val vehiclesById = remember(state.vehicles) { state.vehicles.associateBy { it.id } }
    val tripsById = remember(state.allTrips) { state.allTrips.associateBy { it.id } }

    val visibleExpenses = remember(state.filteredExpenses, selectedGroup) {
        if (selectedGroup == null) {
            state.filteredExpenses
        } else {
            state.filteredExpenses.filter { it.categoryGroup == selectedGroup!!.code }
        }
    }
    val totalFilteredAmount = remember(visibleExpenses) { visibleExpenses.sumOf { it.amount } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onAddExpense(selectedGroup?.code) },
                containerColor = semantic.expense,
                contentColor = Color.White,
                modifier = Modifier.testTag("expenses_fab_add")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Expense")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Vehicle Expenses",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${visibleExpenses.size} entries • Total ${DateAndFormatUtils.formatInr(totalFilteredAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.expense,
                            fontWeight = FontWeight.SemiBold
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

            // Category Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedGroup == null,
                        onClick = { selectedGroup = null },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    ExpenseGroup.entries.forEach { group ->
                        FilterChip(
                            selected = selectedGroup == group,
                            onClick = { selectedGroup = if (selectedGroup == group) null else group },
                            leadingIcon = {
                                Icon(
                                    imageVector = expenseGroupIcon(group.code),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(group.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            if (visibleExpenses.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Wallet,
                        title = "No Expenses Found",
                        subtitle = "Log fuel, tolls, driver charges, maintenance, or other vehicle costs to track your real profit.",
                        actionLabel = if (state.vehicles.isEmpty()) "Add Vehicle First" else "Add Expense",
                        onAction = if (state.vehicles.isEmpty()) onManageVehicles else {
                            { onAddExpense(selectedGroup?.code) }
                        }
                    )
                }
            } else {
                items(visibleExpenses, key = { it.id }) { exp ->
                    val accent = expenseGroupColor(exp.categoryGroup)
                    val vehicleName = vehiclesById[exp.vehicleId]?.name ?: "Vehicle"
                    val linkedTrip = exp.tripId?.let { tripsById[it] }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onEditExpense(exp.id) }
                            .testTag("expense_card_${exp.id}"),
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
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = expenseGroupIcon(exp.categoryGroup),
                                    contentDescription = exp.subCategory,
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = exp.subCategory,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val detailText = buildString {
                                    append(vehicleName)
                                    if (exp.description.isNotBlank()) {
                                        append(" • ")
                                        append(exp.description)
                                    }
                                    if (exp.fuelQuantity != null && exp.fuelQuantity > 0) {
                                        append(" • ${exp.fuelQuantity} units")
                                    }
                                }
                                Text(
                                    text = detailText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val linkLabel = if (linkedTrip != null) {
                                    "Trip: ${linkedTrip.fromLocation} → ${linkedTrip.toLocation}"
                                } else {
                                    "General Vehicle Expense"
                                }
                                Text(
                                    text = "${DateAndFormatUtils.formatDate(exp.expenseDateMillis)} • ${exp.paymentMode} • $linkLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (linkedTrip != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "-${DateAndFormatUtils.formatInr(exp.amount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.expense
                                )
                                Row {
                                    IconButton(
                                        onClick = { onEditExpense(exp.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Edit Expense",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { expenseToDelete = exp },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "Delete Expense",
                                            tint = semantic.expense,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    expenseToDelete?.let { exp ->
        ConfirmDeleteDialog(
            title = "Delete Expense?",
            message = "Delete ${exp.subCategory} (${DateAndFormatUtils.formatInr(exp.amount)}) on ${DateAndFormatUtils.formatDate(exp.expenseDateMillis)}?",
            onConfirm = {
                onDeleteExpense(exp.id)
                expenseToDelete = null
            },
            onDismiss = { expenseToDelete = null }
        )
    }
}
