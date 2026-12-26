package com.indiamileage.tracker.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.indiamileage.tracker.domain.model.MileageCycle
import com.indiamileage.tracker.domain.model.MileageCycleStatus

@Entity(
    tableName = "mileage_cycles",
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
        Index(value = ["vehicleId", "status"]),
        Index(value = ["startFuelLogId"])
    ]
)
data class MileageCycleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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

fun MileageCycleEntity.toDomain() = MileageCycle(
    id = id,
    vehicleId = vehicleId,
    startFuelLogId = startFuelLogId,
    endFuelLogId = endFuelLogId,
    startDateMillis = startDateMillis,
    endDateMillis = endDateMillis,
    startOdometerKm = startOdometerKm,
    endOdometerKm = endOdometerKm,
    distanceKm = distanceKm,
    fuelConsumed = fuelConsumed,
    actualMileage = actualMileage,
    refillCount = refillCount,
    status = status,
    errorReason = errorReason
)

fun MileageCycle.toEntity() = MileageCycleEntity(
    id = id,
    vehicleId = vehicleId,
    startFuelLogId = startFuelLogId,
    endFuelLogId = endFuelLogId,
    startDateMillis = startDateMillis,
    endDateMillis = endDateMillis,
    startOdometerKm = startOdometerKm,
    endOdometerKm = endOdometerKm,
    distanceKm = distanceKm,
    fuelConsumed = fuelConsumed,
    actualMileage = actualMileage,
    refillCount = refillCount,
    status = status,
    errorReason = errorReason
)
