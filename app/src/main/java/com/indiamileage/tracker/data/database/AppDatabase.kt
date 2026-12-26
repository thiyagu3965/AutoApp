package com.indiamileage.tracker.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.indiamileage.tracker.data.database.converters.Converters
import com.indiamileage.tracker.data.database.dao.ExpenseLogDao
import com.indiamileage.tracker.data.database.dao.FuelLogDao
import com.indiamileage.tracker.data.database.dao.MileageCycleDao
import com.indiamileage.tracker.data.database.dao.OdometerLogDao
import com.indiamileage.tracker.data.database.dao.ReminderDao
import com.indiamileage.tracker.data.database.dao.ServiceLogDao
import com.indiamileage.tracker.data.database.dao.TripLogDao
import com.indiamileage.tracker.data.database.dao.VehicleDao
import com.indiamileage.tracker.data.database.entities.ExpenseLogEntity
import com.indiamileage.tracker.data.database.entities.FuelLogEntity
import com.indiamileage.tracker.data.database.entities.MileageCycleEntity
import com.indiamileage.tracker.data.database.entities.OdometerLogEntity
import com.indiamileage.tracker.data.database.entities.ReminderEntity
import com.indiamileage.tracker.data.database.entities.ServiceLogEntity
import com.indiamileage.tracker.data.database.entities.TripLogEntity
import com.indiamileage.tracker.data.database.entities.VehicleEntity

@Database(
    entities = [
        VehicleEntity::class,
        FuelLogEntity::class,
        OdometerLogEntity::class,
        ServiceLogEntity::class,
        ExpenseLogEntity::class,
        TripLogEntity::class,
        ReminderEntity::class,
        MileageCycleEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun fuelLogDao(): FuelLogDao
    abstract fun odometerLogDao(): OdometerLogDao
    abstract fun serviceLogDao(): ServiceLogDao
    abstract fun expenseLogDao(): ExpenseLogDao
    abstract fun tripLogDao(): TripLogDao
    abstract fun reminderDao(): ReminderDao
    abstract fun mileageCycleDao(): MileageCycleDao

    companion object {
        const val DATABASE_NAME = "vehicle_mileage_tracker.db"
    }
}
