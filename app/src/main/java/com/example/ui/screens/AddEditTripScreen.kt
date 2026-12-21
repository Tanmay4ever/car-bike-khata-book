package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CabLedgerDatabase
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.TripEntity
import com.example.domain.model.ExpenseGroup
import com.example.domain.model.PaymentMode
import com.example.domain.model.RidePlatform
import com.example.domain.util.DateAndFormatUtils
import com.example.ui.components.DatePickerField
import com.example.ui.components.expenseGroupColor
import com.example.ui.components.expenseGroupIcon
import com.example.ui.theme.LocalCabSemanticColors
import com.example.ui.viewmodel.CabLedgerUiState

private enum class RideExpensePreset(
    val label: String,
    val group: ExpenseGroup,
    val defaultSubCategory: String,
    val icon: ImageVector
) {
    FUEL("Fuel", ExpenseGroup.FUEL, "Petrol", Icons.Filled.LocalGasStation),
    TOLL("Toll", ExpenseGroup.TOLL, "Toll Plaza", Icons.Filled.Toll),
    FOOD("Food", ExpenseGroup.DRIVER, "Driver Food Expenses", Icons.Filled.Restaurant),
    DRIVER("Driver", ExpenseGroup.DRIVER, "Driver Allowance", Icons.Filled.Person),
    OTHER("Other", ExpenseGroup.OTHER, "Parking", Icons.AutoMirrored.Filled.ReceiptLong)
}

private data class DraftRideExpense(
    val localId: Long,
    val existingExpenseId: Long?,
    val categoryGroup: String,
    val subCategory: String,
    val amount: Double,
    val paymentMode: String,
    val description: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTripScreen(
    state: CabLedgerUiState,
    editingTripId: Long?,
    getSuggestedStartKm: suspend (Long) -> Double,
    onSaveTripWithExpenses: (TripEntity, List<ExpenseEntity>, List<Long>) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToVehicles: () -> Unit
) {
    val semantic = LocalCabSemanticColors.current
    val existingTrip = remember(editingTripId, state.allTrips) {
        editingTripId?.let { id -> state.allTrips.firstOrNull { it.id == id } }
    }

    var selectedVehicleId by remember(existingTrip, state.selectedVehicleId, state.vehicles) {
        mutableLongStateOf(
            existingTrip?.vehicleId
                ?: state.selectedVehicleId
                ?: state.vehicles.firstOrNull()?.id
                ?: 0L
        )
    }
    var tripDateMillis by remember(existingTrip) {
        mutableLongStateOf(existingTrip?.tripDateMillis ?: System.currentTimeMillis())
    }
    var fromLocation by remember(existingTrip) { mutableStateOf(existingTrip?.fromLocation ?: "") }
    var toLocation by remember(existingTrip) { mutableStateOf(existingTrip?.toLocation ?: "") }
    var startingKmText by remember(existingTrip) {
        mutableStateOf(existingTrip?.startingKm?.let { formatInputNumber(it) } ?: "")
    }
    var endingKmText by remember(existingTrip) {
        mutableStateOf(existingTrip?.endingKm?.let { formatInputNumber(it) } ?: "")
    }
    var fareText by remember(existingTrip) {
        mutableStateOf(existingTrip?.fareAmount?.let { formatInputNumber(it) } ?: "")
    }
    var extraChargesText by remember(existingTrip) {
        mutableStateOf(
            if (existingTrip != null && existingTrip.extraCharges > 0.0) {
                formatInputNumber(existingTrip.extraCharges)
            } else {
                ""
            }
        )
    }
    var paymentMode by remember(existingTrip, state.settings.defaultPaymentMode) {
        mutableStateOf(existingTrip?.paymentMode ?: state.settings.defaultPaymentMode)
    }
    var platform by remember(existingTrip, selectedVehicleId, state.vehicles) {
        mutableStateOf(
            existingTrip?.platform
                ?: state.vehicles.firstOrNull { it.id == selectedVehicleId }?.defaultPlatform
                ?: "Direct"
        )
    }
    var notes by remember(existingTrip) { mutableStateOf(existingTrip?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Inline Ride Expenses state
    val draftExpenses = remember(existingTrip) {
        mutableStateListOf<DraftRideExpense>().apply {
            if (existingTrip != null) {
                state.allExpenses
                    .filter { it.tripId == existingTrip.id }
                    .forEach { exp ->
                        add(
                            DraftRideExpense(
                                localId = exp.id,
                                existingExpenseId = exp.id,
                                categoryGroup = exp.categoryGroup,
                                subCategory = exp.subCategory,
                                amount = exp.amount,
                                paymentMode = exp.paymentMode,
                                description = exp.description
                            )
                        )
                    }
            }
        }
    }
    val removedExpenseIds = remember(existingTrip) { mutableStateListOf<Long>() }
    var nextTempLocalId by remember { mutableLongStateOf(-1L) }

    var activePresetForDialog by remember { mutableStateOf<RideExpensePreset?>(null) }
    var editingDraftExpense by remember { mutableStateOf<DraftRideExpense?>(null) }

    LaunchedEffect(selectedVehicleId, existingTrip) {
        if (existingTrip == null && selectedVehicleId > 0L && startingKmText.isBlank()) {
            val suggested = getSuggestedStartKm(selectedVehicleId)
            if (suggested > 0.0) {
                startingKmText = formatInputNumber(suggested)
            }
        }
    }

    val startKm = startingKmText.toDoubleOrNull()
    val endKm = endingKmText.toDoubleOrNull()
    val computedKm = if (startKm != null && endKm != null && endKm >= startKm) endKm - startKm else 0.0

    val fare = fareText.toDoubleOrNull() ?: 0.0
    val extra = extraChargesText.toDoubleOrNull() ?: 0.0
    val computedTotalIncome = (fare + extra).coerceAtLeast(0.0)
    val totalRideExpenses = draftExpenses.sumOf { it.amount }
    val estimatedNetProfit = computedTotalIncome - totalRideExpenses

    val currentVehicle = state.vehicles.firstOrNull { it.id == selectedVehicleId } ?: state.vehicles.firstOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existingTrip == null) "Add Ride Income" else "Edit Ride") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.vehicles.isEmpty() || currentVehicle == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Please add a vehicle first before recording rides.",
                    style = MaterialTheme.typography.titleMedium
                )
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
            // Vehicle Dropdown
            var vehicleMenuOpen by remember { mutableStateOf(false) }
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
                                if (existingTrip == null) {
                                    platform = v.defaultPlatform
                                }
                                vehicleMenuOpen = false
                            }
                        )
                    }
                }
            }

            DatePickerField(
                label = "Trip Date",
                selectedMillis = tripDateMillis,
                onDateSelected = { tripDateMillis = it }
            )

            OutlinedTextField(
                value = fromLocation,
                onValueChange = { fromLocation = it; validationError = null },
                label = { Text("Starting Location (From) *") },
                placeholder = { Text("e.g. Mumbai Airport") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_from_input")
            )

            OutlinedTextField(
                value = toLocation,
                onValueChange = { toLocation = it; validationError = null },
                label = { Text("Destination Location (To) *") },
                placeholder = { Text("e.g. Pune") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_to_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = startingKmText,
                    onValueChange = { startingKmText = it; validationError = null },
                    label = { Text("Starting KM *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trip_start_km_input")
                )
                OutlinedTextField(
                    value = endingKmText,
                    onValueChange = { endingKmText = it; validationError = null },
                    label = { Text("Ending KM *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trip_end_km_input")
                )
            }

            // Auto-calculated Distance, Income & Live Net Profit Summary Strip
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = semantic.incomeContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, semantic.income.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total KM (Auto)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = DateAndFormatUtils.formatKm(computedKm),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Total Ride Income (Auto)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = DateAndFormatUtils.formatInr(computedTotalIncome),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = semantic.income
                            )
                        }
                    }
                    if (totalRideExpenses > 0.0) {
                        HorizontalDivider(color = semantic.income.copy(alpha = 0.2f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Ride Expenses", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "-${DateAndFormatUtils.formatInr(totalRideExpenses)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.expense
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Net Trip Profit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = DateAndFormatUtils.formatInr(estimatedNetProfit),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (estimatedNetProfit >= 0) semantic.income else semantic.expense
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = fareText,
                    onValueChange = { fareText = it; validationError = null },
                    label = { Text("Fare Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trip_fare_input")
                )
                OutlinedTextField(
                    value = extraChargesText,
                    onValueChange = { extraChargesText = it; validationError = null },
                    label = { Text("Extra Charges (₹)") },
                    placeholder = { Text("0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trip_extra_input")
                )
            }

            // Expenses in This Ride (Food, Fuel, Toll, Driver, Other)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Expenses in This Ride (Optional)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap to add Fuel, Toll, Food, Driver, or Other trip costs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RideExpensePreset.entries.forEach { preset ->
                            OutlinedButton(
                                onClick = {
                                    editingDraftExpense = null
                                    activePresetForDialog = preset
                                },
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, expenseGroupColor(preset.group.code).copy(alpha = 0.6f)),
                                modifier = Modifier.testTag("ride_expense_quick_${preset.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = expenseGroupColor(preset.group.code),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = preset.icon,
                                    contentDescription = null,
                                    tint = expenseGroupColor(preset.group.code),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(preset.label)
                            }
                        }
                    }

                    if (draftExpenses.isNotEmpty()) {
                        HorizontalDivider()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            draftExpenses.forEach { item ->
                                val accent = expenseGroupColor(item.categoryGroup)
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable {
                                            editingDraftExpense = item
                                            activePresetForDialog = when {
                                                item.subCategory.contains("Food", ignoreCase = true) -> RideExpensePreset.FOOD
                                                item.categoryGroup == ExpenseGroup.FUEL.code -> RideExpensePreset.FUEL
                                                item.categoryGroup == ExpenseGroup.TOLL.code -> RideExpensePreset.TOLL
                                                item.categoryGroup == ExpenseGroup.DRIVER.code -> RideExpensePreset.DRIVER
                                                else -> RideExpensePreset.OTHER
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = expenseGroupIcon(item.categoryGroup),
                                                contentDescription = item.subCategory,
                                                tint = accent,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.subCategory,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${item.description.ifBlank { item.subCategory }} • ${item.paymentMode}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "-${DateAndFormatUtils.formatInr(item.amount)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = semantic.expense
                                        )
                                        IconButton(
                                            onClick = {
                                                if (item.existingExpenseId != null) {
                                                    removedExpenseIds.add(item.existingExpenseId)
                                                }
                                                draftExpenses.remove(item)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Remove ride expense",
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

            Column {
                Text(
                    text = "Ride Platform (Rapido, Uber, Ola, Direct)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RidePlatform.labels.forEach { plat ->
                        FilterChip(
                            selected = platform == plat,
                            onClick = { platform = plat },
                            label = { Text(plat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            Column {
                Text(
                    text = "Payment Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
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
                placeholder = { Text("Customer name, airport pickup, etc.") },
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
                    val sKm = startingKmText.toDoubleOrNull()
                    val eKm = endingKmText.toDoubleOrNull()
                    val fAmt = fareText.toDoubleOrNull()
                    val exAmt = if (extraChargesText.isBlank()) 0.0 else extraChargesText.toDoubleOrNull()

                    validationError = when {
                        selectedVehicleId <= 0L -> "Please select a vehicle."
                        fromLocation.isBlank() -> "Please enter the starting location."
                        toLocation.isBlank() -> "Please enter the destination location."
                        sKm == null || sKm < 0.0 -> "Enter a valid non-negative Starting KM."
                        eKm == null || eKm < 0.0 -> "Enter a valid non-negative Ending KM."
                        eKm < sKm -> "Ending KM cannot be less than Starting KM."
                        fAmt == null || fAmt <= 0.0 -> "Enter a valid Fare Amount greater than ₹0."
                        exAmt == null || exAmt < 0.0 -> "Extra charges cannot be negative."
                        else -> null
                    }

                    if (validationError == null) {
                        val tripEntity = TripEntity(
                            id = existingTrip?.id ?: 0L,
                            vehicleId = selectedVehicleId,
                            tripDateMillis = tripDateMillis,
                            fromLocation = fromLocation.trim(),
                            toLocation = toLocation.trim(),
                            startingKm = sKm!!,
                            endingKm = eKm!!,
                            totalKm = eKm - sKm,
                            fareAmount = fAmt!!,
                            extraCharges = exAmt ?: 0.0,
                            totalIncome = fAmt + (exAmt ?: 0.0),
                            paymentMode = paymentMode,
                            notes = notes.trim(),
                            createdAtMillis = existingTrip?.createdAtMillis ?: System.currentTimeMillis(),
                            platform = platform
                        )

                        val categoriesByPair = state.categories.associateBy { it.groupType to it.name }
                        val expenseEntities = draftExpenses.map { draft ->
                            val existingOriginal = draft.existingExpenseId?.let { id ->
                                state.allExpenses.firstOrNull { it.id == id }
                            }
                            val catId = categoriesByPair[draft.categoryGroup to draft.subCategory]?.id ?: 0L
                            ExpenseEntity(
                                id = draft.existingExpenseId ?: 0L,
                                vehicleId = selectedVehicleId,
                                tripId = existingTrip?.id,
                                categoryId = catId,
                                categoryGroup = draft.categoryGroup,
                                subCategory = draft.subCategory,
                                expenseDateMillis = tripDateMillis,
                                amount = draft.amount,
                                paymentMode = draft.paymentMode,
                                description = draft.description.ifBlank { draft.subCategory },
                                notes = existingOriginal?.notes ?: "",
                                fuelType = if (draft.categoryGroup == ExpenseGroup.FUEL.code) draft.subCategory else existingOriginal?.fuelType,
                                fuelQuantity = existingOriginal?.fuelQuantity,
                                pricePerUnit = existingOriginal?.pricePerUnit,
                                odometerKm = existingOriginal?.odometerKm,
                                fuelStationName = existingOriginal?.fuelStationName,
                                tollPlazaName = existingOriginal?.tollPlazaName,
                                routeLocation = existingOriginal?.routeLocation,
                                createdAtMillis = existingOriginal?.createdAtMillis ?: System.currentTimeMillis()
                            )
                        }

                        onSaveTripWithExpenses(tripEntity, expenseEntities, removedExpenseIds.toList())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = semantic.income,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_trip_button")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (existingTrip == null) "Save Ride Income" else "Update Ride",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    activePresetForDialog?.let { preset ->
        val editing = editingDraftExpense
        val defaultFuelSub = currentVehicle?.fuelType?.let { vf ->
            when (vf) {
                "EV" -> "EV Charging"
                "Petrol", "Diesel", "CNG" -> vf
                else -> "Petrol"
            }
        } ?: "Petrol"

        val defaultSubCat = when {
            editing != null -> editing.subCategory
            preset == RideExpensePreset.FUEL -> defaultFuelSub
            else -> preset.defaultSubCategory
        }

        val subCatOptions = remember(preset, state.categories) {
            val fromDb = state.categories
                .filter { it.groupType == preset.group.code }
                .distinctBy { it.name }
                .map { it.name }
            val fallback = CabLedgerDatabase.DEFAULT_EXPENSE_CATEGORIES
                .filter { it.groupType == preset.group.code }
                .map { it.name }
            val base = if (fromDb.isNotEmpty()) fromDb else fallback
            if (preset == RideExpensePreset.OTHER) {
                (base + listOf("Repairs", "Vehicle Washing")).distinct()
            } else {
                base
            }
        }

        RideExpenseQuickDialog(
            title = if (editing == null) "Add ${preset.label} Expense to Ride" else "Edit Ride Expense",
            initialGroup = editing?.let { ExpenseGroup.fromCode(it.categoryGroup) } ?: preset.group,
            subCategoryOptions = subCatOptions,
            initialSubCategory = defaultSubCat,
            initialAmount = editing?.amount?.let { formatInputNumber(it) } ?: "",
            initialDescription = editing?.description ?: "",
            initialPaymentMode = editing?.paymentMode ?: paymentMode,
            onConfirm = { group, subCat, amt, desc, pMode ->
                if (editing != null) {
                    val idx = draftExpenses.indexOfFirst { it.localId == editing.localId }
                    if (idx >= 0) {
                        draftExpenses[idx] = editing.copy(
                            categoryGroup = group.code,
                            subCategory = subCat,
                            amount = amt,
                            paymentMode = pMode,
                            description = desc
                        )
                    }
                } else {
                    draftExpenses.add(
                        DraftRideExpense(
                            localId = nextTempLocalId--,
                            existingExpenseId = null,
                            categoryGroup = group.code,
                            subCategory = subCat,
                            amount = amt,
                            paymentMode = pMode,
                            description = desc
                        )
                    )
                }
                activePresetForDialog = null
                editingDraftExpense = null
            },
            onDismiss = {
                activePresetForDialog = null
                editingDraftExpense = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RideExpenseQuickDialog(
    title: String,
    initialGroup: ExpenseGroup,
    subCategoryOptions: List<String>,
    initialSubCategory: String,
    initialAmount: String,
    initialDescription: String,
    initialPaymentMode: String,
    onConfirm: (ExpenseGroup, String, Double, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = LocalCabSemanticColors.current
    var subCategory by remember { mutableStateOf(initialSubCategory) }
    var amountText by remember { mutableStateOf(initialAmount) }
    var description by remember { mutableStateOf(initialDescription) }
    var payMode by remember { mutableStateOf(initialPaymentMode) }
    var errMsg by remember { mutableStateOf<String?>(null) }

    val resolvedGroup = remember(subCategory, initialGroup) {
        when (subCategory) {
            "Repairs", "Vehicle Washing" -> ExpenseGroup.MAINTENANCE
            else -> initialGroup
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (subCategoryOptions.size > 1) {
                    Text("Type", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        subCategoryOptions.forEach { option ->
                            FilterChip(
                                selected = subCategory == option,
                                onClick = { subCategory = option },
                                label = { Text(option) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errMsg = null },
                    label = { Text("Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ride_expense_amount_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    placeholder = { Text("e.g. Tea/snacks, Toll plaza, Petrol") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Payment Mode", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMode.labels.forEach { mode ->
                        FilterChip(
                            selected = payMode == mode,
                            onClick = { payMode = mode },
                            label = { Text(mode) }
                        )
                    }
                }

                errMsg?.let { err ->
                    Text(err, color = semantic.expense, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        errMsg = "Enter a valid amount greater than ₹0."
                    } else {
                        onConfirm(
                            resolvedGroup,
                            subCategory,
                            amt,
                            description.trim().ifBlank { subCategory },
                            payMode
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = semantic.expense),
                modifier = Modifier.testTag("confirm_ride_expense_button")
            ) {
                Text("Add", color = Color.White)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatInputNumber(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}
