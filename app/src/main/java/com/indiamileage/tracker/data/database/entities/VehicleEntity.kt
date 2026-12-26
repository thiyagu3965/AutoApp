package com.indiamileage.tracker.data.database.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.indiamileage.tracker.domain.model.FuelType
import com.indiamileage.tracker.domain.model.Vehicle
import com.indiamileage.tracker.domain.model.VehicleType

@Entity(
    tableName = "vehicles",
    indices = [
        Index(value = ["registrationNumber"], unique = false),
        Index(value = ["isActive"])
    ]
)
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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

fun VehicleEntity.toDomain() = Vehicle(
    id = id,
    name = name,
    registrationNumber = registrationNumber,
    vehicleType = vehicleType,
    fuelType = fuelType,
    openingOdometerKm = openingOdometerKm,
    dateAddedMillis = dateAddedMillis,
    manufacturer = manufacturer,
    model = model,
    variant = variant,
    manufacturingYear = manufacturingYear,
    purchaseDateMillis = purchaseDateMillis,
    purchasePrice = purchasePrice,
    tankCapacity = tankCapacity,
    photoPath = photoPath,
    insuranceExpiryMillis = insuranceExpiryMillis,
    pucExpiryMillis = pucExpiryMillis,
    notes = notes,
    isActive = isActive,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun Vehicle.toEntity() = VehicleEntity(
    id = id,
    name = name,
    registrationNumber = registrationNumber,
    vehicleType = vehicleType,
    fuelType = fuelType,
    openingOdometerKm = openingOdometerKm,
    dateAddedMillis = dateAddedMillis,
    manufacturer = manufacturer,
    model = model,
    variant = variant,
    manufacturingYear = manufacturingYear,
    purchaseDateMillis = purchaseDateMillis,
    purchasePrice = purchasePrice,
    tankCapacity = tankCapacity,
    photoPath = photoPath,
    insuranceExpiryMillis = insuranceExpiryMillis,
    pucExpiryMillis = pucExpiryMillis,
    notes = notes,
    isActive = isActive,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)
