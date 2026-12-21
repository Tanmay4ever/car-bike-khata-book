package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.ads.AdBannerBar
import com.example.ads.AdMobManager
import com.example.ads.findActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.AddEditExpenseScreen
import com.example.ui.screens.AddEditTripScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionHistoryScreen
import com.example.ui.screens.TripDetailScreen
import com.example.ui.screens.TripsScreen
import com.example.ui.screens.VehiclesScreen
import com.example.ui.viewmodel.CabLedgerViewModel

object CabRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_TRIPS = "trips"
    const val ROUTE_EXPENSES = "expenses"
    const val ROUTE_REPORTS = "reports"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_VEHICLES = "vehicles"
    const val ROUTE_HISTORY = "transaction_history"
    const val ROUTE_ADD_TRIP = "add_trip?tripId={tripId}"
    const val ROUTE_TRIP_DETAIL = "trip_detail/{tripId}"
    const val ROUTE_ADD_EXPENSE = "add_expense?expenseId={expenseId}&tripId={tripId}&group={group}"

    fun addTrip(tripId: Long? = null): String =
        if (tripId != null) "add_trip?tripId=$tripId" else "add_trip"

    fun tripDetail(tripId: Long): String = "trip_detail/$tripId"

    fun addExpense(
        expenseId: Long? = null,
        tripId: Long? = null,
        groupCode: String? = null
    ): String {
        val params = buildList {
            if (expenseId != null) add("expenseId=$expenseId")
            if (tripId != null) add("tripId=$tripId")
            if (!groupCode.isNullOrBlank()) add("group=$groupCode")
        }
        return if (params.isEmpty()) "add_expense" else "add_expense?${params.joinToString("&")}"
    }
}

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavItem(CabRoutes.ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavItem(CabRoutes.ROUTE_TRIPS, "Trips", Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar),
    BottomNavItem(CabRoutes.ROUTE_EXPENSES, "Expenses", Icons.Filled.Wallet, Icons.Outlined.Wallet),
    BottomNavItem(CabRoutes.ROUTE_REPORTS, "Reports", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    BottomNavItem(CabRoutes.ROUTE_SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun CabLedgerApp(viewModel: CabLedgerViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    LaunchedEffect(Unit) {
        viewModel.statusMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val topLevelRoutes = remember { bottomNavItems.map { it.route }.toSet() }
    val showBottomBar = currentDestination?.route in topLevelRoutes

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AdBannerBar()
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        bottomNavItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("bottom_nav_${item.route}")
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = CabRoutes.ROUTE_HOME
            ) {
                composable(CabRoutes.ROUTE_HOME) {
                    HomeScreen(
                        state = state,
                        onSelectVehicle = viewModel::selectVehicle,
                        onChartFilterSelected = viewModel::setChartFilter,
                        onAddRide = {
                            if (state.vehicles.isEmpty()) {
                                navController.navigate(CabRoutes.ROUTE_VEHICLES)
                            } else {
                                navController.navigate(CabRoutes.addTrip())
                            }
                        },
                        onAddExpense = {
                            if (state.vehicles.isEmpty()) {
                                navController.navigate(CabRoutes.ROUTE_VEHICLES)
                            } else {
                                navController.navigate(CabRoutes.addExpense())
                            }
                        },
                        onManageVehicles = { navController.navigate(CabRoutes.ROUTE_VEHICLES) },
                        onOpenTransactionHistory = { navController.navigate(CabRoutes.ROUTE_HISTORY) },
                        onTransactionClick = { tx ->
                            if (tx.isIncome) {
                                navController.navigate(CabRoutes.tripDetail(tx.id))
                            } else {
                                navController.navigate(CabRoutes.addExpense(expenseId = tx.id))
                            }
                        }
                    )
                }

                composable(CabRoutes.ROUTE_TRIPS) {
                    TripsScreen(
                        state = state,
                        onSelectVehicle = viewModel::selectVehicle,
                        onManageVehicles = { navController.navigate(CabRoutes.ROUTE_VEHICLES) },
                        onAddRide = {
                            if (state.vehicles.isEmpty()) {
                                navController.navigate(CabRoutes.ROUTE_VEHICLES)
                            } else {
                                navController.navigate(CabRoutes.addTrip())
                            }
                        },
                        onTripClick = { tripId ->
                            navController.navigate(CabRoutes.tripDetail(tripId))
                        },
                        onEditTrip = { tripId ->
                            navController.navigate(CabRoutes.addTrip(tripId))
                        },
                        onDeleteTrip = { tripId ->
                            viewModel.deleteTrip(tripId)
                        }
                    )
                }

                composable(CabRoutes.ROUTE_EXPENSES) {
                    ExpensesScreen(
                        state = state,
                        onSelectVehicle = viewModel::selectVehicle,
                        onManageVehicles = { navController.navigate(CabRoutes.ROUTE_VEHICLES) },
                        onAddExpense = { groupCode ->
                            if (state.vehicles.isEmpty()) {
                                navController.navigate(CabRoutes.ROUTE_VEHICLES)
                            } else {
                                navController.navigate(CabRoutes.addExpense(groupCode = groupCode))
                            }
                        },
                        onEditExpense = { expId ->
                            navController.navigate(CabRoutes.addExpense(expenseId = expId))
                        },
                        onDeleteExpense = { expId ->
                            viewModel.deleteExpense(expId)
                        }
                    )
                }

                composable(CabRoutes.ROUTE_REPORTS) {
                    ReportsScreen(
                        state = state,
                        onSelectVehicle = viewModel::selectVehicle,
                        onManageVehicles = { navController.navigate(CabRoutes.ROUTE_VEHICLES) },
                        onOpenTransactionHistory = { navController.navigate(CabRoutes.ROUTE_HISTORY) },
                        onExportCsv = { uri, title, summary, trips, expenses ->
                            viewModel.exportCsvToUri(uri, title, summary, trips, expenses)
                            AdMobManager.onNaturalPauseAction(activity, forceCountAsEligible = true)
                        },
                        onExportPdf = { uri, title, summary, trips, expenses ->
                            viewModel.exportPdfToUri(uri, title, summary, trips, expenses)
                            AdMobManager.onNaturalPauseAction(activity, forceCountAsEligible = true)
                        },
                        onShareReport = viewModel::shareReport
                    )
                }

                composable(CabRoutes.ROUTE_SETTINGS) {
                    SettingsScreen(
                        state = state,
                        onManageVehicles = { navController.navigate(CabRoutes.ROUTE_VEHICLES) },
                        onOpenTransactionHistory = { navController.navigate(CabRoutes.ROUTE_HISTORY) },
                        onUpdateDefaultPaymentMode = viewModel::updateDefaultPaymentMode,
                        onBackupJsonToUri = viewModel::backupJsonToUri,
                        onShareJsonBackup = viewModel::shareJsonBackup,
                        onRestoreJsonFromUri = { uri -> viewModel.restoreJsonFromUri(uri) },
                        onExportCsv = { uri, title, summary, trips, expenses ->
                            viewModel.exportCsvToUri(uri, title, summary, trips, expenses)
                            AdMobManager.onNaturalPauseAction(activity, forceCountAsEligible = true)
                        },
                        onExportPdf = { uri, title, summary, trips, expenses ->
                            viewModel.exportPdfToUri(uri, title, summary, trips, expenses)
                            AdMobManager.onNaturalPauseAction(activity, forceCountAsEligible = true)
                        },
                        onShareReport = viewModel::shareReport
                    )
                }

                composable(CabRoutes.ROUTE_VEHICLES) {
                    VehiclesScreen(
                        state = state,
                        onNavigateBack = { navController.popBackStack() },
                        onSaveVehicle = { vehicle -> viewModel.saveVehicle(vehicle) },
                        onDeleteVehicle = { vehicle -> viewModel.deleteVehicle(vehicle) },
                        onSelectVehicle = { vehicleId -> viewModel.selectVehicle(vehicleId) }
                    )
                }

                composable(CabRoutes.ROUTE_HISTORY) {
                    TransactionHistoryScreen(
                        state = state,
                        onNavigateBack = { navController.popBackStack() },
                        onTransactionClick = { tx ->
                            if (tx.isIncome) {
                                navController.navigate(CabRoutes.tripDetail(tx.id))
                            } else {
                                navController.navigate(CabRoutes.addExpense(expenseId = tx.id))
                            }
                        }
                    )
                }

                composable(
                    route = CabRoutes.ROUTE_ADD_TRIP,
                    arguments = listOf(
                        navArgument("tripId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        }
                    )
                ) { backStackEntry ->
                    val argId = backStackEntry.arguments?.getLong("tripId") ?: -1L
                    AddEditTripScreen(
                        state = state,
                        editingTripId = argId.takeIf { it > 0L },
                        getSuggestedStartKm = viewModel::getSuggestedStartingKm,
                        onSaveTripWithExpenses = { trip, rideExpenses, removedIds ->
                            viewModel.saveTripWithExpenses(trip, rideExpenses, removedIds) {
                                navController.popBackStack()
                                AdMobManager.onNaturalPauseAction(activity)
                            }
                        },
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToVehicles = { navController.navigate(CabRoutes.ROUTE_VEHICLES) }
                    )
                }

                composable(
                    route = CabRoutes.ROUTE_TRIP_DETAIL,
                    arguments = listOf(
                        navArgument("tripId") { type = NavType.LongType }
                    )
                ) { backStackEntry ->
                    val tripId = backStackEntry.arguments?.getLong("tripId") ?: -1L
                    TripDetailScreen(
                        state = state,
                        tripId = tripId,
                        onNavigateBack = { navController.popBackStack() },
                        onEditTrip = { id -> navController.navigate(CabRoutes.addTrip(id)) },
                        onDeleteTrip = { id ->
                            viewModel.deleteTrip(id) {
                                navController.popBackStack()
                            }
                        },
                        onAddExpenseForTrip = { tId, _ ->
                            navController.navigate(CabRoutes.addExpense(tripId = tId))
                        },
                        onEditExpense = { expId ->
                            navController.navigate(CabRoutes.addExpense(expenseId = expId))
                        },
                        onDeleteExpense = { expId ->
                            viewModel.deleteExpense(expId)
                        }
                    )
                }

                composable(
                    route = CabRoutes.ROUTE_ADD_EXPENSE,
                    arguments = listOf(
                        navArgument("expenseId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        },
                        navArgument("tripId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        },
                        navArgument("group") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { backStackEntry ->
                    val expId = backStackEntry.arguments?.getLong("expenseId")?.takeIf { it > 0L }
                    val tripId = backStackEntry.arguments?.getLong("tripId")?.takeIf { it > 0L }
                    val groupCode = backStackEntry.arguments?.getString("group")
                    AddEditExpenseScreen(
                        state = state,
                        editingExpenseId = expId,
                        preselectedTripId = tripId,
                        preselectedGroupCode = groupCode,
                        onSaveExpense = { expense ->
                            viewModel.saveExpense(expense) {
                                navController.popBackStack()
                                AdMobManager.onNaturalPauseAction(activity)
                            }
                        },
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToVehicles = { navController.navigate(CabRoutes.ROUTE_VEHICLES) }
                    )
                }
            }
        }
    }
}
