package com.indiamileage.tracker.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.indiamileage.tracker.domain.model.Reminder
import com.indiamileage.tracker.domain.model.ReminderType

@Entity(
    tableName = "reminders",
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
        Index(value = ["dueDateMillis"]),
        Index(value = ["isCompleted", "isEnabled"])
    ]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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

fun ReminderEntity.toDomain() = Reminder(
    id = id,
    vehicleId = vehicleId,
    type = type,
    title = title,
    description = description,
    dueDateMillis = dueDateMillis,
    dueOdometerKm = dueOdometerKm,
    isCompleted = isCompleted,
    isEnabled = isEnabled,
    lastNotifiedMillis = lastNotifiedMillis,
    createdAtMillis = createdAtMillis
)

fun Reminder.toEntity() = ReminderEntity(
    id = id,
    vehicleId = vehicleId,
    type = type,
    title = title,
    description = description,
    dueDateMillis = dueDateMillis,
    dueOdometerKm = dueOdometerKm,
    isCompleted = isCompleted,
    isEnabled = isEnabled,
    lastNotifiedMillis = lastNotifiedMillis,
    createdAtMillis = createdAtMillis
)
