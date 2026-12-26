package com.indiamileage.tracker.data.repository

import com.indiamileage.tracker.data.database.dao.VehicleDao
import com.indiamileage.tracker.data.database.entities.toDomain
import com.indiamileage.tracker.data.database.entities.toEntity
import com.indiamileage.tracker.domain.model.Vehicle
import com.indiamileage.tracker.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VehicleRepositoryImpl @Inject constructor(
    private val vehicleDao: VehicleDao
) : VehicleRepository {
    override fun observeAll(): Flow<List<Vehicle>> =
        vehicleDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeActive(): Flow<List<Vehicle>> =
        vehicleDao.observeActive().map { list -> list.map { it.toDomain() } }

    override fun observeById(id: Long): Flow<Vehicle?> =
        vehicleDao.observeById(id).map { it?.toDomain() }

    override suspend fun getById(id: Long): Vehicle? = vehicleDao.getById(id)?.toDomain()

    override suspend fun getAll(): List<Vehicle> = vehicleDao.getAll().map { it.toDomain() }

    override suspend fun insert(vehicle: Vehicle): Long {
        val now = System.currentTimeMillis()
        return vehicleDao.insert(vehicle.copy(createdAtMillis = now, updatedAtMillis = now).toEntity())
    }

    override suspend fun update(vehicle: Vehicle) {
        vehicleDao.update(vehicle.copy(updatedAtMillis = System.currentTimeMillis()).toEntity())
    }

    override suspend fun delete(vehicle: Vehicle) {
        vehicleDao.delete(vehicle.toEntity())
    }

    override suspend fun deleteById(id: Long) {
        vehicleDao.deleteById(id)
    }
}
