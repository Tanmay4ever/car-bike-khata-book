package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.PaymentRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentRecordDao {
    @Query("SELECT * FROM payment_records ORDER BY recordDateMillis DESC")
    fun observeAllPaymentRecords(): Flow<List<PaymentRecordEntity>>

    @Query("SELECT * FROM payment_records ORDER BY recordDateMillis DESC")
    suspend fun getAllPaymentRecordsOnce(): List<PaymentRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentRecord(record: PaymentRecordEntity): Long

    @Query("DELETE FROM payment_records WHERE referenceType = :referenceType AND referenceId = :referenceId")
    suspend fun deleteByReference(referenceType: String, referenceId: Long)
}
