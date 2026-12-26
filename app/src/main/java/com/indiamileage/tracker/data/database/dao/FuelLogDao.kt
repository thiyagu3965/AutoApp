package com.indiamileage.tracker.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.indiamileage.tracker.data.database.entities.FuelLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FuelLogDao {
    @Query("SELECT * FROM fuel_logs ORDER BY dateTimeMillis DESC, odometerKm DESC")
    fun observeAll(): Flow<List<FuelLogEntity>>

    @Query("SELECT * FROM fuel_logs WHERE vehicleId = :vehicleId ORDER BY dateTimeMillis DESC, odometerKm DESC")
    fun observeByVehicle(vehicleId: Long): Flow<List<FuelLogEntity>>

    @Query("SELECT * FROM fuel_logs WHERE vehicleId = :vehicleId ORDER BY odometerKm ASC, dateTimeMillis ASC, id ASC")
    suspend fun getByVehicleChronological(vehicleId: Long): List<FuelLogEntity>

    @Query("SELECT * FROM fuel_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FuelLogEntity?

    @Query("SELECT * FROM fuel_logs ORDER BY id ASC")
    suspend fun getAll(): List<FuelLogEntity>

    @Query("SELECT MAX(odometerKm) FROM fuel_logs WHERE vehicleId = :vehicleId")
    suspend fun getMaxOdometerForVehicle(vehicleId: Long): Double?

    @Query("SELECT pricePerUnit FROM fuel_logs WHERE vehicleId = :vehicleId ORDER BY dateTimeMillis DESC, id DESC LIMIT 1")
    suspend fun getLatestFuelPrice(vehicleId: Long): Double?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(log: FuelLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<FuelLogEntity>)

    @Update
    suspend fun update(log: FuelLogEntity)

    @Delete
    suspend fun delete(log: FuelLogEntity)

    @Query("DELETE FROM fuel_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM fuel_logs")
    suspend fun deleteAll()
}
