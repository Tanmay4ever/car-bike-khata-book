package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.VehicleEntity
import com.example.domain.util.DateAndFormatUtils
import com.example.domain.model.RidePlatform
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.vehicleTypeIcon
import com.example.ui.theme.LocalCabSemanticColors
import com.example.ui.viewmodel.CabLedgerUiState

private val VEHICLE_TYPES = listOf("Bike", "Scooter", "EV Bike", "Sedan", "SUV", "Hatchback", "EV Cab", "Auto", "Tempo Traveller", "Other")
private val FUEL_TYPES = listOf("Petrol", "Diesel", "CNG", "EV", "Hybrid")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehiclesScreen(
    state: CabLedgerUiState,
    onNavigateBack: () -> Unit,
    onSaveVehicle: (VehicleEntity) -> Unit,
    onDeleteVehicle: (VehicleEntity) -> Unit,
    onSelectVehicle: (Long?) -> Unit
) {
    val semantic = LocalCabSemanticColors.current
    var showFormDialog by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var vehicleToDelete by remember { mutableStateOf<VehicleEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manage Vehicles") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingVehicle = null
                    showFormDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("vehicles_fab_add")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Vehicle")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.vehicles.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.DirectionsCar,
                        title = "No Vehicles Added",
                        subtitle = "Add your car, cab, or bike details including registration number, fuel type, and rider platform (Rapido, Uber, Ola, Direct).",
                        actionLabel = "Add Vehicle",
                        onAction = {
                            editingVehicle = null
                            showFormDialog = true
                        }
                    )
                }
            } else {
                items(state.vehicles, key = { it.id }) { vehicle ->
                    val isSelected = state.selectedVehicleId == vehicle.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onSelectVehicle(vehicle.id) }
                            .testTag("vehicle_card_${vehicle.id}"),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = vehicleTypeIcon(vehicle.vehicleType),
                                    contentDescription = vehicle.name,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = vehicle.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isSelected) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Active Vehicle",
                                            tint = semantic.income,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${vehicle.registrationNumber} • ${vehicle.vehicleType} • ${vehicle.fuelType} • ${vehicle.defaultPlatform}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val modelInfo = buildString {
                                    if (vehicle.model.isNotBlank()) append("${vehicle.model} • ")
                                    append("Start Odo: ${vehicle.startingOdometerKm.toLong()} km")
                                    vehicle.purchaseDateMillis?.let {
                                        append(" • Bought ${DateAndFormatUtils.formatShortDate(it)}")
                                    }
                                }
                                Text(
                                    text = modelInfo,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingVehicle = vehicle
                                    showFormDialog = true
                                }
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit Vehicle", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { vehicleToDelete = vehicle }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete Vehicle", tint = semantic.expense)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        VehicleFormDialog(
            existing = editingVehicle,
            onSave = { vehicle ->
                onSaveVehicle(vehicle)
                showFormDialog = false
            },
            onDismiss = { showFormDialog = false }
        )
    }

    vehicleToDelete?.let { vehicle ->
        ConfirmDeleteDialog(
            title = "Delete Vehicle?",
            message = "Deleting ${vehicle.name} (${vehicle.registrationNumber}) will also permanently remove all trips and expenses associated with this vehicle.",
            onConfirm = {
                onDeleteVehicle(vehicle)
                vehicleToDelete = null
            },
            onDismiss = { vehicleToDelete = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VehicleFormDialog(
    existing: VehicleEntity?,
    onSave: (VehicleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = LocalCabSemanticColors.current
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var regNumber by remember(existing) { mutableStateOf(existing?.registrationNumber ?: "") }
    var vehicleType by remember(existing) { mutableStateOf(existing?.vehicleType ?: "Bike") }
    var fuelType by remember(existing) { mutableStateOf(existing?.fuelType ?: "Petrol") }
    var defaultPlatform by remember(existing) { mutableStateOf(existing?.defaultPlatform ?: "Rapido") }
    var model by remember(existing) { mutableStateOf(existing?.model ?: "") }
    var startingOdoText by remember(existing) {
        mutableStateOf(existing?.startingOdometerKm?.let { it.toLong().toString() } ?: "0")
    }
    var purchaseDateMillis by remember(existing) { mutableStateOf(existing?.purchaseDateMillis) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Vehicle" else "Edit Vehicle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Vehicle Name *") },
                    placeholder = { Text("e.g. Splendor Rapido / Dzire Cab") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vehicle_name_input")
                )
                OutlinedTextField(
                    value = regNumber,
                    onValueChange = { regNumber = it.uppercase(); errorMsg = null },
                    label = { Text("Registration Number *") },
                    placeholder = { Text("e.g. MH 02 AB 1234") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vehicle_reg_input")
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model / Year") },
                    placeholder = { Text("e.g. Maruti Dzire 2023") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = startingOdoText,
                    onValueChange = { startingOdoText = it; errorMsg = null },
                    label = { Text("Starting Odometer KM *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vehicle_odo_input")
                )

                Text("Vehicle Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VEHICLE_TYPES.forEach { t ->
                        FilterChip(
                            selected = vehicleType == t,
                            onClick = { vehicleType = t },
                            label = { Text(t) }
                        )
                    }
                }

                Text("Fuel Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FUEL_TYPES.forEach { f ->
                        FilterChip(
                            selected = fuelType == f,
                            onClick = { fuelType = f },
                            label = { Text(f) }
                        )
                    }
                }

                Text("Primary Ride Platform", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RidePlatform.labels.forEach { p ->
                        FilterChip(
                            selected = defaultPlatform == p,
                            onClick = { defaultPlatform = p },
                            label = { Text(p) }
                        )
                    }
                }

                if (purchaseDateMillis != null) {
                    DatePickerField(
                        label = "Purchase Date (Optional)",
                        selectedMillis = purchaseDateMillis!!,
                        onDateSelected = { purchaseDateMillis = it }
                    )
                    TextButton(onClick = { purchaseDateMillis = null }) {
                        Text("Clear Purchase Date")
                    }
                } else {
                    OutlinedButton(
                        onClick = { purchaseDateMillis = System.currentTimeMillis() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Set Purchase Date (Optional)")
                    }
                }

                errorMsg?.let { err ->
                    Text(err, color = semantic.expense, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val odo = startingOdoText.toDoubleOrNull()
                    errorMsg = when {
                        name.isBlank() -> "Enter a vehicle name."
                        regNumber.isBlank() -> "Enter the registration number."
                        odo == null || odo < 0.0 -> "Enter a valid non-negative odometer reading."
                        else -> null
                    }
                    if (errorMsg == null) {
                        onSave(
                            VehicleEntity(
                                id = existing?.id ?: 0L,
                                name = name.trim(),
                                registrationNumber = regNumber.trim(),
                                vehicleType = vehicleType,
                                fuelType = fuelType,
                                model = model.trim(),
                                startingOdometerKm = odo!!,
                                purchaseDateMillis = purchaseDateMillis,
                                isActive = existing?.isActive ?: true,
                                createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis(),
                                defaultPlatform = defaultPlatform
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_vehicle_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
