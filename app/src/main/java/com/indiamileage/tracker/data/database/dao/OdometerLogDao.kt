package com.indiamileage.tracker.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.indiamileage.tracker.data.database.entities.OdometerLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OdometerLogDao {
    @Query("SELECT * FROM odometer_logs ORDER BY dateTimeMillis DESC, id DESC")
    fun observeAll(): Flow<List<OdometerLogEntity>>

    @Query("SELECT * FROM odometer_logs WHERE vehicleId = :vehicleId ORDER BY dateTimeMillis DESC, id DESC")
    fun observeByVehicle(vehicleId: Long): Flow<List<OdometerLogEntity>>

    @Query("SELECT * FROM odometer_logs WHERE vehicleId = :vehicleId ORDER BY dateTimeMillis ASC, id ASC")
    suspend fun getByVehicleChronological(vehicleId: Long): List<OdometerLogEntity>

    @Query("SELECT * FROM odometer_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): OdometerLogEntity?

    @Query("SELECT * FROM odometer_logs ORDER BY id ASC")
    suspend fun getAll(): List<OdometerLogEntity>

    @Query("SELECT MAX(odometerKm) FROM odometer_logs WHERE vehicleId = :vehicleId")
    suspend fun getMaxOdometerForVehicle(vehicleId: Long): Double?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(log: OdometerLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<OdometerLogEntity>)

    @Update
    suspend fun update(log: OdometerLogEntity)

    @Delete
    suspend fun delete(log: OdometerLogEntity)

    @Query("DELETE FROM odometer_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM odometer_logs")
    suspend fun deleteAll()
}
