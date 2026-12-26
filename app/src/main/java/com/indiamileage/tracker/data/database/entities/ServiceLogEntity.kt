package com.indiamileage.tracker.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.indiamileage.tracker.domain.model.ServiceCategory
import com.indiamileage.tracker.domain.model.ServiceLog

@Entity(
    tableName = "service_logs",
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
        Index(value = ["serviceDateMillis"])
    ]
)
data class ServiceLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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

fun ServiceLogEntity.toDomain() = ServiceLog(
    id = id,
    vehicleId = vehicleId,
    serviceDateMillis = serviceDateMillis,
    odometerKm = odometerKm,
    serviceCentre = serviceCentre,
    category = category,
    labourCost = labourCost,
    partsCost = partsCost,
    otherCost = otherCost,
    totalCost = totalCost,
    nextServiceDateMillis = nextServiceDateMillis,
    nextServiceKm = nextServiceKm,
    receiptPath = receiptPath,
    notes = notes,
    createdAtMillis = createdAtMillis
)

fun ServiceLog.toEntity() = ServiceLogEntity(
    id = id,
    vehicleId = vehicleId,
    serviceDateMillis = serviceDateMillis,
    odometerKm = odometerKm,
    serviceCentre = serviceCentre,
    category = category,
    labourCost = labourCost,
    partsCost = partsCost,
    otherCost = otherCost,
    totalCost = totalCost,
    nextServiceDateMillis = nextServiceDateMillis,
    nextServiceKm = nextServiceKm,
    receiptPath = receiptPath,
    notes = notes,
    createdAtMillis = createdAtMillis
)
