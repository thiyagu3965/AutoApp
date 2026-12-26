package com.indiamileage.tracker.data.repository

import com.indiamileage.tracker.data.database.dao.ExpenseLogDao
import com.indiamileage.tracker.data.database.dao.ReminderDao
import com.indiamileage.tracker.data.database.dao.ServiceLogDao
import com.indiamileage.tracker.data.database.dao.TripLogDao
import com.indiamileage.tracker.data.database.entities.toDomain
import com.indiamileage.tracker.data.database.entities.toEntity
import com.indiamileage.tracker.domain.model.ExpenseLog
import com.indiamileage.tracker.domain.model.Reminder
import com.indiamileage.tracker.domain.model.ServiceLog
import com.indiamileage.tracker.domain.model.TripLog
import com.indiamileage.tracker.domain.repository.ExpenseRepository
import com.indiamileage.tracker.domain.repository.ReminderRepository
import com.indiamileage.tracker.domain.repository.ServiceRepository
import com.indiamileage.tracker.domain.repository.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServiceRepositoryImpl @Inject constructor(
    private val serviceLogDao: ServiceLogDao
) : ServiceRepository {
    override fun observeAll(): Flow<List<ServiceLog>> =
        serviceLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeByVehicle(vehicleId: Long): Flow<List<ServiceLog>> =
        serviceLogDao.observeByVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: Long): ServiceLog? = serviceLogDao.getById(id)?.toDomain()

    override suspend fun save(log: ServiceLog): Long {
        return if (log.id == 0L) serviceLogDao.insert(log.toEntity())
        else {
            serviceLogDao.update(log.toEntity())
            log.id
        }
    }

    override suspend fun deleteById(id: Long) = serviceLogDao.deleteById(id)
}

@Singleton
class ExpenseRepositoryImpl @Inject constructor(
    private val expenseLogDao: ExpenseLogDao
) : ExpenseRepository {
    override fun observeAll(): Flow<List<ExpenseLog>> =
        expenseLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeByVehicle(vehicleId: Long): Flow<List<ExpenseLog>> =
        expenseLogDao.observeByVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: Long): ExpenseLog? = expenseLogDao.getById(id)?.toDomain()

    override suspend fun save(log: ExpenseLog): Long {
        return if (log.id == 0L) expenseLogDao.insert(log.toEntity())
        else {
            expenseLogDao.update(log.toEntity())
            log.id
        }
    }

    override suspend fun deleteById(id: Long) = expenseLogDao.deleteById(id)
}

@Singleton
class TripRepositoryImpl @Inject constructor(
    private val tripLogDao: TripLogDao
) : TripRepository {
    override fun observeAll(): Flow<List<TripLog>> =
        tripLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeByVehicle(vehicleId: Long): Flow<List<TripLog>> =
        tripLogDao.observeByVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: Long): TripLog? = tripLogDao.getById(id)?.toDomain()

    override suspend fun save(log: TripLog): Long {
        return if (log.id == 0L) tripLogDao.insert(log.toEntity())
        else {
            tripLogDao.update(log.toEntity())
            log.id
        }
    }

    override suspend fun deleteById(id: Long) = tripLogDao.deleteById(id)
}

@Singleton
class ReminderRepositoryImpl @Inject constructor(
    private val reminderDao: ReminderDao
) : ReminderRepository {
    override fun observeAll(): Flow<List<Reminder>> =
        reminderDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeByVehicle(vehicleId: Long): Flow<List<Reminder>> =
        reminderDao.observeByVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override suspend fun getActiveReminders(): List<Reminder> =
        reminderDao.getActiveReminders().map { it.toDomain() }

    override suspend fun getById(id: Long): Reminder? = reminderDao.getById(id)?.toDomain()

    override suspend fun save(reminder: Reminder): Long {
        return if (reminder.id == 0L) reminderDao.insert(reminder.toEntity())
        else {
            reminderDao.update(reminder.toEntity())
            reminder.id
        }
    }

    override suspend fun markCompleted(id: Long, completed: Boolean) {
        val current = reminderDao.getById(id) ?: return
        reminderDao.update(current.copy(isCompleted = completed))
    }

    override suspend fun markNotified(id: Long, timestampMillis: Long) {
        val current = reminderDao.getById(id) ?: return
        reminderDao.update(current.copy(lastNotifiedMillis = timestampMillis))
    }

    override suspend fun deleteById(id: Long) = reminderDao.deleteById(id)
}
