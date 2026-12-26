package com.indiamileage.tracker.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.indiamileage.tracker.domain.model.OdometerLog

@Entity(
    tableName = "odometer_logs",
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
        Index(value = ["dateTimeMillis"])
    ]
)
data class OdometerLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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

fun OdometerLogEntity.toDomain() = OdometerLog(
    id = id,
    vehicleId = vehicleId,
    dateTimeMillis = dateTimeMillis,
    odometerKm = odometerKm,
    previousOdometerKm = previousOdometerKm,
    distanceSincePreviousKm = distanceSincePreviousKm,
    isCorrection = isCorrection,
    photoPath = photoPath,
    notes = notes,
    createdAtMillis = createdAtMillis
)

fun OdometerLog.toEntity() = OdometerLogEntity(
    id = id,
    vehicleId = vehicleId,
    dateTimeMillis = dateTimeMillis,
    odometerKm = odometerKm,
    previousOdometerKm = previousOdometerKm,
    distanceSincePreviousKm = distanceSincePreviousKm,
    isCorrection = isCorrection,
    photoPath = photoPath,
    notes = notes,
    createdAtMillis = createdAtMillis
)
