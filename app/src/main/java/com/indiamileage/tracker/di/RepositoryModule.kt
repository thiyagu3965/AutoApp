package com.indiamileage.tracker.di

import com.indiamileage.tracker.data.repository.ExpenseRepositoryImpl
import com.indiamileage.tracker.data.repository.FuelRepositoryImpl
import com.indiamileage.tracker.data.repository.OdometerRepositoryImpl
import com.indiamileage.tracker.data.repository.ReminderRepositoryImpl
import com.indiamileage.tracker.data.repository.ServiceRepositoryImpl
import com.indiamileage.tracker.data.repository.TripRepositoryImpl
import com.indiamileage.tracker.data.repository.VehicleRepositoryImpl
import com.indiamileage.tracker.domain.repository.ExpenseRepository
import com.indiamileage.tracker.domain.repository.FuelRepository
import com.indiamileage.tracker.domain.repository.OdometerRepository
import com.indiamileage.tracker.domain.repository.ReminderRepository
import com.indiamileage.tracker.domain.repository.ServiceRepository
import com.indiamileage.tracker.domain.repository.TripRepository
import com.indiamileage.tracker.domain.repository.VehicleRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindVehicleRepository(impl: VehicleRepositoryImpl): VehicleRepository
    @Binds @Singleton abstract fun bindFuelRepository(impl: FuelRepositoryImpl): FuelRepository
    @Binds @Singleton abstract fun bindOdometerRepository(impl: OdometerRepositoryImpl): OdometerRepository
    @Binds @Singleton abstract fun bindServiceRepository(impl: ServiceRepositoryImpl): ServiceRepository
    @Binds @Singleton abstract fun bindExpenseRepository(impl: ExpenseRepositoryImpl): ExpenseRepository
    @Binds @Singleton abstract fun bindTripRepository(impl: TripRepositoryImpl): TripRepository
    @Binds @Singleton abstract fun bindReminderRepository(impl: ReminderRepositoryImpl): ReminderRepository
}
