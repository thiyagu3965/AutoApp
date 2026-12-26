package com.indiamileage.tracker.domain.model

data class Vehicle(
    val id: Long = 0L,
    val name: String,
    val registrationNumber: String,
    val vehicleType: VehicleType,
    val fuelType: FuelType,
    val openingOdometerKm: Double,
    val dateAddedMillis: Long,
    val manufacturer: String? = null,
    val model: String? = null,
    val variant: String? = null,
    val manufacturingYear: Int? = null,
    val purchaseDateMillis: Long? = null,
    val purchasePrice: Double? = null,
    val tankCapacity: Double? = null,
    val photoPath: String? = null,
    val insuranceExpiryMillis: Long? = null,
    val pucExpiryMillis: Long? = null,
    val notes: String? = null,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class FuelLog(
    val id: Long = 0L,
    val vehicleId: Long,
    val dateTimeMillis: Long,
    val odometerKm: Double,
    val pricePerUnit: Double,
    val quantity: Double,
    val totalAmount: Double,
    val isFullTank: Boolean,
    val inputMode: FuelInputMode = FuelInputMode.ENTER_AMOUNT,
    val stationName: String? = null,
    val fuelBrand: String? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.UPI,
    val receiptPath: String? = null,
    val notes: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class OdometerLog(
    val id: Long = 0L,
    val vehicleId: Long,
    val dateTimeMillis: Long,
    val odometerKm: Double,
    val previousOdometerKm: Double,
    val distanceSincePreviousKm: Double,
    val isCorrection: Boolean = false,
    val photoPath: String? = null,
    val notes: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ServiceLog(
    val id: Long = 0L,
    val vehicleId: Long,
    val serviceDateMillis: Long,
    val odometerKm: Double,
    val serviceCentre: String? = null,
    val category: ServiceCategory,
    val labourCost: Double,
    val partsCost: Double,
    val otherCost: Double,
    val totalCost: Double,
    val nextServiceDateMillis: Long? = null,
    val nextServiceKm: Double? = null,
    val receiptPath: String? = null,
    val notes: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ExpenseLog(
    val id: Long = 0L,
    val vehicleId: Long,
    val dateMillis: Long,
    val category: ExpenseCategory,
    val description: String,
    val amount: Double,
    val paymentMethod: PaymentMethod = PaymentMethod.UPI,
    val receiptPath: String? = null,
    val notes: String? = null,
    val linkedFuelLogId: Long? = null,
    val linkedServiceLogId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class TripLog(
    val id: Long = 0L,
    val vehicleId: Long,
    val tripDateMillis: Long,
    val startLocation: String,
    val destination: String,
    val distanceKm: Double,
    val tripType: TripType,
    val passengers: Int,
    val mileageUsed: Double,
    val isEstimatedMileage: Boolean,
    val fuelPriceUsed: Double,
    val requiredFuel: Double,
    val estimatedFuelCost: Double,
    val tollCost: Double,
    val parkingCost: Double,
    val otherExpenses: Double,
    val totalTripCost: Double,
    val costPerPassenger: Double,
    val notes: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class Reminder(
    val id: Long = 0L,
    val vehicleId: Long,
    val type: ReminderType,
    val title: String,
    val description: String? = null,
    val dueDateMillis: Long? = null,
    val dueOdometerKm: Double? = null,
    val isCompleted: Boolean = false,
    val isEnabled: Boolean = true,
    val lastNotifiedMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class MileageCycle(
    val id: Long = 0L,
    val vehicleId: Long,
    val startFuelLogId: Long,
    val endFuelLogId: Long? = null,
    val startDateMillis: Long,
    val endDateMillis: Long? = null,
    val startOdometerKm: Double,
    val endOdometerKm: Double? = null,
    val distanceKm: Double,
    val fuelConsumed: Double,
    val actualMileage: Double?,
    val refillCount: Int,
    val status: MileageCycleStatus,
    val errorReason: String? = null
)
