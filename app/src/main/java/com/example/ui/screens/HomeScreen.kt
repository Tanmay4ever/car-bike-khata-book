package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ChartFilter
import com.example.domain.model.UnifiedTransaction
import com.example.domain.util.DateAndFormatUtils
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IncomeVsExpenseChartCard
import com.example.ui.components.ScrollToBottomOrTopButton
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.VehicleSelectorChip
import com.example.ui.theme.LocalCabSemanticColors
import com.example.ui.viewmodel.CabLedgerUiState
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    state: CabLedgerUiState,
    onSelectVehicle: (Long?) -> Unit,
    onChartFilterSelected: (ChartFilter) -> Unit,
    onAddRide: () -> Unit,
    onAddExpense: () -> Unit,
    onManageVehicles: () -> Unit,
    onOpenTransactionHistory: () -> Unit,
    onTransactionClick: (UnifiedTransaction) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalCabSemanticColors.current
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 76.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // Header Row with Brand & Vehicle Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Car / Bike Khata",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Expense Tracker • ${DateAndFormatUtils.formatDate(System.currentTimeMillis())}",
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

        // First-time Vehicle Onboarding Banner when no vehicles exist
        if (state.vehicles.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = semantic.navyHero,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Image(
                            painter = painterResource(id = R.drawable.img_cab_hero_1796800531819),
                            contentDescription = "Cab fleet illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        )
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Add Your Car or Bike",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Register your car, cab, or bike to track Rapido, Uber, Ola, and direct rides, fuel, tolls, and net profit completely offline.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onManageVehicles,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = semantic.income,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("add_first_vehicle_button")
                            ) {
                                Icon(Icons.Filled.DirectionsCar, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add Vehicle", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Quick One-Handed Primary Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onAddRide,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.income,
                        contentColor = Color.White
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("home_add_ride_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Ride", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onAddExpense,
                    border = BorderStroke(1.5.dp, semantic.expense),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = semantic.expense,
                        containerColor = semantic.expenseContainer.copy(alpha = 0.35f)
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("home_add_expense_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Expense", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Today's 6 Key Financial Summary Cards
        item {
            Text(
                text = "Today's Performance",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))

            val today = state.todaySummary
            val overall = state.allTimeSummary
            val todayProfitPositive = today.netProfit >= 0.0

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardMetricCard(
                        title = "Today's Income",
                        value = DateAndFormatUtils.formatInr(today.totalIncome),
                        subtitle = "${today.totalTrips} rides today",
                        accentColor = semantic.income,
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        title = "Today's Expenses",
                        value = DateAndFormatUtils.formatInr(today.totalExpenses),
                        subtitle = "Fuel, toll, driver & more",
                        accentColor = semantic.expense,
                        icon = Icons.Filled.Wallet,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardMetricCard(
                        title = "Today's Net Profit",
                        value = DateAndFormatUtils.formatInr(today.netProfit),
                        subtitle = if (todayProfitPositive) "Surplus after costs" else "Deficit today",
                        accentColor = if (todayProfitPositive) semantic.income else semantic.expense,
                        icon = Icons.Filled.DirectionsCar,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        title = "Total KM Driven",
                        value = DateAndFormatUtils.formatKm(overall.totalKm),
                        subtitle = "Today: ${DateAndFormatUtils.formatKm(today.totalKm)}",
                        accentColor = MaterialTheme.colorScheme.primary,
                        icon = Icons.Filled.Route,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardMetricCard(
                        title = "Total Trips",
                        value = "${overall.totalTrips}",
                        subtitle = "Today: ${today.totalTrips} trips",
                        accentColor = MaterialTheme.colorScheme.primary,
                        icon = Icons.Filled.DirectionsCar,
                        modifier = Modifier.weight(1f)
                    )
                    val displayIncomePerKm = if (today.totalKm > 0.0) today.incomePerKm else overall.incomePerKm
                    DashboardMetricCard(
                        title = "Avg Income / KM",
                        value = DateAndFormatUtils.formatInrPrecise(displayIncomePerKm),
                        subtitle = if (today.totalKm > 0.0) "Today • All: ${DateAndFormatUtils.formatInrPrecise(overall.incomePerKm)}" else "Overall average",
                        accentColor = semantic.income,
                        icon = Icons.Filled.Speed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Monthly Summary & Category Highlights (Navy Executive Card)
        item {
            val month = state.monthSummary
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(semantic.navyHero, semantic.navyHeroSecondary)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "This Month Overview",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = DateAndFormatUtils.formatKm(month.totalKm),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MonthlyStatColumn(
                                label = "Monthly Income",
                                value = DateAndFormatUtils.formatInr(month.totalIncome),
                                valueColor = Color(0xFF6EE7B7),
                                modifier = Modifier.weight(1f)
                            )
                            MonthlyStatColumn(
                                label = "Monthly Expenses",
                                value = DateAndFormatUtils.formatInr(month.totalExpenses),
                                valueColor = Color(0xFFFCA5A5),
                                modifier = Modifier.weight(1f)
                            )
                            MonthlyStatColumn(
                                label = "Net Profit",
                                value = DateAndFormatUtils.formatInr(month.netProfit),
                                valueColor = if (month.netProfit >= 0) Color(0xFF34D399) else Color(0xFFF87171),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Monthly Expense Breakdown",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CategoryMiniPill(
                                icon = Icons.Filled.LocalGasStation,
                                label = "Fuel",
                                amount = DateAndFormatUtils.formatInr(month.fuelCost),
                                modifier = Modifier.weight(1f)
                            )
                            CategoryMiniPill(
                                icon = Icons.Filled.Toll,
                                label = "Toll",
                                amount = DateAndFormatUtils.formatInr(month.tollCost),
                                modifier = Modifier.weight(1f)
                            )
                            CategoryMiniPill(
                                icon = Icons.Filled.Person,
                                label = "Driver",
                                amount = DateAndFormatUtils.formatInr(month.driverCost),
                                modifier = Modifier.weight(1f)
                            )
                            CategoryMiniPill(
                                icon = Icons.Filled.Build,
                                label = "Maint.",
                                amount = DateAndFormatUtils.formatInr(month.maintenanceCost),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Income vs Expense Chart
        item {
            IncomeVsExpenseChartCard(
                buckets = state.chartBuckets,
                selectedFilter = state.chartFilter,
                onFilterSelected = onChartFilterSelected
            )
        }

        // Recent Transactions Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = onOpenTransactionHistory,
                    modifier = Modifier.testTag("view_all_transactions_button")
                ) {
                    Text("View All")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (state.recentTransactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.DirectionsCar,
                    title = "No Transactions Yet",
                    subtitle = "Tap Add Ride or Add Expense above to record your first cab entry.",
                    actionLabel = if (state.vehicles.isEmpty()) "Add Vehicle First" else "Add First Ride",
                    onAction = if (state.vehicles.isEmpty()) onManageVehicles else onAddRide
                )
            }
        } else {
            items(state.recentTransactions, key = { it.uniqueKey }) { tx ->
                TransactionRowCard(
                    item = tx,
                    onClick = { onTransactionClick(tx) }
                )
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
}

@Composable
private fun DashboardMetricCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MonthlyStatColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CategoryMiniPill(
    icon: ImageVector,
    label: String,
    amount: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White.copy(alpha = 0.88f),
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.75f),
            maxLines = 1
        )
        Text(
            text = amount,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
