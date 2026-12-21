package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AppSettingsDao
import com.example.data.local.dao.ExpenseCategoryDao
import com.example.data.local.dao.ExpenseDao
import com.example.data.local.dao.PaymentRecordDao
import com.example.data.local.dao.TripDao
import com.example.data.local.dao.VehicleDao
import com.example.data.local.entity.AppSettingsEntity
import com.example.data.local.entity.ExpenseCategoryEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.PaymentRecordEntity
import com.example.data.local.entity.TripEntity
import com.example.data.local.entity.VehicleEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        VehicleEntity::class,
        TripEntity::class,
        ExpenseCategoryEntity::class,
        ExpenseEntity::class,
        PaymentRecordEntity::class,
        AppSettingsEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class CabLedgerDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun tripDao(): TripDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun expenseCategoryDao(): ExpenseCategoryDao
    abstract fun paymentRecordDao(): PaymentRecordDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: CabLedgerDatabase? = null
        private val seedMutex = Mutex()

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vehicles ADD COLUMN defaultPlatform TEXT NOT NULL DEFAULT 'Direct'")
                db.execSQL("ALTER TABLE trips ADD COLUMN platform TEXT NOT NULL DEFAULT 'Direct'")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Re-point any expenses referencing duplicate category rows to the lowest id per (groupType, name)
                db.execSQL(
                    """
                    UPDATE expenses
                    SET categoryId = (
                        SELECT MIN(ec2.id)
                        FROM expense_categories ec1
                        JOIN expense_categories ec2
                          ON ec1.groupType = ec2.groupType AND ec1.name = ec2.name
                        WHERE ec1.id = expenses.categoryId
                    )
                    WHERE EXISTS (
                        SELECT 1 FROM expense_categories ec WHERE ec.id = expenses.categoryId
                    )
                    """.trimIndent()
                )
                // Remove duplicate rows in expense_categories
                db.execSQL(
                    """
                    DELETE FROM expense_categories
                    WHERE id NOT IN (
                        SELECT MIN(id) FROM expense_categories GROUP BY groupType, name
                    )
                    """.trimIndent()
                )
                // Enforce uniqueness going forward
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_expense_categories_groupType_name ON expense_categories (groupType, name)"
                )
            }
        }

        val DEFAULT_EXPENSE_CATEGORIES: List<ExpenseCategoryEntity> = listOf(
            // A. Fuel Expenses
            ExpenseCategoryEntity(groupType = "FUEL", name = "Petrol", isDefault = true),
            ExpenseCategoryEntity(groupType = "FUEL", name = "Diesel", isDefault = true),
            ExpenseCategoryEntity(groupType = "FUEL", name = "CNG", isDefault = true),
            ExpenseCategoryEntity(groupType = "FUEL", name = "EV Charging", isDefault = true),
            // B. Toll Expenses
            ExpenseCategoryEntity(groupType = "TOLL", name = "Toll Plaza", isDefault = true),
            // C. Driver Expenses
            ExpenseCategoryEntity(groupType = "DRIVER", name = "Driver Salary", isDefault = true),
            ExpenseCategoryEntity(groupType = "DRIVER", name = "Daily Driver Payment", isDefault = true),
            ExpenseCategoryEntity(groupType = "DRIVER", name = "Driver Allowance", isDefault = true),
            ExpenseCategoryEntity(groupType = "DRIVER", name = "Driver Food Expenses", isDefault = true),
            ExpenseCategoryEntity(groupType = "DRIVER", name = "Driver Accommodation", isDefault = true),
            ExpenseCategoryEntity(groupType = "DRIVER", name = "Other Driver Costs", isDefault = true),
            // D. Vehicle Maintenance
            ExpenseCategoryEntity(groupType = "MAINTENANCE", name = "Engine Oil", isDefault = true),
            ExpenseCategoryEntity(groupType = "MAINTENANCE", name = "Tyre Replacement", isDefault = true),
            ExpenseCategoryEntity(groupType = "MAINTENANCE", name = "Vehicle Servicing", isDefault = true),
            ExpenseCategoryEntity(groupType = "MAINTENANCE", name = "Battery", isDefault = true),
            ExpenseCategoryEntity(groupType = "MAINTENANCE", name = "Repairs", isDefault = true),
            ExpenseCategoryEntity(groupType = "MAINTENANCE", name = "Insurance", isDefault = true),
            ExpenseCategoryEntity(groupType = "MAINTENANCE", name = "PUC", isDefault = true),
            ExpenseCategoryEntity(groupType = "MAINTENANCE", name = "Permit", isDefault = true),
            ExpenseCategoryEntity(groupType = "MAINTENANCE", name = "Vehicle Washing", isDefault = true),
            // E. Other Expenses
            ExpenseCategoryEntity(groupType = "OTHER", name = "Parking", isDefault = true),
            ExpenseCategoryEntity(groupType = "OTHER", name = "Challan / Fine", isDefault = true),
            ExpenseCategoryEntity(groupType = "OTHER", name = "Cleaning", isDefault = true),
            ExpenseCategoryEntity(groupType = "OTHER", name = "Commission", isDefault = true),
            ExpenseCategoryEntity(groupType = "OTHER", name = "Miscellaneous Expenses", isDefault = true)
        )

        fun getInstance(context: Context): CabLedgerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CabLedgerDatabase::class.java,
                    "cab_ledger.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            INSTANCE?.let { database ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    seedDefaults(database)
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun seedDefaults(database: CabLedgerDatabase) {
            seedMutex.withLock {
                val categoryDao = database.expenseCategoryDao()
                val existingPairs = categoryDao.getAllCategoriesOnce()
                    .map { it.groupType to it.name }
                    .toSet()
                val missing = DEFAULT_EXPENSE_CATEGORIES.filter { (it.groupType to it.name) !in existingPairs }
                if (missing.isNotEmpty()) {
                    categoryDao.insertCategories(missing)
                }
                val settingsDao = database.appSettingsDao()
                if (settingsDao.getSettingsOnce() == null) {
                    settingsDao.upsertSettings(AppSettingsEntity())
                }
            }
        }
    }
}
