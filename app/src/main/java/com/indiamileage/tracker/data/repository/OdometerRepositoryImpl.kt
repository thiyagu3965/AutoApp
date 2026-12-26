package com.indiamileage.tracker.data.repository

import androidx.room.withTransaction
import com.indiamileage.tracker.data.database.AppDatabase
import com.indiamileage.tracker.data.database.dao.OdometerLogDao
import com.indiamileage.tracker.data.database.dao.VehicleDao
import com.indiamileage.tracker.data.database.entities.toDomain
import com.indiamileage.tracker.data.database.entities.toEntity
import com.indiamileage.tracker.domain.model.OdometerLog
import com.indiamileage.tracker.domain.repository.OdometerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OdometerRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val odometerLogDao: OdometerLogDao,
    private val vehicleDao: VehicleDao
) : OdometerRepository {

    override fun observeAll(): Flow<List<OdometerLog>> =
        odometerLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeByVehicle(vehicleId: Long): Flow<List<OdometerLog>> =
        odometerLogDao.observeByVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: Long): OdometerLog? = odometerLogDao.getById(id)?.toDomain()

    override suspend fun getMaxOdometerForVehicle(vehicleId: Long): Double? =
        odometerLogDao.getMaxOdometerForVehicle(vehicleId)

    override suspend fun save(log: OdometerLog): Long {
        return database.withTransaction {
            val savedId = if (log.id == 0L) {
                odometerLogDao.insert(log.toEntity())
            } else {
                odometerLogDao.update(log.toEntity())
                log.id
            }
            recalculateInternal(log.vehicleId)
            savedId
        }
    }

    override suspend fun deleteById(id: Long) {
        database.withTransaction {
            val existing = odometerLogDao.getById(id) ?: return@withTransaction
            odometerLogDao.deleteById(id)
            recalculateInternal(existing.vehicleId)
        }
    }

    override suspend fun recalculateDistancesForVehicle(vehicleId: Long) {
        database.withTransaction {
            recalculateInternal(vehicleId)
        }
    }

    private suspend fun recalculateInternal(vehicleId: Long) {
        val vehicle = vehicleDao.getById(vehicleId) ?: return
        val logs = odometerLogDao.getByVehicleChronological(vehicleId)
        var prev = vehicle.openingOdometerKm
        for (entry in logs) {
            val distance = entry.odometerKm - prev
            if (entry.previousOdometerKm != prev || entry.distanceSincePreviousKm != distance) {
                odometerLogDao.update(
                    entry.copy(
                        previousOdometerKm = prev,
                        distanceSincePreviousKm = distance
                    )
                )
            }
            prev = entry.odometerKm
        }
    }
}
