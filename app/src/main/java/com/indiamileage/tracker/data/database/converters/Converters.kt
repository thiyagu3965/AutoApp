package com.indiamileage.tracker.data.database.converters

import androidx.room.TypeConverter
import com.indiamileage.tracker.domain.model.ExpenseCategory
import com.indiamileage.tracker.domain.model.FuelInputMode
import com.indiamileage.tracker.domain.model.FuelType
import com.indiamileage.tracker.domain.model.MileageCycleStatus
import com.indiamileage.tracker.domain.model.PaymentMethod
import com.indiamileage.tracker.domain.model.ReminderType
import com.indiamileage.tracker.domain.model.ServiceCategory
import com.indiamileage.tracker.domain.model.TripType
import com.indiamileage.tracker.domain.model.VehicleType

class Converters {
    @TypeConverter fun fromVehicleType(v: VehicleType): String = v.name
    @TypeConverter fun toVehicleType(v: String): VehicleType =
        runCatching { VehicleType.valueOf(v) }.getOrDefault(VehicleType.OTHER)

    @TypeConverter fun fromFuelType(v: FuelType): String = v.name
    @TypeConverter fun toFuelType(v: String): FuelType =
        runCatching { FuelType.valueOf(v) }.getOrDefault(FuelType.PETROL)

    @TypeConverter fun fromPaymentMethod(v: PaymentMethod): String = v.name
    @TypeConverter fun toPaymentMethod(v: String): PaymentMethod =
        runCatching { PaymentMethod.valueOf(v) }.getOrDefault(PaymentMethod.OTHER)

    @TypeConverter fun fromServiceCategory(v: ServiceCategory): String = v.name
    @TypeConverter fun toServiceCategory(v: String): ServiceCategory =
        runCatching { ServiceCategory.valueOf(v) }.getOrDefault(ServiceCategory.OTHER)

    @TypeConverter fun fromExpenseCategory(v: ExpenseCategory): String = v.name
    @TypeConverter fun toExpenseCategory(v: String): ExpenseCategory =
        runCatching { ExpenseCategory.valueOf(v) }.getOrDefault(ExpenseCategory.OTHER)

    @TypeConverter fun fromReminderType(v: ReminderType): String = v.name
    @TypeConverter fun toReminderType(v: String): ReminderType =
        runCatching { ReminderType.valueOf(v) }.getOrDefault(ReminderType.CUSTOM)

    @TypeConverter fun fromFuelInputMode(v: FuelInputMode): String = v.name
    @TypeConverter fun toFuelInputMode(v: String): FuelInputMode =
        runCatching { FuelInputMode.valueOf(v) }.getOrDefault(FuelInputMode.ENTER_AMOUNT)

    @TypeConverter fun fromTripType(v: TripType): String = v.name
    @TypeConverter fun toTripType(v: String): TripType =
        runCatching { TripType.valueOf(v) }.getOrDefault(TripType.ONE_WAY)

    @TypeConverter fun fromMileageCycleStatus(v: MileageCycleStatus): String = v.name
    @TypeConverter fun toMileageCycleStatus(v: String): MileageCycleStatus =
        runCatching { MileageCycleStatus.valueOf(v) }.getOrDefault(MileageCycleStatus.INVALID)
}
