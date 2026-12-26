package com.indiamileage.tracker.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.indiamileage.tracker.domain.model.FuelInputMode
import com.indiamileage.tracker.domain.model.FuelLog
import com.indiamileage.tracker.domain.model.PaymentMethod

@Entity(
    tableName = "fuel_logs",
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
        Index(value = ["vehicleId", "odometerKm"]),
        Index(value = ["dateTimeMillis"])
    ]
)
data class FuelLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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

fun FuelLogEntity.toDomain() = FuelLog(
    id = id,
    vehicleId = vehicleId,
    dateTimeMillis = dateTimeMillis,
    odometerKm = odometerKm,
    pricePerUnit = pricePerUnit,
    quantity = quantity,
    totalAmount = totalAmount,
    isFullTank = isFullTank,
    inputMode = inputMode,
    stationName = stationName,
    fuelBrand = fuelBrand,
    paymentMethod = paymentMethod,
    receiptPath = receiptPath,
    notes = notes,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun FuelLog.toEntity() = FuelLogEntity(
    id = id,
    vehicleId = vehicleId,
    dateTimeMillis = dateTimeMillis,
    odometerKm = odometerKm,
    pricePerUnit = pricePerUnit,
    quantity = quantity,
    totalAmount = totalAmount,
    isFullTank = isFullTank,
    inputMode = inputMode,
    stationName = stationName,
    fuelBrand = fuelBrand,
    paymentMethod = paymentMethod,
    receiptPath = receiptPath,
    notes = notes,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)
