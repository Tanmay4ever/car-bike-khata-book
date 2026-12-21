package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.DateRangePreset
import com.example.domain.model.ExpenseGroup
import com.example.domain.model.PaymentMode
import com.example.domain.model.TransactionTypeFilter
import com.example.domain.model.UnifiedTransaction
import com.example.domain.util.DateAndFormatUtils
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ScrollToBottomOrTopButton
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.LocalCabSemanticColors
import com.example.ui.viewmodel.CabLedgerUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionHistoryScreen(
    state: CabLedgerUiState,
    onNavigateBack: () -> Unit,
    onTransactionClick: (UnifiedTransaction) -> Unit
) {
    val semantic = LocalCabSemanticColors.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedDatePreset by remember { mutableStateOf(DateRangePreset.ALL_TIME) }
    var customRangeStart by remember { mutableStateOf<Long?>(null) }
    var customRangeEnd by remember { mutableStateOf<Long?>(null) }
    var showDateRangeDialog by remember { mutableStateOf(false) }

    var filterVehicleId by remember { mutableStateOf(state.selectedVehicleId) }
    var typeFilter by remember { mutableStateOf(TransactionTypeFilter.ALL) }
    var categoryGroupFilter by remember { mutableStateOf<ExpenseGroup?>(null) }
    var paymentModeFilter by remember { mutableStateOf<String?>(null) }

    val now = remember { System.currentTimeMillis() }
    val dateRange: Pair<Long, Long>? = remember(selectedDatePreset, customRangeStart, customRangeEnd, now) {
        when (selectedDatePreset) {
            DateRangePreset.TODAY -> DateAndFormatUtils.todayRange(now)
            DateRangePreset.YESTERDAY -> DateAndFormatUtils.yesterdayRange(now)
            DateRangePreset.LAST_7_DAYS -> DateAndFormatUtils.last7DaysRange(now)
            DateRangePreset.THIS_MONTH -> DateAndFormatUtils.thisMonthRange(now)
            DateRangePreset.PREVIOUS_MONTH -> DateAndFormatUtils.previousMonthRange(now)
            DateRangePreset.CUSTOM -> {
                val s = customRangeStart
                val e = customRangeEnd
                if (s != null && e != null) {
                    DateAndFormatUtils.startOfDay(s) to DateAndFormatUtils.endOfDay(e)
                } else null
            }
            DateRangePreset.ALL_TIME -> null
        }
    }

    val filteredTransactions = remember(
        state.allTransactions,
        searchQuery,
        dateRange,
        filterVehicleId,
        typeFilter,
        categoryGroupFilter,
        paymentModeFilter
    ) {
        val q = searchQuery.trim().lowercase()
        state.allTransactions.filter { tx ->
            val matchesVehicle = filterVehicleId == null || tx.vehicleId == filterVehicleId
            val matchesDate = dateRange == null || tx.dateMillis in dateRange.first..dateRange.second
            val matchesType = when (typeFilter) {
                TransactionTypeFilter.ALL -> true
                TransactionTypeFilter.INCOME -> tx.isIncome
                TransactionTypeFilter.EXPENSE -> !tx.isIncome
            }
            val matchesCategory = categoryGroupFilter == null || (!tx.isIncome && tx.categoryGroup == categoryGroupFilter!!.code)
            val matchesPayment = paymentModeFilter == null || tx.paymentMode.equals(paymentModeFilter, ignoreCase = true)
            val matchesQuery = q.isBlank() ||
                tx.title.lowercase().contains(q) ||
                tx.subtitle.lowercase().contains(q) ||
                tx.notes.lowercase().contains(q) ||
                tx.paymentMode.lowercase().contains(q)

            matchesVehicle && matchesDate && matchesType && matchesCategory && matchesPayment && matchesQuery
        }
    }

    val totalIncome = remember(filteredTransactions) { filteredTransactions.filter { it.isIncome }.sumOf { it.amount } }
    val totalExpense = remember(filteredTransactions) { filteredTransactions.filter { !it.isIncome }.sumOf { it.amount } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transaction History") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search route, fuel, toll, notes...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )

                // Date Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        DateRangePreset.ALL_TIME,
                        DateRangePreset.TODAY,
                        DateRangePreset.YESTERDAY,
                        DateRangePreset.LAST_7_DAYS,
                        DateRangePreset.THIS_MONTH,
                        DateRangePreset.PREVIOUS_MONTH,
                        DateRangePreset.CUSTOM
                    ).forEach { preset ->
                        val label = if (preset == DateRangePreset.CUSTOM && customRangeStart != null && customRangeEnd != null) {
                            "${DateAndFormatUtils.formatShortDate(customRangeStart!!)} - ${DateAndFormatUtils.formatShortDate(customRangeEnd!!)}"
                        } else {
                            preset.label
                        }
                        FilterChip(
                            selected = selectedDatePreset == preset,
                            onClick = {
                                if (preset == DateRangePreset.CUSTOM) {
                                    showDateRangeDialog = true
                                } else {
                                    selectedDatePreset = preset
                                }
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                // Type + Vehicle + Payment + Category filter row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Vehicle dropdown chip
                    var vOpen by remember { mutableStateOf(false) }
                    val vLabel = state.vehicles.firstOrNull { it.id == filterVehicleId }?.name ?: "All Vehicles"
                    Box {
                        FilterChip(
                            selected = filterVehicleId != null,
                            onClick = { vOpen = true },
                            label = { Text(vLabel) },
                            trailingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                        DropdownMenu(expanded = vOpen, onDismissRequest = { vOpen = false }) {
                            DropdownMenuItem(text = { Text("All Vehicles") }, onClick = { filterVehicleId = null; vOpen = false })
                            state.vehicles.forEach { v ->
                                DropdownMenuItem(text = { Text(v.name) }, onClick = { filterVehicleId = v.id; vOpen = false })
                            }
                        }
                    }

                    // Income / Expense / All
                    TransactionTypeFilter.entries.forEach { tf ->
                        FilterChip(
                            selected = typeFilter == tf,
                            onClick = {
                                typeFilter = tf
                                if (tf == TransactionTypeFilter.INCOME) categoryGroupFilter = null
                            },
                            label = { Text(tf.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = when (tf) {
                                    TransactionTypeFilter.INCOME -> semantic.income
                                    TransactionTypeFilter.EXPENSE -> semantic.expense
                                    TransactionTypeFilter.ALL -> MaterialTheme.colorScheme.primary
                                },
                                selectedLabelColor = androidx.compose.ui.graphics.Color.White
                            )
                        )
                    }

                    // Category dropdown
                    if (typeFilter != TransactionTypeFilter.INCOME) {
                        var cOpen by remember { mutableStateOf(false) }
                        Box {
                            FilterChip(
                                selected = categoryGroupFilter != null,
                                onClick = { cOpen = true },
                                label = { Text(categoryGroupFilter?.label ?: "Category") },
                                trailingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            DropdownMenu(expanded = cOpen, onDismissRequest = { cOpen = false }) {
                                DropdownMenuItem(text = { Text("All Categories") }, onClick = { categoryGroupFilter = null; cOpen = false })
                                ExpenseGroup.entries.forEach { g ->
                                    DropdownMenuItem(text = { Text(g.label) }, onClick = { categoryGroupFilter = g; cOpen = false })
                                }
                            }
                        }
                    }

                    // Payment Mode dropdown
                    var pOpen by remember { mutableStateOf(false) }
                    Box {
                        FilterChip(
                            selected = paymentModeFilter != null,
                            onClick = { pOpen = true },
                            label = { Text(paymentModeFilter ?: "Payment") },
                            trailingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                        DropdownMenu(expanded = pOpen, onDismissRequest = { pOpen = false }) {
                            DropdownMenuItem(text = { Text("All Payments") }, onClick = { paymentModeFilter = null; pOpen = false })
                            PaymentMode.labels.forEach { m ->
                                DropdownMenuItem(text = { Text(m) }, onClick = { paymentModeFilter = m; pOpen = false })
                            }
                        }
                    }
                }

                // Summary Strip
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${filteredTransactions.size} entries",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "+${DateAndFormatUtils.formatInr(totalIncome)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = semantic.income,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "-${DateAndFormatUtils.formatInr(totalExpense)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = semantic.expense,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            val listState = rememberLazyListState()
            val coroutineScope = rememberCoroutineScope()

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 76.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filteredTransactions.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                title = "No Matching Transactions",
                                subtitle = "Try adjusting your date range, category, or search filters."
                            )
                        }
                    } else {
                        items(filteredTransactions, key = { it.uniqueKey }) { tx ->
                            TransactionRowCard(
                                item = tx,
                                onClick = { onTransactionClick(tx) }
                            )
                        }
                    }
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
        }
    }

    if (showDateRangeDialog) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customRangeStart,
            initialSelectedEndDateMillis = customRangeEnd
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangeDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = rangeState.selectedStartDateMillis
                        val e = rangeState.selectedEndDateMillis ?: s
                        if (s != null && e != null) {
                            customRangeStart = s
                            customRangeEnd = e
                            selectedDatePreset = DateRangePreset.CUSTOM
                        }
                        showDateRangeDialog = false
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangeDialog = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DateRangePicker(state = rangeState, modifier = Modifier.height(440.dp))
        }
    }
}
