package com.indiamileage.tracker.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.indiamileage.tracker.domain.model.ExpenseCategory
import com.indiamileage.tracker.domain.model.ExpenseLog
import com.indiamileage.tracker.domain.model.PaymentMethod

@Entity(
    tableName = "expense_logs",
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
        Index(value = ["dateMillis"]),
        Index(value = ["category"]),
        Index(value = ["linkedFuelLogId"]),
        Index(value = ["linkedServiceLogId"])
    ]
)
data class ExpenseLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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

fun ExpenseLogEntity.toDomain() = ExpenseLog(
    id = id,
    vehicleId = vehicleId,
    dateMillis = dateMillis,
    category = category,
    description = description,
    amount = amount,
    paymentMethod = paymentMethod,
    receiptPath = receiptPath,
    notes = notes,
    linkedFuelLogId = linkedFuelLogId,
    linkedServiceLogId = linkedServiceLogId,
    createdAtMillis = createdAtMillis
)

fun ExpenseLog.toEntity() = ExpenseLogEntity(
    id = id,
    vehicleId = vehicleId,
    dateMillis = dateMillis,
    category = category,
    description = description,
    amount = amount,
    paymentMethod = paymentMethod,
    receiptPath = receiptPath,
    notes = notes,
    linkedFuelLogId = linkedFuelLogId,
    linkedServiceLogId = linkedServiceLogId,
    createdAtMillis = createdAtMillis
)
