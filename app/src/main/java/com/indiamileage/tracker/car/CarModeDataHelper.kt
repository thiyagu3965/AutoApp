package com.indiamileage.tracker.car

import com.indiamileage.tracker.data.local.PreferencesManager
import com.indiamileage.tracker.domain.mileage.FuelAmountCalculator
import com.indiamileage.tracker.domain.mileage.FuelCalculationOutcome
import com.indiamileage.tracker.domain.model.FuelInputMode
import com.indiamileage.tracker.domain.model.FuelLog
import com.indiamileage.tracker.domain.model.OdometerLog
import com.indiamileage.tracker.domain.model.PaymentMethod
import com.indiamileage.tracker.domain.model.Reminder
import com.indiamileage.tracker.domain.model.Vehicle
import com.indiamileage.tracker.domain.model.VehicleSummary
import com.indiamileage.tracker.domain.repository.ExpenseRepository
import com.indiamileage.tracker.domain.repository.FuelRepository
import com.indiamileage.tracker.domain.repository.OdometerRepository
import com.indiamileage.tracker.domain.repository.ReminderRepository
import com.indiamileage.tracker.domain.repository.ServiceRepository
import com.indiamileage.tracker.domain.repository.VehicleRepository
import com.indiamileage.tracker.domain.usecase.AnalyticsUseCase
import com.indiamileage.tracker.utils.Formatters
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

enum class ReminderUrgency(val priority: Int) {
    OVERDUE(0),
    DUE_SOON(1),
    UPCOMING(2)
}

data class CarReminderStatus(
    val reminder: Reminder,
    val vehicleName: String,
    val statusText: String,
    val urgency: ReminderUrgency
)

data class CarModeSnapshot(
    val vehicles: List<Vehicle>,
    val summaries: List<VehicleSummary>,
    val activeSummary: VehicleSummary?,
    val monthlyDistanceKm: Double,
    val monthlyFuelCost: Double,
    val reminders: List<CarReminderStatus>
)

sealed interface QuickSaveOutcome {
    data class Success(val message: String) : QuickSaveOutcome
    data class Error(val message: String) : QuickSaveOutcome
}

@Singleton
class CarModeDataHelper @Inject constructor(
    private val vehicleRepository: VehicleRepository,
    private val fuelRepository: FuelRepository,
    private val odometerRepository: OdometerRepository,
    private val serviceRepository: ServiceRepository,
    private val expenseRepository: ExpenseRepository,
    private val reminderRepository: ReminderRepository,
    private val preferencesManager: PreferencesManager,
    private val analyticsUseCase: AnalyticsUseCase
) {
    suspend fun loadSnapshot(): CarModeSnapshot {
        val vehicles = vehicleRepository.observeAll().first()
        val prefs = preferencesManager.preferencesFlow.first()
        val fuelLogs = fuelRepository.observeAll().first()
        val odometerLogs = odometerRepository.observeAll().first()
        val serviceLogs = serviceRepository.observeAll().first()
        val expenseLogs = expenseRepository.observeAll().first()
        val cycles = fuelRepository.observeAllCycles().first()
        val reminders = reminderRepository.observeAll().first()

        val summaries = vehicles.map { vehicle ->
            analyticsUseCase.buildVehicleSummary(
                vehicle = vehicle,
                fuelLogs = fuelLogs,
                odometerLogs = odometerLogs,
                serviceLogs = serviceLogs,
                expenseLogs = expenseLogs,
                mileageCycles = cycles
            )
        }

        val activeSummary = prefs.selectedVehicleId?.let { id ->
            summaries.firstOrNull { it.vehicle.id == id }
        } ?: summaries.firstOrNull()

        val zoneId = ZoneId.systemDefault()
        val currentYm = YearMonth.now(zoneId)
        val monthStart = currentYm.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val monthEnd = currentYm.atEndOfMonth().atTime(23, 59, 59, 999_000_000).atZone(zoneId).toInstant().toEpochMilli()

        val activeVehicleId = activeSummary?.vehicle?.id
        val monthlyFuelCost = if (activeVehicleId != null) {
            fuelLogs.filter { it.vehicleId == activeVehicleId && it.dateTimeMillis in monthStart..monthEnd }
                .sumOf { it.totalAmount }
        } else 0.0

        val monthlyDistance = if (activeSummary != null) {
            val dashboard = analyticsUseCase.buildDashboardStats(
                vehicles = vehicles,
                selectedVehicleId = activeSummary.vehicle.id,
                fuelLogs = fuelLogs,
                odometerLogs = odometerLogs,
                serviceLogs = serviceLogs,
                expenseLogs = expenseLogs,
                tripLogs = emptyList(),
                mileageCycles = cycles,
                reminders = reminders,
                zoneId = zoneId
            )
            dashboard.monthlyDistanceKm
        } else 0.0

        val reminderStatuses = evaluateReminders(
            reminders = reminders,
            summaries = summaries,
            targetVehicleId = activeVehicleId,
            leadDays = prefs.reminderLeadDays,
            leadKm = prefs.reminderKmLead,
            zoneId = zoneId
        )

        return CarModeSnapshot(
            vehicles = vehicles,
            summaries = summaries,
            activeSummary = activeSummary,
            monthlyDistanceKm = monthlyDistance,
            monthlyFuelCost = monthlyFuelCost,
            reminders = reminderStatuses
        )
    }

    suspend fun selectVehicle(vehicleId: Long) {
        preferencesManager.setSelectedVehicleId(vehicleId)
    }

    suspend fun saveQuickOdometer(
        vehicleId: Long,
        newOdometerKm: Double,
        isCorrection: Boolean = false,
        notes: String? = null
    ): QuickSaveOutcome {
        if (!newOdometerKm.isFinite() || newOdometerKm <= 0.0) {
            return QuickSaveOutcome.Error("Enter a valid odometer reading greater than 0.")
        }
        val vehicle = vehicleRepository.getById(vehicleId)
            ?: return QuickSaveOutcome.Error("Selected vehicle not found.")

        val currentMax = listOfNotNull(
            vehicle.openingOdometerKm,
            fuelRepository.getMaxOdometerForVehicle(vehicleId),
            odometerRepository.getMaxOdometerForVehicle(vehicleId)
        ).maxOrNull() ?: vehicle.openingOdometerKm

        if (!isCorrection && newOdometerKm <= currentMax) {
            return QuickSaveOutcome.Error(
                "New reading must be greater than ${Formatters.formatDistance(currentMax)}."
            )
        }

        val distance = (newOdometerKm - currentMax).coerceAtLeast(0.0)
        odometerRepository.save(
            OdometerLog(
                vehicleId = vehicleId,
                dateTimeMillis = System.currentTimeMillis(),
                odometerKm = newOdometerKm,
                previousOdometerKm = currentMax,
                distanceSincePreviousKm = distance,
                isCorrection = isCorrection,
                notes = notes?.takeIf { it.isNotBlank() } ?: "Logged in Car Mode"
            )
        )
        return QuickSaveOutcome.Success(
            "Odometer updated to ${Formatters.formatDistance(newOdometerKm)}"
        )
    }

    suspend fun saveQuickFuel(
        vehicleId: Long,
        odometerKm: Double,
        pricePerUnit: Double,
        manualValue: Double,
        inputMode: FuelInputMode,
        isFullTank: Boolean,
        paymentMethod: PaymentMethod = PaymentMethod.UPI,
        notes: String? = null
    ): QuickSaveOutcome {
        if (!odometerKm.isFinite() || odometerKm <= 0.0) {
            return QuickSaveOutcome.Error("Enter a valid odometer reading.")
        }
        val vehicle = vehicleRepository.getById(vehicleId)
            ?: return QuickSaveOutcome.Error("Selected vehicle not found.")

        val calcOutcome = when (inputMode) {
            FuelInputMode.ENTER_AMOUNT -> FuelAmountCalculator.calculateFromAmount(pricePerUnit, manualValue)
            FuelInputMode.ENTER_LITRES -> FuelAmountCalculator.calculateFromQuantity(pricePerUnit, manualValue)
        }
        val result = when (calcOutcome) {
            is FuelCalculationOutcome.Success -> calcOutcome.result
            is FuelCalculationOutcome.Error -> return QuickSaveOutcome.Error(calcOutcome.message)
        }

        fuelRepository.saveFuelLogAndRecalculate(
            FuelLog(
                vehicleId = vehicleId,
                dateTimeMillis = System.currentTimeMillis(),
                odometerKm = odometerKm,
                pricePerUnit = result.pricePerUnit,
                quantity = result.quantity,
                totalAmount = result.totalAmount,
                isFullTank = isFullTank,
                inputMode = inputMode,
                paymentMethod = paymentMethod,
                notes = notes?.takeIf { it.isNotBlank() } ?: "Logged in Car Mode"
            )
        )

        val unit = vehicle.fuelType.quantityUnit
        return QuickSaveOutcome.Success(
            "Saved ${Formatters.formatQuantity(result.quantity, unit, true)} (${Formatters.formatCurrency(result.totalAmount)})"
        )
    }

    companion object {
        fun evaluateReminders(
            reminders: List<Reminder>,
            summaries: List<VehicleSummary>,
            targetVehicleId: Long?,
            leadDays: Int,
            leadKm: Int,
            today: LocalDate = LocalDate.now(),
            zoneId: ZoneId = ZoneId.systemDefault()
        ): List<CarReminderStatus> {
            val summaryMap = summaries.associateBy { it.vehicle.id }
            return reminders
                .filter { !it.isCompleted && it.isEnabled && (targetVehicleId == null || it.vehicleId == targetVehicleId) }
                .mapNotNull { r ->
                    val summary = summaryMap[r.vehicleId] ?: return@mapNotNull null
                    val currentOdo = summary.currentOdometerKm
                    val dateEval = r.dueDateMillis?.let { dueMillis ->
                        val dueDate = Instant.ofEpochMilli(dueMillis).atZone(zoneId).toLocalDate()
                        val daysLeft = ChronoUnit.DAYS.between(today, dueDate)
                        val urgency = when {
                            daysLeft < 0 -> ReminderUrgency.OVERDUE
                            daysLeft <= leadDays -> ReminderUrgency.DUE_SOON
                            else -> ReminderUrgency.UPCOMING
                        }
                        val label = when {
                            daysLeft < 0 -> "Overdue by ${-daysLeft}d (${Formatters.formatDate(dueMillis, zoneId)})"
                            daysLeft == 0L -> "Due today"
                            else -> "Due in ${daysLeft}d (${Formatters.formatDate(dueMillis, zoneId)})"
                        }
                        urgency to label
                    }

                    val kmEval = r.dueOdometerKm?.let { dueKm ->
                        val kmLeft = dueKm - currentOdo
                        val urgency = when {
                            kmLeft <= 0.0 -> ReminderUrgency.OVERDUE
                            kmLeft <= leadKm -> ReminderUrgency.DUE_SOON
                            else -> ReminderUrgency.UPCOMING
                        }
                        val label = when {
                            kmLeft <= 0.0 -> "Due at ${Formatters.formatDistance(dueKm)} (overdue)"
                            else -> "Due in ${Formatters.formatDistance(kmLeft)} (at ${Formatters.formatDistance(dueKm)})"
                        }
                        urgency to label
                    }

                    val best = listOfNotNull(dateEval, kmEval).minByOrNull { it.first.priority }
                        ?: (ReminderUrgency.UPCOMING to (r.description ?: r.type.displayName))

                    CarReminderStatus(
                        reminder = r,
                        vehicleName = summary.vehicle.name,
                        statusText = best.second,
                        urgency = best.first
                    )
                }
                .sortedWith(
                    compareBy<CarReminderStatus> { it.urgency.priority }
                        .thenBy { it.reminder.dueDateMillis ?: Long.MAX_VALUE }
                        .thenBy { it.reminder.dueOdometerKm ?: Double.MAX_VALUE }
                )
        }
    }
}
