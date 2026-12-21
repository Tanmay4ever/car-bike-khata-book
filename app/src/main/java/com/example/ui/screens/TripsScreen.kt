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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import com.example.domain.model.TripWithProfit
import com.example.domain.util.DateAndFormatUtils
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VehicleSelectorChip
import com.example.ui.theme.LocalCabSemanticColors
import com.example.ui.viewmodel.CabLedgerUiState

@Composable
fun TripsScreen(
    state: CabLedgerUiState,
    onSelectVehicle: (Long?) -> Unit,
    onManageVehicles: () -> Unit,
    onAddRide: () -> Unit,
    onTripClick: (Long) -> Unit,
    onEditTrip: (Long) -> Unit,
    onDeleteTrip: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalCabSemanticColors.current
    var tripToDelete by remember { mutableStateOf<TripWithProfit?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddRide,
                containerColor = semantic.income,
                contentColor = Color.White,
                modifier = Modifier.testTag("trips_fab_add_ride")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Ride")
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
                            text = "Trips & Rides",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${state.tripsWithProfit.size} rides • ${DateAndFormatUtils.formatKm(state.allTimeSummary.totalKm)}",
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

            if (state.tripsWithProfit.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.DirectionsCar,
                        title = "No Rides Recorded",
                        subtitle = "Record each car, cab, or bike ride (Rapido, Uber, Ola, Direct) to see distance, income, linked costs, and net trip profit.",
                        actionLabel = if (state.vehicles.isEmpty()) "Add Vehicle First" else "Add First Ride",
                        onAction = if (state.vehicles.isEmpty()) onManageVehicles else onAddRide
                    )
                }
            } else {
                items(state.tripsWithProfit, key = { it.trip.id }) { item ->
                    TripProfitCard(
                        item = item,
                        onClick = { onTripClick(item.trip.id) },
                        onEdit = { onEditTrip(item.trip.id) },
                        onDelete = { tripToDelete = item }
                    )
                }
            }
        }
    }

    tripToDelete?.let { item ->
        ConfirmDeleteDialog(
            title = "Delete Ride?",
            message = "Delete ride ${item.trip.fromLocation} → ${item.trip.toLocation} (${DateAndFormatUtils.formatInr(item.trip.totalIncome)})? Any linked expenses will become general vehicle expenses.",
            onConfirm = {
                onDeleteTrip(item.trip.id)
                tripToDelete = null
            },
            onDismiss = { tripToDelete = null }
        )
    }
}

@Composable
private fun TripProfitCard(
    item: TripWithProfit,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = LocalCabSemanticColors.current
    val trip = item.trip
    val profitColor = if (item.netProfit >= 0) semantic.income else semantic.expense

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("trip_card_${trip.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Route,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${trip.fromLocation} → ${trip.toLocation}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val platformTag = if (trip.platform.isNotBlank() && trip.platform != "Direct") " • ${trip.platform}" else ""
                        Text(
                            text = "${DateAndFormatUtils.formatDate(trip.tripDateMillis)} • ${item.vehicleName}$platformTag",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit Ride",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete Ride",
                            tint = semantic.expense,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Distance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(DateAndFormatUtils.formatKm(trip.totalKm), style = MaterialTheme.typography.labelLarge)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Ride Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        DateAndFormatUtils.formatInr(trip.totalIncome),
                        style = MaterialTheme.typography.labelLarge,
                        color = semantic.income,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Trip Costs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        DateAndFormatUtils.formatInr(item.totalLinkedExpense),
                        style = MaterialTheme.typography.labelLarge,
                        color = semantic.expense
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Net Profit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        DateAndFormatUtils.formatInr(item.netProfit),
                        style = MaterialTheme.typography.titleSmall,
                        color = profitColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
