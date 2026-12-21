package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CabLedgerDatabase
import com.example.data.local.entity.ExpenseEntity
import com.example.domain.model.ExpenseGroup
import com.example.domain.model.PaymentMode
import com.example.domain.util.DateAndFormatUtils
import com.example.ui.components.DatePickerField
import com.example.ui.components.expenseGroupIcon
import com.example.ui.theme.LocalCabSemanticColors
import com.example.ui.viewmodel.CabLedgerUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditExpenseScreen(
    state: CabLedgerUiState,
    editingExpenseId: Long?,
    preselectedTripId: Long?,
    preselectedGroupCode: String?,
    onSaveExpense: (ExpenseEntity) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToVehicles: () -> Unit
) {
    val semantic = LocalCabSemanticColors.current
    val existing = remember(editingExpenseId, state.allExpenses) {
        editingExpenseId?.let { id -> state.allExpenses.firstOrNull { it.id == id } }
    }
    val prelinkedTrip = remember(preselectedTripId, state.allTrips) {
        preselectedTripId?.let { id -> state.allTrips.firstOrNull { it.id == id } }
    }

    var selectedVehicleId by remember(existing, prelinkedTrip, state.selectedVehicleId, state.vehicles) {
        mutableLongStateOf(
            existing?.vehicleId
                ?: prelinkedTrip?.vehicleId
                ?: state.selectedVehicleId
                ?: state.vehicles.firstOrNull()?.id
                ?: 0L
        )
    }

    var selectedGroup by remember(existing, preselectedGroupCode) {
        mutableStateOf(
            when {
                existing != null -> ExpenseGroup.fromCode(existing.categoryGroup)
                preselectedGroupCode != null -> ExpenseGroup.fromCode(preselectedGroupCode)
                else -> ExpenseGroup.FUEL
            }
        )
    }

    val categoriesForGroup = remember(state.categories, selectedGroup) {
        val fromDb = state.categories
            .filter { it.groupType == selectedGroup.code }
            .distinctBy { it.name }
        if (fromDb.isNotEmpty()) fromDb else CabLedgerDatabase.DEFAULT_EXPENSE_CATEGORIES.filter { it.groupType == selectedGroup.code }
    }

    var subCategory by remember(existing, selectedGroup, categoriesForGroup) {
        mutableStateOf(
            if (existing != null && existing.categoryGroup == selectedGroup.code) {
                existing.subCategory
            } else {
                categoriesForGroup.firstOrNull()?.name ?: selectedGroup.label
            }
        )
    }

    var expenseDateMillis by remember(existing, prelinkedTrip) {
        mutableLongStateOf(existing?.expenseDateMillis ?: prelinkedTrip?.tripDateMillis ?: System.currentTimeMillis())
    }
    var amountText by remember(existing) {
        mutableStateOf(existing?.amount?.let { formatExpenseNum(it) } ?: "")
    }
    var paymentMode by remember(existing, state.settings.defaultPaymentMode) {
        mutableStateOf(existing?.paymentMode ?: state.settings.defaultPaymentMode)
    }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var linkedTripId by remember(existing, preselectedTripId) {
        mutableStateOf(existing?.tripId ?: preselectedTripId)
    }

    // Fuel fields
    var fuelQuantityText by remember(existing) {
        mutableStateOf(existing?.fuelQuantity?.let { formatExpenseNum(it) } ?: "")
    }
    var pricePerUnitText by remember(existing) {
        mutableStateOf(existing?.pricePerUnit?.let { formatExpenseNum(it) } ?: "")
    }
    var odometerKmText by remember(existing) {
        mutableStateOf(existing?.odometerKm?.let { formatExpenseNum(it) } ?: "")
    }
    var fuelStationName by remember(existing) { mutableStateOf(existing?.fuelStationName ?: "") }

    // Toll fields
    var tollPlazaName by remember(existing) { mutableStateOf(existing?.tollPlazaName ?: "") }
    var routeLocation by remember(existing) { mutableStateOf(existing?.routeLocation ?: "") }

    var validationError by remember { mutableStateOf<String?>(null) }

    val tripsForVehicle = remember(state.allTrips, selectedVehicleId) {
        state.allTrips.filter { it.vehicleId == selectedVehicleId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Add Vehicle Expense" else "Edit Expense") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.vehicles.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Please add a vehicle first before recording expenses.", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onNavigateToVehicles) {
                    Text("Add Vehicle")
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Vehicle Selector
            var vehicleMenuOpen by remember { mutableStateOf(false) }
            val currentVehicle = state.vehicles.firstOrNull { it.id == selectedVehicleId } ?: state.vehicles.first()
            Box {
                Surface(
                    onClick = { vehicleMenuOpen = true },
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Vehicle", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${currentVehicle.name} (${currentVehicle.registrationNumber})", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Select vehicle")
                    }
                }
                DropdownMenu(expanded = vehicleMenuOpen, onDismissRequest = { vehicleMenuOpen = false }) {
                    state.vehicles.forEach { v ->
                        DropdownMenuItem(
                            text = { Text("${v.name} (${v.registrationNumber})") },
                            onClick = {
                                selectedVehicleId = v.id
                                if (linkedTripId != null && state.allTrips.none { it.id == linkedTripId && it.vehicleId == v.id }) {
                                    linkedTripId = null
                                }
                                vehicleMenuOpen = false
                            }
                        )
                    }
                }
            }

            // Main Expense Category Tabs
            Column {
                Text("Expense Category", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseGroup.entries.forEach { group ->
                        FilterChip(
                            selected = selectedGroup == group,
                            onClick = {
                                selectedGroup = group
                                val firstCat = state.categories.firstOrNull { it.groupType == group.code }
                                    ?: CabLedgerDatabase.DEFAULT_EXPENSE_CATEGORIES.first { it.groupType == group.code }
                                subCategory = firstCat.name
                                validationError = null
                            },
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

            // Subcategory Chips (skip single-item Toll or show cleanly)
            Column {
                Text(
                    text = if (selectedGroup == ExpenseGroup.FUEL) "Fuel Type" else "Sub-Category",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categoriesForGroup.forEach { cat ->
                        FilterChip(
                            selected = subCategory == cat.name,
                            onClick = { subCategory = cat.name },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }
            }

            DatePickerField(
                label = "Expense Date",
                selectedMillis = expenseDateMillis,
                onDateSelected = { expenseDateMillis = it }
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { newAmt ->
                    amountText = newAmt
                    validationError = null
                    // Auto-update Price Per Unit if Fuel Quantity is entered
                    if (selectedGroup == ExpenseGroup.FUEL) {
                        val amt = newAmt.toDoubleOrNull()
                        val qty = fuelQuantityText.toDoubleOrNull()
                        if (amt != null && qty != null && qty > 0.0) {
                            pricePerUnitText = String.format(java.util.Locale.US, "%.2f", amt / qty)
                        }
                    }
                },
                label = { Text("Amount Paid (₹) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )

            // Fuel-Specific Fields
            if (selectedGroup == ExpenseGroup.FUEL) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = fuelQuantityText,
                        onValueChange = { newQty ->
                            fuelQuantityText = newQty
                            val qty = newQty.toDoubleOrNull()
                            val amt = amountText.toDoubleOrNull()
                            val price = pricePerUnitText.toDoubleOrNull()
                            if (amt != null && qty != null && qty > 0.0) {
                                pricePerUnitText = String.format(java.util.Locale.US, "%.2f", amt / qty)
                            } else if (amt == null && qty != null && price != null && qty > 0.0) {
                                amountText = String.format(java.util.Locale.US, "%.2f", qty * price)
                            }
                        },
                        label = { Text("Quantity (L/KG/Unit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pricePerUnitText,
                        onValueChange = { newPrice ->
                            pricePerUnitText = newPrice
                            val qty = fuelQuantityText.toDoubleOrNull()
                            val price = newPrice.toDoubleOrNull()
                            if (qty != null && price != null && qty > 0.0 && price > 0.0) {
                                amountText = String.format(java.util.Locale.US, "%.2f", qty * price)
                            }
                        },
                        label = { Text("Price / Unit (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = odometerKmText,
                        onValueChange = { odometerKmText = it; validationError = null },
                        label = { Text("Odometer KM") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fuelStationName,
                        onValueChange = { fuelStationName = it },
                        label = { Text("Fuel Station (Opt.)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Toll-Specific Fields
            if (selectedGroup == ExpenseGroup.TOLL) {
                OutlinedTextField(
                    value = tollPlazaName,
                    onValueChange = { tollPlazaName = it },
                    label = { Text("Toll Plaza Name") },
                    placeholder = { Text("e.g. Khalapur Toll Plaza") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = routeLocation,
                    onValueChange = { routeLocation = it },
                    label = { Text("Route / Location") },
                    placeholder = { Text("e.g. Mumbai–Pune Expressway") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Trip Reference Selector (Link to Trip OR General Vehicle Expense)
            var tripMenuOpen by remember { mutableStateOf(false) }
            val selectedTrip = tripsForVehicle.firstOrNull { it.id == linkedTripId }
            Box {
                Surface(
                    onClick = { tripMenuOpen = true },
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_trip_link_selector")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Link to Trip (Optional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = selectedTrip?.let {
                                    "${it.fromLocation} → ${it.toLocation} (${DateAndFormatUtils.formatShortDate(it.tripDateMillis)})"
                                } ?: "General Vehicle Expense (Not linked to a trip)",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Select trip link")
                    }
                }
                DropdownMenu(expanded = tripMenuOpen, onDismissRequest = { tripMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("General Vehicle Expense (Not linked)", fontWeight = FontWeight.SemiBold) },
                        onClick = {
                            linkedTripId = null
                            tripMenuOpen = false
                        }
                    )
                    tripsForVehicle.forEach { trip ->
                        DropdownMenuItem(
                            text = {
                                Text("${trip.fromLocation} → ${trip.toLocation} (${DateAndFormatUtils.formatShortDate(trip.tripDateMillis)} • ${DateAndFormatUtils.formatInr(trip.totalIncome)})")
                            },
                            onClick = {
                                linkedTripId = trip.id
                                tripMenuOpen = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it; validationError = null },
                label = { Text("Description *") },
                placeholder = {
                    Text(
                        when (selectedGroup) {
                            ExpenseGroup.FUEL -> "e.g. Full tank $subCategory"
                            ExpenseGroup.TOLL -> "e.g. Expressway toll"
                            ExpenseGroup.DRIVER -> "e.g. Driver daily bhatta / salary"
                            ExpenseGroup.MAINTENANCE -> "e.g. Regular 10,000km service"
                            ExpenseGroup.OTHER -> "e.g. Airport parking fee"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_description_input")
            )

            Column {
                Text("Payment Mode", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMode.labels.forEach { mode ->
                        FilterChip(
                            selected = paymentMode == mode,
                            onClick = { paymentMode = mode },
                            label = { Text(mode) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (Optional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            validationError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodyMedium,
                    color = semantic.expense,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    val qty = if (fuelQuantityText.isBlank()) null else fuelQuantityText.toDoubleOrNull()
                    val ppu = if (pricePerUnitText.isBlank()) null else pricePerUnitText.toDoubleOrNull()
                    val odo = if (odometerKmText.isBlank()) null else odometerKmText.toDoubleOrNull()

                    validationError = when {
                        selectedVehicleId <= 0L -> "Please select a vehicle."
                        amt == null || amt <= 0.0 -> "Enter a valid amount greater than ₹0."
                        selectedGroup == ExpenseGroup.FUEL && qty != null && qty < 0.0 -> "Fuel quantity cannot be negative."
                        selectedGroup == ExpenseGroup.FUEL && odo != null && odo < 0.0 -> "Odometer KM cannot be negative."
                        else -> null
                    }

                    if (validationError == null) {
                        val finalDesc = description.trim().ifBlank {
                            when (selectedGroup) {
                                ExpenseGroup.TOLL -> tollPlazaName.trim().ifBlank { subCategory }
                                ExpenseGroup.FUEL -> fuelStationName.trim().ifBlank { "$subCategory Refuel" }
                                else -> subCategory
                            }
                        }
                        val matchedCategoryId = categoriesForGroup.firstOrNull { it.name == subCategory }?.id ?: 0L

                        onSaveExpense(
                            ExpenseEntity(
                                id = existing?.id ?: 0L,
                                vehicleId = selectedVehicleId,
                                tripId = linkedTripId,
                                categoryId = matchedCategoryId,
                                categoryGroup = selectedGroup.code,
                                subCategory = subCategory,
                                expenseDateMillis = expenseDateMillis,
                                amount = amt!!,
                                paymentMode = paymentMode,
                                description = finalDesc,
                                notes = notes.trim(),
                                fuelType = if (selectedGroup == ExpenseGroup.FUEL) subCategory else null,
                                fuelQuantity = if (selectedGroup == ExpenseGroup.FUEL) qty else null,
                                pricePerUnit = if (selectedGroup == ExpenseGroup.FUEL) ppu else null,
                                odometerKm = if (selectedGroup == ExpenseGroup.FUEL) odo else null,
                                fuelStationName = if (selectedGroup == ExpenseGroup.FUEL) fuelStationName.trim().ifBlank { null } else null,
                                tollPlazaName = if (selectedGroup == ExpenseGroup.TOLL) tollPlazaName.trim().ifBlank { null } else null,
                                routeLocation = if (selectedGroup == ExpenseGroup.TOLL) routeLocation.trim().ifBlank { null } else null,
                                createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = semantic.expense,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_expense_button")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (existing == null) "Save Expense" else "Update Expense",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private fun formatExpenseNum(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}
