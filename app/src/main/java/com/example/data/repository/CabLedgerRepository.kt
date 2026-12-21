package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.CabLedgerDatabase
import com.example.data.local.entity.AppSettingsEntity
import com.example.data.local.entity.ExpenseCategoryEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.PaymentRecordEntity
import com.example.data.local.entity.TripEntity
import com.example.data.local.entity.VehicleEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CabLedgerRepository(private val database: CabLedgerDatabase) {

    private val vehicleDao = database.vehicleDao()
    private val tripDao = database.tripDao()
    private val expenseDao = database.expenseDao()
    private val categoryDao = database.expenseCategoryDao()
    private val paymentDao = database.paymentRecordDao()
    private val settingsDao = database.appSettingsDao()

    val vehicles: Flow<List<VehicleEntity>> = vehicleDao.observeAllVehicles()
    val trips: Flow<List<TripEntity>> = tripDao.observeAllTrips()
    val expenses: Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses()
    val categories: Flow<List<ExpenseCategoryEntity>> = categoryDao.observeAllCategories()
    val settings: Flow<AppSettingsEntity> = settingsDao.observeSettings().map { it ?: AppSettingsEntity() }

    suspend fun ensureDefaultsSeeded() {
        CabLedgerDatabase.seedDefaults(database)
    }

    suspend fun saveVehicle(vehicle: VehicleEntity): Long {
        return database.withTransaction {
            val savedId = if (vehicle.id == 0L) {
                vehicleDao.insertVehicle(vehicle)
            } else {
                vehicleDao.updateVehicle(vehicle)
                vehicle.id
            }
            val currentSettings = settingsDao.getSettingsOnce() ?: AppSettingsEntity()
            if (currentSettings.selectedVehicleId == null) {
                settingsDao.upsertSettings(currentSettings.copy(selectedVehicleId = savedId))
            }
            savedId
        }
    }

    suspend fun deleteVehicle(vehicle: VehicleEntity) {
        database.withTransaction {
            vehicleDao.deleteVehicleById(vehicle.id)
            val currentSettings = settingsDao.getSettingsOnce() ?: AppSettingsEntity()
            if (currentSettings.selectedVehicleId == vehicle.id) {
                val remaining = vehicleDao.getAllVehiclesOnce()
                settingsDao.upsertSettings(
                    currentSettings.copy(selectedVehicleId = remaining.firstOrNull()?.id)
                )
            }
        }
    }

    suspend fun selectVehicle(vehicleId: Long?) {
        val currentSettings = settingsDao.getSettingsOnce() ?: AppSettingsEntity()
        settingsDao.upsertSettings(currentSettings.copy(selectedVehicleId = vehicleId))
    }

    suspend fun updateDefaultPaymentMode(paymentMode: String) {
        val currentSettings = settingsDao.getSettingsOnce() ?: AppSettingsEntity()
        settingsDao.upsertSettings(currentSettings.copy(defaultPaymentMode = paymentMode))
    }

    suspend fun updateLastBackupTimestamp(timestampMillis: Long) {
        val currentSettings = settingsDao.getSettingsOnce() ?: AppSettingsEntity()
        settingsDao.upsertSettings(currentSettings.copy(lastBackupMillis = timestampMillis))
    }

    suspend fun getSuggestedStartingKm(vehicleId: Long): Double {
        val latestTripEnd = tripDao.getLatestEndingKmForVehicle(vehicleId)
        if (latestTripEnd != null) return latestTripEnd
        return vehicleDao.getVehicleById(vehicleId)?.startingOdometerKm ?: 0.0
    }

    suspend fun saveTrip(trip: TripEntity): Long {
        val totalKm = (trip.endingKm - trip.startingKm).coerceAtLeast(0.0)
        val totalIncome = (trip.fareAmount + trip.extraCharges).coerceAtLeast(0.0)
        val normalized = trip.copy(totalKm = totalKm, totalIncome = totalIncome)

        return database.withTransaction {
            val savedId = if (normalized.id == 0L) {
                tripDao.insertTrip(normalized)
            } else {
                tripDao.updateTrip(normalized)
                paymentDao.deleteByReference("TRIP_INCOME", normalized.id)
                normalized.id
            }
            paymentDao.insertPaymentRecord(
                PaymentRecordEntity(
                    vehicleId = normalized.vehicleId,
                    referenceType = "TRIP_INCOME",
                    referenceId = savedId,
                    amount = normalized.totalIncome,
                    paymentMode = normalized.paymentMode,
                    recordDateMillis = normalized.tripDateMillis,
                    description = "Trip: ${normalized.fromLocation} → ${normalized.toLocation}"
                )
            )
            savedId
        }
    }

    suspend fun saveTripWithExpenses(
        trip: TripEntity,
        rideExpenses: List<ExpenseEntity>,
        removedExpenseIds: List<Long> = emptyList()
    ): Long {
        val totalKm = (trip.endingKm - trip.startingKm).coerceAtLeast(0.0)
        val totalIncome = (trip.fareAmount + trip.extraCharges).coerceAtLeast(0.0)
        val normalizedTrip = trip.copy(totalKm = totalKm, totalIncome = totalIncome)

        return database.withTransaction {
            CabLedgerDatabase.seedDefaults(database)
            val savedTripId = if (normalizedTrip.id == 0L) {
                tripDao.insertTrip(normalizedTrip)
            } else {
                tripDao.updateTrip(normalizedTrip)
                paymentDao.deleteByReference("TRIP_INCOME", normalizedTrip.id)
                normalizedTrip.id
            }
            paymentDao.insertPaymentRecord(
                PaymentRecordEntity(
                    vehicleId = normalizedTrip.vehicleId,
                    referenceType = "TRIP_INCOME",
                    referenceId = savedTripId,
                    amount = normalizedTrip.totalIncome,
                    paymentMode = normalizedTrip.paymentMode,
                    recordDateMillis = normalizedTrip.tripDateMillis,
                    description = "Trip: ${normalizedTrip.fromLocation} → ${normalizedTrip.toLocation}"
                )
            )

            for (removeId in removedExpenseIds) {
                if (removeId > 0L) {
                    paymentDao.deleteByReference("EXPENSE", removeId)
                    expenseDao.deleteExpenseById(removeId)
                }
            }

            for (rawExpense in rideExpenses) {
                val resolvedCategoryId = if (rawExpense.categoryId > 0L) {
                    rawExpense.categoryId
                } else {
                    val existingCat = categoryDao.findByGroupAndName(rawExpense.categoryGroup, rawExpense.subCategory)
                    existingCat?.id ?: categoryDao.insertCategory(
                        ExpenseCategoryEntity(
                            groupType = rawExpense.categoryGroup,
                            name = rawExpense.subCategory,
                            isDefault = false
                        )
                    )
                }

                val normalizedExp = rawExpense.copy(
                    vehicleId = normalizedTrip.vehicleId,
                    tripId = savedTripId,
                    categoryId = resolvedCategoryId,
                    expenseDateMillis = normalizedTrip.tripDateMillis
                )
                val savedExpId = if (normalizedExp.id == 0L) {
                    expenseDao.insertExpense(normalizedExp)
                } else {
                    expenseDao.updateExpense(normalizedExp)
                    paymentDao.deleteByReference("EXPENSE", normalizedExp.id)
                    normalizedExp.id
                }
                paymentDao.insertPaymentRecord(
                    PaymentRecordEntity(
                        vehicleId = normalizedExp.vehicleId,
                        referenceType = "EXPENSE",
                        referenceId = savedExpId,
                        amount = normalizedExp.amount,
                        paymentMode = normalizedExp.paymentMode,
                        recordDateMillis = normalizedExp.expenseDateMillis,
                        description = normalizedExp.description.ifBlank { normalizedExp.subCategory }
                    )
                )
            }

            savedTripId
        }
    }

    suspend fun deleteTrip(tripId: Long) {
        database.withTransaction {
            paymentDao.deleteByReference("TRIP_INCOME", tripId)
            tripDao.deleteTripById(tripId)
        }
    }

    suspend fun saveExpense(expense: ExpenseEntity): Long {
        return database.withTransaction {
            CabLedgerDatabase.seedDefaults(database)
            val resolvedCategoryId = if (expense.categoryId > 0L) {
                expense.categoryId
            } else {
                val existingCat = categoryDao.findByGroupAndName(expense.categoryGroup, expense.subCategory)
                existingCat?.id ?: categoryDao.insertCategory(
                    ExpenseCategoryEntity(
                        groupType = expense.categoryGroup,
                        name = expense.subCategory,
                        isDefault = false
                    )
                )
            }

            val normalized = expense.copy(categoryId = resolvedCategoryId)
            val savedId = if (normalized.id == 0L) {
                expenseDao.insertExpense(normalized)
            } else {
                expenseDao.updateExpense(normalized)
                paymentDao.deleteByReference("EXPENSE", normalized.id)
                normalized.id
            }

            paymentDao.insertPaymentRecord(
                PaymentRecordEntity(
                    vehicleId = normalized.vehicleId,
                    referenceType = "EXPENSE",
                    referenceId = savedId,
                    amount = normalized.amount,
                    paymentMode = normalized.paymentMode,
                    recordDateMillis = normalized.expenseDateMillis,
                    description = normalized.description.ifBlank { normalized.subCategory }
                )
            )
            savedId
        }
    }

    suspend fun deleteExpense(expenseId: Long) {
        database.withTransaction {
            paymentDao.deleteByReference("EXPENSE", expenseId)
            expenseDao.deleteExpenseById(expenseId)
        }
    }

    suspend fun getSnapshotForBackup(): BackupSnapshot {
        CabLedgerDatabase.seedDefaults(database)
        return BackupSnapshot(
            vehicles = vehicleDao.getAllVehiclesOnce(),
            trips = tripDao.getAllTripsOnce(),
            categories = categoryDao.getAllCategoriesOnce(),
            expenses = expenseDao.getAllExpensesOnce(),
            paymentRecords = paymentDao.getAllPaymentRecordsOnce(),
            settings = settingsDao.getSettingsOnce() ?: AppSettingsEntity()
        )
    }

    /**
     * Non-destructive restore: never deletes existing records.
     * Remaps vehicle/trip/category IDs when importing so existing local IDs never collide or overwrite.
     */
    suspend fun restoreFromBackupNonDestructive(snapshot: BackupSnapshot): Triple<Int, Int, Int> {
        return database.withTransaction {
            CabLedgerDatabase.seedDefaults(database)
            val existingVehicles = vehicleDao.getAllVehiclesOnce()
            val existingTrips = tripDao.getAllTripsOnce()
            val existingExpenses = expenseDao.getAllExpensesOnce()
            val existingCategories = categoryDao.getAllCategoriesOnce().toMutableList()

            val vehicleIdMap = mutableMapOf<Long, Long>()
            var vehiclesAdded = 0

            for (v in snapshot.vehicles) {
                val match = existingVehicles.firstOrNull {
                    it.registrationNumber.equals(v.registrationNumber, ignoreCase = true) &&
                        it.name.equals(v.name, ignoreCase = true)
                }
                if (match != null) {
                    vehicleIdMap[v.id] = match.id
                } else {
                    val newId = vehicleDao.insertVehicle(v.copy(id = 0L))
                    vehicleIdMap[v.id] = newId
                    vehiclesAdded++
                }
            }

            val tripIdMap = mutableMapOf<Long, Long>()
            var tripsAdded = 0
            for (t in snapshot.trips) {
                val mappedVehicleId = vehicleIdMap[t.vehicleId] ?: continue
                val duplicate = existingTrips.any {
                    it.vehicleId == mappedVehicleId &&
                        it.tripDateMillis == t.tripDateMillis &&
                        it.fromLocation == t.fromLocation &&
                        it.toLocation == t.toLocation &&
                        it.startingKm == t.startingKm &&
                        it.endingKm == t.endingKm &&
                        it.totalIncome == t.totalIncome
                }
                if (!duplicate) {
                    val newTripId = tripDao.insertTrip(t.copy(id = 0L, vehicleId = mappedVehicleId))
                    tripIdMap[t.id] = newTripId
                    paymentDao.insertPaymentRecord(
                        PaymentRecordEntity(
                            vehicleId = mappedVehicleId,
                            referenceType = "TRIP_INCOME",
                            referenceId = newTripId,
                            amount = t.totalIncome,
                            paymentMode = t.paymentMode,
                            recordDateMillis = t.tripDateMillis,
                            description = "Trip: ${t.fromLocation} → ${t.toLocation}"
                        )
                    )
                    tripsAdded++
                } else {
                    val match = existingTrips.first {
                        it.vehicleId == mappedVehicleId &&
                            it.tripDateMillis == t.tripDateMillis &&
                            it.fromLocation == t.fromLocation &&
                            it.toLocation == t.toLocation
                    }
                    tripIdMap[t.id] = match.id
                }
            }

            var expensesAdded = 0
            for (e in snapshot.expenses) {
                val mappedVehicleId = vehicleIdMap[e.vehicleId] ?: continue
                val mappedTripId = e.tripId?.let { tripIdMap[it] }
                val cat = existingCategories.firstOrNull {
                    it.groupType.equals(e.categoryGroup, ignoreCase = true) &&
                        it.name.equals(e.subCategory, ignoreCase = true)
                } ?: run {
                    val newCat = ExpenseCategoryEntity(
                        groupType = e.categoryGroup,
                        name = e.subCategory,
                        isDefault = false
                    )
                    val newCatId = categoryDao.insertCategory(newCat)
                    val inserted = newCat.copy(id = newCatId)
                    existingCategories.add(inserted)
                    inserted
                }

                val duplicate = existingExpenses.any {
                    it.vehicleId == mappedVehicleId &&
                        it.expenseDateMillis == e.expenseDateMillis &&
                        it.amount == e.amount &&
                        it.subCategory == e.subCategory &&
                        it.description == e.description
                }
                if (!duplicate) {
                    val newExpId = expenseDao.insertExpense(
                        e.copy(
                            id = 0L,
                            vehicleId = mappedVehicleId,
                            tripId = mappedTripId,
                            categoryId = cat.id
                        )
                    )
                    paymentDao.insertPaymentRecord(
                        PaymentRecordEntity(
                            vehicleId = mappedVehicleId,
                            referenceType = "EXPENSE",
                            referenceId = newExpId,
                            amount = e.amount,
                            paymentMode = e.paymentMode,
                            recordDateMillis = e.expenseDateMillis,
                            description = e.description.ifBlank { e.subCategory }
                        )
                    )
                    expensesAdded++
                }
            }

            Triple(vehiclesAdded, tripsAdded, expensesAdded)
        }
    }
}

data class BackupSnapshot(
    val vehicles: List<VehicleEntity>,
    val trips: List<TripEntity>,
    val categories: List<ExpenseCategoryEntity>,
    val expenses: List<ExpenseEntity>,
    val paymentRecords: List<PaymentRecordEntity>,
    val settings: AppSettingsEntity
)
