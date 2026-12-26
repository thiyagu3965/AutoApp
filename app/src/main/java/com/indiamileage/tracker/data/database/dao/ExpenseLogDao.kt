package com.indiamileage.tracker.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.indiamileage.tracker.data.database.entities.ExpenseLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseLogDao {
    @Query("SELECT * FROM expense_logs ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<ExpenseLogEntity>>

    @Query("SELECT * FROM expense_logs WHERE vehicleId = :vehicleId ORDER BY dateMillis DESC, id DESC")
    fun observeByVehicle(vehicleId: Long): Flow<List<ExpenseLogEntity>>

    @Query("SELECT * FROM expense_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ExpenseLogEntity?

    @Query("SELECT * FROM expense_logs ORDER BY id ASC")
    suspend fun getAll(): List<ExpenseLogEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(log: ExpenseLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<ExpenseLogEntity>)

    @Update
    suspend fun update(log: ExpenseLogEntity)

    @Delete
    suspend fun delete(log: ExpenseLogEntity)

    @Query("DELETE FROM expense_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM expense_logs")
    suspend fun deleteAll()
}
