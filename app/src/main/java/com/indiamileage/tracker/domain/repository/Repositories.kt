package com.indiamileage.tracker.domain.repository

import com.indiamileage.tracker.domain.model.ExpenseLog
import com.indiamileage.tracker.domain.model.FuelLog
import com.indiamileage.tracker.domain.model.MileageCycle
import com.indiamileage.tracker.domain.model.OdometerLog
import com.indiamileage.tracker.domain.model.Reminder
import com.indiamileage.tracker.domain.model.ServiceLog
import com.indiamileage.tracker.domain.model.TripLog
import com.indiamileage.tracker.domain.model.Vehicle
import kotlinx.coroutines.flow.Flow

interface VehicleRepository {
    fun observeAll(): Flow<List<Vehicle>>
    fun observeActive(): Flow<List<Vehicle>>
    fun observeById(id: Long): Flow<Vehicle?>
    suspend fun getById(id: Long): Vehicle?
    suspend fun getAll(): List<Vehicle>
    suspend fun insert(vehicle: Vehicle): Long
    suspend fun update(vehicle: Vehicle)
    suspend fun delete(vehicle: Vehicle)
    suspend fun deleteById(id: Long)
}

interface FuelRepository {
    fun observeAll(): Flow<List<FuelLog>>
    fun observeByVehicle(vehicleId: Long): Flow<List<FuelLog>>
    fun observeAllCycles(): Flow<List<MileageCycle>>
    fun observeCyclesByVehicle(vehicleId: Long): Flow<List<MileageCycle>>
    suspend fun getById(id: Long): FuelLog?
    suspend fun getByVehicleChronological(vehicleId: Long): List<FuelLog>
    suspend fun getLatestFuelPrice(vehicleId: Long): Double?
    suspend fun getMaxOdometerForVehicle(vehicleId: Long): Double?
    suspend fun saveFuelLogAndRecalculate(log: FuelLog): Long
    suspend fun deleteFuelLogAndRecalculate(logId: Long)
    suspend fun recalculateCyclesForVehicle(vehicleId: Long)
}

interface OdometerRepository {
    fun observeAll(): Flow<List<OdometerLog>>
    fun observeByVehicle(vehicleId: Long): Flow<List<OdometerLog>>
    suspend fun getById(id: Long): OdometerLog?
    suspend fun getMaxOdometerForVehicle(vehicleId: Long): Double?
    suspend fun save(log: OdometerLog): Long
    suspend fun deleteById(id: Long)
    suspend fun recalculateDistancesForVehicle(vehicleId: Long)
}

interface ServiceRepository {
    fun observeAll(): Flow<List<ServiceLog>>
    fun observeByVehicle(vehicleId: Long): Flow<List<ServiceLog>>
    suspend fun getById(id: Long): ServiceLog?
    suspend fun save(log: ServiceLog): Long
    suspend fun deleteById(id: Long)
}

interface ExpenseRepository {
    fun observeAll(): Flow<List<ExpenseLog>>
    fun observeByVehicle(vehicleId: Long): Flow<List<ExpenseLog>>
    suspend fun getById(id: Long): ExpenseLog?
    suspend fun save(log: ExpenseLog): Long
    suspend fun deleteById(id: Long)
}

interface TripRepository {
    fun observeAll(): Flow<List<TripLog>>
    fun observeByVehicle(vehicleId: Long): Flow<List<TripLog>>
    suspend fun getById(id: Long): TripLog?
    suspend fun save(log: TripLog): Long
    suspend fun deleteById(id: Long)
}

interface ReminderRepository {
    fun observeAll(): Flow<List<Reminder>>
    fun observeByVehicle(vehicleId: Long): Flow<List<Reminder>>
    suspend fun getActiveReminders(): List<Reminder>
    suspend fun getById(id: Long): Reminder?
    suspend fun save(reminder: Reminder): Long
    suspend fun markCompleted(id: Long, completed: Boolean)
    suspend fun markNotified(id: Long, timestampMillis: Long)
    suspend fun deleteById(id: Long)
}
