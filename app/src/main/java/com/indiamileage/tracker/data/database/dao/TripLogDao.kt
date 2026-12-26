package com.indiamileage.tracker.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.indiamileage.tracker.data.database.entities.TripLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TripLogDao {
    @Query("SELECT * FROM trip_logs ORDER BY tripDateMillis DESC, id DESC")
    fun observeAll(): Flow<List<TripLogEntity>>

    @Query("SELECT * FROM trip_logs WHERE vehicleId = :vehicleId ORDER BY tripDateMillis DESC, id DESC")
    fun observeByVehicle(vehicleId: Long): Flow<List<TripLogEntity>>

    @Query("SELECT * FROM trip_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TripLogEntity?

    @Query("SELECT * FROM trip_logs ORDER BY id ASC")
    suspend fun getAll(): List<TripLogEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(log: TripLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<TripLogEntity>)

    @Update
    suspend fun update(log: TripLogEntity)

    @Delete
    suspend fun delete(log: TripLogEntity)

    @Query("DELETE FROM trip_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM trip_logs")
    suspend fun deleteAll()
}
