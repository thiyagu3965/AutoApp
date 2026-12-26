package com.indiamileage.tracker.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.indiamileage.tracker.domain.model.TripLog
import com.indiamileage.tracker.domain.model.TripType

@Entity(
    tableName = "trip_logs",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vehicleId"]),
        Index(value = ["tripDateMillis"])
    ]
)
data class TripLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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

fun TripLogEntity.toDomain() = TripLog(
    id = id,
    vehicleId = vehicleId,
    tripDateMillis = tripDateMillis,
    startLocation = startLocation,
    destination = destination,
    distanceKm = distanceKm,
    tripType = tripType,
    passengers = passengers,
    mileageUsed = mileageUsed,
    isEstimatedMileage = isEstimatedMileage,
    fuelPriceUsed = fuelPriceUsed,
    requiredFuel = requiredFuel,
    estimatedFuelCost = estimatedFuelCost,
    tollCost = tollCost,
    parkingCost = parkingCost,
    otherExpenses = otherExpenses,
    totalTripCost = totalTripCost,
    costPerPassenger = costPerPassenger,
    notes = notes,
    createdAtMillis = createdAtMillis
)

fun TripLog.toEntity() = TripLogEntity(
    id = id,
    vehicleId = vehicleId,
    tripDateMillis = tripDateMillis,
    startLocation = startLocation,
    destination = destination,
    distanceKm = distanceKm,
    tripType = tripType,
    passengers = passengers,
    mileageUsed = mileageUsed,
    isEstimatedMileage = isEstimatedMileage,
    fuelPriceUsed = fuelPriceUsed,
    requiredFuel = requiredFuel,
    estimatedFuelCost = estimatedFuelCost,
    tollCost = tollCost,
    parkingCost = parkingCost,
    otherExpenses = otherExpenses,
    totalTripCost = totalTripCost,
    costPerPassenger = costPerPassenger,
    notes = notes,
    createdAtMillis = createdAtMillis
)
