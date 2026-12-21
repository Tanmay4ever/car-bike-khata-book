package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CabLedgerDatabase
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.TripEntity
import com.example.data.local.entity.VehicleEntity
import com.example.data.repository.CabLedgerRepository
import com.example.domain.util.ExportBackupManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var database: CabLedgerDatabase
    private lateinit var repository: CabLedgerRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CabLedgerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CabLedgerRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Car / Bike Khata - Expense", appName)
    }

    @Test
    fun `save vehicle trip expense and non-destructive json backup restore`() = runTest {
        repository.ensureDefaultsSeeded()

        val vehicleId = repository.saveVehicle(
            VehicleEntity(
                name = "Dzire Cab",
                registrationNumber = "MH 02 AB 1234",
                vehicleType = "Sedan",
                fuelType = "CNG",
                model = "2023",
                startingOdometerKm = 12000.0
            )
        )

        val tripId = repository.saveTrip(
            TripEntity(
                vehicleId = vehicleId,
                tripDateMillis = 1_700_000_000_000L,
                fromLocation = "Mumbai Airport",
                toLocation = "Pune",
                startingKm = 12000.0,
                endingKm = 12200.0,
                totalKm = 200.0,
                fareAmount = 4000.0,
                extraCharges = 200.0,
                totalIncome = 4200.0,
                paymentMode = "UPI"
            )
        )

        repository.saveExpense(
            ExpenseEntity(
                vehicleId = vehicleId,
                tripId = tripId,
                categoryId = 0L,
                categoryGroup = "TOLL",
                subCategory = "Toll Plaza",
                expenseDateMillis = 1_700_000_000_000L,
                amount = 320.0,
                paymentMode = "UPI",
                description = "Khalapur Toll"
            )
        )

        val snapshot = repository.getSnapshotForBackup()
        val json = ExportBackupManager.serializeBackupJson(snapshot)
        assertTrue(json.contains("Mumbai Airport"))
        assertTrue(json.contains("Khalapur Toll"))

        // Non-destructive restore on existing database must not duplicate or delete records
        val parsed = ExportBackupManager.parseBackupJson(json)
        val (vAdded, tAdded, eAdded) = repository.restoreFromBackupNonDestructive(parsed)
        assertEquals(0, vAdded)
        assertEquals(0, tAdded)
        assertEquals(0, eAdded)

        assertEquals(1, repository.vehicles.first().size)
        assertEquals(1, repository.trips.first().size)
        assertEquals(1, repository.expenses.first().size)
    }
}
