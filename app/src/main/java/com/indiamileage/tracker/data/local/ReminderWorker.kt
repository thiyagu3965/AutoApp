package com.indiamileage.tracker.data.local

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.indiamileage.tracker.MainActivity
import com.indiamileage.tracker.R
import com.indiamileage.tracker.domain.repository.FuelRepository
import com.indiamileage.tracker.domain.repository.OdometerRepository
import com.indiamileage.tracker.domain.repository.ReminderRepository
import com.indiamileage.tracker.domain.repository.VehicleRepository
import com.indiamileage.tracker.utils.Formatters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val reminderRepository: ReminderRepository,
    private val vehicleRepository: VehicleRepository,
    private val fuelRepository: FuelRepository,
    private val odometerRepository: OdometerRepository,
    private val preferencesManager: PreferencesManager
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = preferencesManager.preferencesFlow.first()
        if (!prefs.notificationsEnabled) return Result.success()

        ensureChannel(context)
        val activeReminders = reminderRepository.getActiveReminders()
        val vehicles = vehicleRepository.getAll().associateBy { it.id }
        val today = LocalDate.now()
        val now = System.currentTimeMillis()
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val canPost = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true

        if (!canPost) return Result.success()

        val oneDayMillis = TimeUnit.HOURS.toMillis(20)

        for (reminder in activeReminders) {
            val vehicle = vehicles[reminder.vehicleId] ?: continue
            // Avoid spamming the same notification more than once a day
            val lastNotified = reminder.lastNotifiedMillis ?: 0L
            if (now - lastNotified < oneDayMillis) continue

            var message: String? = null

            // Check due date
            reminder.dueDateMillis?.let { dueMillis ->
                val dueDate = Instant.ofEpochMilli(dueMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                val daysLeft = ChronoUnit.DAYS.between(today, dueDate)
                if (daysLeft <= prefs.reminderLeadDays) {
                    message = when {
                        daysLeft < 0 -> "${vehicle.name}: ${reminder.title} is overdue by ${-daysLeft} day(s) (${Formatters.formatDate(dueMillis)})."
                        daysLeft == 0L -> "${vehicle.name}: ${reminder.title} is due today!"
                        else -> "${vehicle.name}: ${reminder.title} is due in $daysLeft day(s) (${Formatters.formatDate(dueMillis)})."
                    }
                }
            }

            // Check due KM
            if (message == null && reminder.dueOdometerKm != null) {
                val maxOdo = listOfNotNull(
                    vehicle.openingOdometerKm,
                    fuelRepository.getMaxOdometerForVehicle(vehicle.id),
                    odometerRepository.getMaxOdometerForVehicle(vehicle.id)
                ).maxOrNull() ?: vehicle.openingOdometerKm
                val kmLeft = reminder.dueOdometerKm - maxOdo
                if (kmLeft <= prefs.reminderKmLead) {
                    message = if (kmLeft <= 0) {
                        "${vehicle.name}: ${reminder.title} due at ${Formatters.formatDistance(reminder.dueOdometerKm)} (current: ${Formatters.formatDistance(maxOdo)})."
                    } else {
                        "${vehicle.name}: ${reminder.title} due in ${Formatters.formatDistance(kmLeft)}."
                    }
                }
            }

            if (message != null) {
                val intent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    reminder.id.toInt(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(reminder.title)
                    .setContentText(message)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build()

                notificationManager.notify(reminder.id.toInt(), notification)
                reminderRepository.markNotified(reminder.id, now)
            }
        }

        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "vehicle_reminders_channel"
        private const val WORK_NAME = "daily_vehicle_reminder_check"

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.reminder_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(12, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
