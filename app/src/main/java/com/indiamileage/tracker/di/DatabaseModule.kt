package com.indiamileage.tracker.di

import android.content.Context
import androidx.room.Room
import com.indiamileage.tracker.data.database.AppDatabase
import com.indiamileage.tracker.data.database.DatabaseMigrations
import com.indiamileage.tracker.data.database.dao.ExpenseLogDao
import com.indiamileage.tracker.data.database.dao.FuelLogDao
import com.indiamileage.tracker.data.database.dao.MileageCycleDao
import com.indiamileage.tracker.data.database.dao.OdometerLogDao
import com.indiamileage.tracker.data.database.dao.ReminderDao
import com.indiamileage.tracker.data.database.dao.ServiceLogDao
import com.indiamileage.tracker.data.database.dao.TripLogDao
import com.indiamileage.tracker.data.database.dao.VehicleDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .build()
    }

    @Provides fun provideVehicleDao(db: AppDatabase): VehicleDao = db.vehicleDao()
    @Provides fun provideFuelLogDao(db: AppDatabase): FuelLogDao = db.fuelLogDao()
    @Provides fun provideOdometerLogDao(db: AppDatabase): OdometerLogDao = db.odometerLogDao()
    @Provides fun provideServiceLogDao(db: AppDatabase): ServiceLogDao = db.serviceLogDao()
    @Provides fun provideExpenseLogDao(db: AppDatabase): ExpenseLogDao = db.expenseLogDao()
    @Provides fun provideTripLogDao(db: AppDatabase): TripLogDao = db.tripLogDao()
    @Provides fun provideReminderDao(db: AppDatabase): ReminderDao = db.reminderDao()
    @Provides fun provideMileageCycleDao(db: AppDatabase): MileageCycleDao = db.mileageCycleDao()
}
