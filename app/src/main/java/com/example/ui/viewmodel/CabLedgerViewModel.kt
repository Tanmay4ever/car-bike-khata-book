package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CabLedgerDatabase
import com.example.data.local.entity.AppSettingsEntity
import com.example.data.local.entity.ExpenseCategoryEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.TripEntity
import com.example.data.local.entity.VehicleEntity
import com.example.data.repository.CabLedgerRepository
import com.example.domain.model.ChartBucket
import com.example.domain.model.ChartFilter
import com.example.domain.model.PeriodSummary
import com.example.domain.model.RestoreResult
import com.example.domain.model.TripWithProfit
import com.example.domain.model.UnifiedTransaction
import com.example.domain.util.DateAndFormatUtils
import com.example.domain.util.ExportBackupManager
import com.example.domain.util.FinancialCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CabLedgerUiState(
    val isLoading: Boolean = true,
    val vehicles: List<VehicleEntity> = emptyList(),
    val selectedVehicleId: Long? = null,
    val selectedVehicle: VehicleEntity? = null,
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val categories: List<ExpenseCategoryEntity> = emptyList(),
    val allTrips: List<TripEntity> = emptyList(),
    val allExpenses: List<ExpenseEntity> = emptyList(),
    val filteredTrips: List<TripEntity> = emptyList(),
    val filteredExpenses: List<ExpenseEntity> = emptyList(),
    val tripsWithProfit: List<TripWithProfit> = emptyList(),
    val todaySummary: PeriodSummary = PeriodSummary(),
    val weekSummary: PeriodSummary = PeriodSummary(),
    val monthSummary: PeriodSummary = PeriodSummary(),
    val allTimeSummary: PeriodSummary = PeriodSummary(),
    val chartFilter: ChartFilter = ChartFilter.DAILY,
    val chartBuckets: List<ChartBucket> = emptyList(),
    val recentTransactions: List<UnifiedTransaction> = emptyList(),
    val allTransactions: List<UnifiedTransaction> = emptyList()
)

class CabLedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val database = CabLedgerDatabase.getInstance(application)
    val repository = CabLedgerRepository(database)

    private val _chartFilter = MutableStateFlow(ChartFilter.DAILY)
    private val _statusMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val statusMessages: SharedFlow<String> = _statusMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
        }
    }

    val uiState: StateFlow<CabLedgerUiState> = combine(
        repository.vehicles,
        repository.trips,
        repository.expenses,
        repository.categories,
        repository.settings,
        _chartFilter
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val vehicles = values[0] as List<VehicleEntity>
        @Suppress("UNCHECKED_CAST")
        val trips = values[1] as List<TripEntity>
        @Suppress("UNCHECKED_CAST")
        val expenses = values[2] as List<ExpenseEntity>
        @Suppress("UNCHECKED_CAST")
        val categories = values[3] as List<ExpenseCategoryEntity>
        val settings = values[4] as AppSettingsEntity
        val chartFilter = values[5] as ChartFilter

        val vehiclesById = vehicles.associateBy { it.id }
        val selectedVehicleId = settings.selectedVehicleId?.takeIf { vehiclesById.containsKey(it) }
        val selectedVehicle = selectedVehicleId?.let { vehiclesById[it] }

        val activeTrips = if (selectedVehicleId == null) trips else trips.filter { it.vehicleId == selectedVehicleId }
        val activeExpenses = if (selectedVehicleId == null) expenses else expenses.filter { it.vehicleId == selectedVehicleId }

        val expensesByTripId = activeExpenses.filter { it.tripId != null }.groupBy { it.tripId!! }
        val tripsWithProfit = activeTrips.map { trip ->
            FinancialCalculator.calculateTripWithProfit(
                trip = trip,
                expensesForTrip = expensesByTripId[trip.id].orEmpty(),
                vehicleName = vehiclesById[trip.vehicleId]?.name ?: "Vehicle"
            )
        }

        val now = System.currentTimeMillis()
        val (todayStart, todayEnd) = DateAndFormatUtils.todayRange(now)
        val (weekStart, weekEnd) = DateAndFormatUtils.thisWeekRange(now)
        val (monthStart, monthEnd) = DateAndFormatUtils.thisMonthRange(now)

        val todayTrips = activeTrips.filter { it.tripDateMillis in todayStart..todayEnd }
        val todayExpenses = activeExpenses.filter { it.expenseDateMillis in todayStart..todayEnd }

        val weekTrips = activeTrips.filter { it.tripDateMillis in weekStart..weekEnd }
        val weekExpenses = activeExpenses.filter { it.expenseDateMillis in weekStart..weekEnd }

        val monthTrips = activeTrips.filter { it.tripDateMillis in monthStart..monthEnd }
        val monthExpenses = activeExpenses.filter { it.expenseDateMillis in monthStart..monthEnd }

        val todaySummary = FinancialCalculator.calculatePeriodSummary(todayTrips, todayExpenses)
        val weekSummary = FinancialCalculator.calculatePeriodSummary(weekTrips, weekExpenses)
        val monthSummary = FinancialCalculator.calculatePeriodSummary(monthTrips, monthExpenses)
        val allTimeSummary = FinancialCalculator.calculatePeriodSummary(activeTrips, activeExpenses)

        val chartBuckets = FinancialCalculator.buildChartBuckets(
            trips = activeTrips,
            expenses = activeExpenses,
            filter = chartFilter,
            nowMillis = now
        )

        val unifiedFiltered = FinancialCalculator.buildUnifiedTransactions(
            trips = activeTrips,
            expenses = activeExpenses,
            vehiclesById = vehiclesById
        )
        val unifiedAll = FinancialCalculator.buildUnifiedTransactions(
            trips = trips,
            expenses = expenses,
            vehiclesById = vehiclesById
        )

        CabLedgerUiState(
            isLoading = false,
            vehicles = vehicles,
            selectedVehicleId = selectedVehicleId,
            selectedVehicle = selectedVehicle,
            settings = settings,
            categories = categories,
            allTrips = trips,
            allExpenses = expenses,
            filteredTrips = activeTrips,
            filteredExpenses = activeExpenses,
            tripsWithProfit = tripsWithProfit,
            todaySummary = todaySummary,
            weekSummary = weekSummary,
            monthSummary = monthSummary,
            allTimeSummary = allTimeSummary,
            chartFilter = chartFilter,
            chartBuckets = chartBuckets,
            recentTransactions = unifiedFiltered.take(8),
            allTransactions = unifiedAll
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CabLedgerUiState()
    )

    fun setChartFilter(filter: ChartFilter) {
        _chartFilter.value = filter
    }

    fun selectVehicle(vehicleId: Long?) {
        viewModelScope.launch {
            repository.selectVehicle(vehicleId)
        }
    }

    fun updateDefaultPaymentMode(mode: String) {
        viewModelScope.launch {
            repository.updateDefaultPaymentMode(mode)
            _statusMessages.tryEmit("Default payment mode set to $mode")
        }
    }

    fun saveVehicle(vehicle: VehicleEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveVehicle(vehicle)
            _statusMessages.tryEmit(if (vehicle.id == 0L) "Vehicle added" else "Vehicle updated")
            onSaved()
        }
    }

    fun deleteVehicle(vehicle: VehicleEntity) {
        viewModelScope.launch {
            repository.deleteVehicle(vehicle)
            _statusMessages.tryEmit("Vehicle deleted")
        }
    }

    suspend fun getSuggestedStartingKm(vehicleId: Long): Double {
        return repository.getSuggestedStartingKm(vehicleId)
    }

    fun saveTrip(trip: TripEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveTrip(trip)
            _statusMessages.tryEmit(if (trip.id == 0L) "Ride income saved" else "Ride updated")
            onSaved()
        }
    }

    fun saveTripWithExpenses(
        trip: TripEntity,
        rideExpenses: List<ExpenseEntity>,
        removedExpenseIds: List<Long> = emptyList(),
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveTripWithExpenses(trip, rideExpenses, removedExpenseIds)
            val msg = when {
                trip.id != 0L -> "Ride updated"
                rideExpenses.isNotEmpty() -> "Ride & ${rideExpenses.size} expense(s) saved"
                else -> "Ride income saved"
            }
            _statusMessages.tryEmit(msg)
            onSaved()
        }
    }

    fun deleteTrip(tripId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteTrip(tripId)
            _statusMessages.tryEmit("Ride deleted")
            onDeleted()
        }
    }

    fun saveExpense(expense: ExpenseEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveExpense(expense)
            _statusMessages.tryEmit(if (expense.id == 0L) "Expense saved" else "Expense updated")
            onSaved()
        }
    }

    fun deleteExpense(expenseId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteExpense(expenseId)
            _statusMessages.tryEmit("Expense deleted")
            onDeleted()
        }
    }

    fun exportCsvToUri(
        uri: Uri,
        title: String,
        summary: PeriodSummary,
        trips: List<TripEntity>,
        expenses: List<ExpenseEntity>
    ) {
        viewModelScope.launch {
            val vehiclesMap = uiState.value.vehicles.associateBy { it.id }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val csv = ExportBackupManager.buildCsvReport(title, summary, trips, expenses, vehiclesMap)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot write to selected location")
                }
            }
            _statusMessages.tryEmit(
                if (result.isSuccess) "CSV report exported successfully"
                else "CSV export failed: ${result.exceptionOrNull()?.message}"
            )
        }
    }

    fun exportPdfToUri(
        uri: Uri,
        title: String,
        summary: PeriodSummary,
        trips: List<TripEntity>,
        expenses: List<ExpenseEntity>
    ) {
        viewModelScope.launch {
            val vehiclesMap = uiState.value.vehicles.associateBy { it.id }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = ExportBackupManager.writePdfReportBytes(title, summary, trips, expenses, vehiclesMap)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                    } ?: error("Cannot write to selected location")
                }
            }
            _statusMessages.tryEmit(
                if (result.isSuccess) "PDF report exported successfully"
                else "PDF export failed: ${result.exceptionOrNull()?.message}"
            )
        }
    }

    fun shareReport(
        asPdf: Boolean,
        title: String,
        summary: PeriodSummary,
        trips: List<TripEntity>,
        expenses: List<ExpenseEntity>
    ) {
        viewModelScope.launch {
            val vehiclesMap = uiState.value.vehicles.associateBy { it.id }
            val context = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    if (asPdf) {
                        val bytes = ExportBackupManager.writePdfReportBytes(title, summary, trips, expenses, vehiclesMap)
                        ExportBackupManager.shareFile(context, "CarKhata_Report.pdf", "application/pdf", bytes)
                    } else {
                        val csv = ExportBackupManager.buildCsvReport(title, summary, trips, expenses, vehiclesMap)
                        ExportBackupManager.shareFile(context, "CarKhata_Report.csv", "text/csv", csv.toByteArray(Charsets.UTF_8))
                    }
                }
            }
            if (result.isFailure) {
                _statusMessages.tryEmit("Share failed: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    fun backupJsonToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val snapshot = repository.getSnapshotForBackup()
                    val json = ExportBackupManager.serializeBackupJson(snapshot)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot write backup file")
                    repository.updateLastBackupTimestamp(System.currentTimeMillis())
                }
            }
            _statusMessages.tryEmit(
                if (result.isSuccess) "Backup saved locally"
                else "Backup failed: ${result.exceptionOrNull()?.message}"
            )
        }
    }

    fun shareJsonBackup() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val snapshot = repository.getSnapshotForBackup()
                    val json = ExportBackupManager.serializeBackupJson(snapshot)
                    ExportBackupManager.shareFile(
                        context,
                        "CarKhata_Backup.json",
                        "application/json",
                        json.toByteArray(Charsets.UTF_8)
                    )
                    repository.updateLastBackupTimestamp(System.currentTimeMillis())
                }
            }
            if (result.isFailure) {
                _statusMessages.tryEmit("Backup share failed: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    fun restoreJsonFromUri(uri: Uri, onComplete: (RestoreResult) -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader().readText()
                    } ?: error("Cannot read selected backup file")
                    val snapshot = ExportBackupManager.parseBackupJson(json)
                    val (v, t, e) = repository.restoreFromBackupNonDestructive(snapshot)
                    RestoreResult(v, t, e)
                }
            }
            result.onSuccess { res ->
                _statusMessages.tryEmit(
                    "Restored ${res.vehiclesAdded} vehicles, ${res.tripsAdded} trips, ${res.expensesAdded} expenses"
                )
                onComplete(res)
            }.onFailure { err ->
                _statusMessages.tryEmit("Restore failed: ${err.message}")
            }
        }
    }
}
