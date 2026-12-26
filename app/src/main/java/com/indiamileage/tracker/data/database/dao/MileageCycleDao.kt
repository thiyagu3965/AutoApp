package com.indiamileage.tracker.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.indiamileage.tracker.data.database.entities.MileageCycleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MileageCycleDao {
    @Query("SELECT * FROM mileage_cycles ORDER BY startOdometerKm ASC")
    fun observeAll(): Flow<List<MileageCycleEntity>>

    @Query("SELECT * FROM mileage_cycles WHERE vehicleId = :vehicleId ORDER BY startOdometerKm ASC, startDateMillis ASC")
    fun observeByVehicle(vehicleId: Long): Flow<List<MileageCycleEntity>>

    @Query("SELECT * FROM mileage_cycles WHERE vehicleId = :vehicleId ORDER BY startOdometerKm ASC, startDateMillis ASC")
    suspend fun getByVehicle(vehicleId: Long): List<MileageCycleEntity>

    @Query("SELECT * FROM mileage_cycles ORDER BY id ASC")
    suspend fun getAll(): List<MileageCycleEntity>

    @Query("DELETE FROM mileage_cycles WHERE vehicleId = :vehicleId")
    suspend fun deleteByVehicle(vehicleId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cycles: List<MileageCycleEntity>)

    @Query("DELETE FROM mileage_cycles")
    suspend fun deleteAll()
}
