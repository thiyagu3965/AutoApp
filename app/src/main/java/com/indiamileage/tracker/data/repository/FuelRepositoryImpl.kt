package com.indiamileage.tracker.data.repository

import androidx.room.withTransaction
import com.indiamileage.tracker.data.database.AppDatabase
import com.indiamileage.tracker.data.database.dao.FuelLogDao
import com.indiamileage.tracker.data.database.dao.MileageCycleDao
import com.indiamileage.tracker.data.database.entities.toDomain
import com.indiamileage.tracker.data.database.entities.toEntity
import com.indiamileage.tracker.domain.mileage.MileageCalculationEngine
import com.indiamileage.tracker.domain.model.FuelLog
import com.indiamileage.tracker.domain.model.MileageCycle
import com.indiamileage.tracker.domain.repository.FuelRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FuelRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val fuelLogDao: FuelLogDao,
    private val mileageCycleDao: MileageCycleDao
) : FuelRepository {

    override fun observeAll(): Flow<List<FuelLog>> =
        fuelLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeByVehicle(vehicleId: Long): Flow<List<FuelLog>> =
        fuelLogDao.observeByVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override fun observeAllCycles(): Flow<List<MileageCycle>> =
        mileageCycleDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeCyclesByVehicle(vehicleId: Long): Flow<List<MileageCycle>> =
        mileageCycleDao.observeByVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: Long): FuelLog? = fuelLogDao.getById(id)?.toDomain()

    override suspend fun getByVehicleChronological(vehicleId: Long): List<FuelLog> =
        fuelLogDao.getByVehicleChronological(vehicleId).map { it.toDomain() }

    override suspend fun getLatestFuelPrice(vehicleId: Long): Double? =
        fuelLogDao.getLatestFuelPrice(vehicleId)

    override suspend fun getMaxOdometerForVehicle(vehicleId: Long): Double? =
        fuelLogDao.getMaxOdometerForVehicle(vehicleId)

    override suspend fun saveFuelLogAndRecalculate(log: FuelLog): Long {
        return database.withTransaction {
            val now = System.currentTimeMillis()
            val previousVehicleId = if (log.id != 0L) fuelLogDao.getById(log.id)?.vehicleId else null

            val savedId = if (log.id == 0L) {
                fuelLogDao.insert(log.copy(createdAtMillis = now, updatedAtMillis = now).toEntity())
            } else {
                fuelLogDao.update(log.copy(updatedAtMillis = now).toEntity())
                log.id
            }

            // Recalculate for old vehicle if user moved the log between vehicles
            if (previousVehicleId != null && previousVehicleId != log.vehicleId) {
                recalculateInternal(previousVehicleId)
            }
            recalculateInternal(log.vehicleId)
            savedId
        }
    }

    override suspend fun deleteFuelLogAndRecalculate(logId: Long) {
        database.withTransaction {
            val existing = fuelLogDao.getById(logId) ?: return@withTransaction
            fuelLogDao.deleteById(logId)
            recalculateInternal(existing.vehicleId)
        }
    }

    override suspend fun recalculateCyclesForVehicle(vehicleId: Long) {
        database.withTransaction {
            recalculateInternal(vehicleId)
        }
    }

    private suspend fun recalculateInternal(vehicleId: Long) {
        val logs = fuelLogDao.getByVehicleChronological(vehicleId).map { it.toDomain() }
        val summary = MileageCalculationEngine.calculateForVehicle(vehicleId, logs)
        mileageCycleDao.deleteByVehicle(vehicleId)
        if (summary.cycles.isNotEmpty()) {
            mileageCycleDao.insertAll(summary.cycles.map { it.toEntity() })
        }
    }
}
