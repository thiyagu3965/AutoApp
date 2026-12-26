package com.indiamileage.tracker.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.indiamileage.tracker.data.database.entities.ServiceLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceLogDao {
    @Query("SELECT * FROM service_logs ORDER BY serviceDateMillis DESC, id DESC")
    fun observeAll(): Flow<List<ServiceLogEntity>>

    @Query("SELECT * FROM service_logs WHERE vehicleId = :vehicleId ORDER BY serviceDateMillis DESC, id DESC")
    fun observeByVehicle(vehicleId: Long): Flow<List<ServiceLogEntity>>

    @Query("SELECT * FROM service_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ServiceLogEntity?

    @Query("SELECT * FROM service_logs ORDER BY id ASC")
    suspend fun getAll(): List<ServiceLogEntity>

    @Query("SELECT MAX(odometerKm) FROM service_logs WHERE vehicleId = :vehicleId")
    suspend fun getMaxOdometerForVehicle(vehicleId: Long): Double?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(log: ServiceLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<ServiceLogEntity>)

    @Update
    suspend fun update(log: ServiceLogEntity)

    @Delete
    suspend fun delete(log: ServiceLogEntity)

    @Query("DELETE FROM service_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM service_logs")
    suspend fun deleteAll()
}
