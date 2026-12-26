package com.indiamileage.tracker

import com.indiamileage.tracker.car.CarModeDataHelper
import com.indiamileage.tracker.car.ReminderUrgency
import com.indiamileage.tracker.domain.model.FuelType
import com.indiamileage.tracker.domain.model.Reminder
import com.indiamileage.tracker.domain.model.ReminderType
import com.indiamileage.tracker.domain.model.Vehicle
import com.indiamileage.tracker.domain.model.VehicleSummary
import com.indiamileage.tracker.domain.model.VehicleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class CarModeDataHelperTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 12, 26)

    private fun vehicle(id: Long, name: String) = Vehicle(
        id = id,
        name = name,
        registrationNumber = "TN-01-AB-123$id",
        vehicleType = VehicleType.CAR,
        fuelType = FuelType.PETROL,
        openingOdometerKm = 10000.0,
        dateAddedMillis = 0L
    )

    private fun summary(vehicle: Vehicle, currentOdo: Double) = VehicleSummary(
        vehicle = vehicle,
        currentOdometerKm = currentOdo,
        totalDistanceKm = currentOdo - vehicle.openingOdometerKm,
        latestMileage = 18.0,
        overallMileage = 17.5,
        bestMileage = 19.5,
        lowestMileage = 15.0,
        isWaitingForFullTank = false,
        pendingCycleDistanceKm = 0.0,
        pendingCycleFuel = 0.0,
        totalFuelQuantity = 100.0,
        totalFuelCost = 10300.0,
        totalMaintenanceCost = 0.0,
        totalOtherExpenseCost = 0.0,
        totalExpenses = 10300.0,
        fuelCostPerKm = 5.5,
        totalRunningCostPerKm = 5.5,
        lastFuelPrice = 103.0
    )

    private fun millisFor(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun evaluateReminders_sortsByUrgencyAndFiltersVehicle() {
        val v1 = vehicle(1L, "Creta")
        val v2 = vehicle(2L, "Activa")
        val summaries = listOf(summary(v1, 15000.0), summary(v2, 5000.0))

        val reminders = listOf(
            Reminder(
                id = 1L,
                vehicleId = 1L,
                type = ReminderType.INSURANCE_EXPIRY,
                title = "Upcoming Insurance",
                dueDateMillis = millisFor(today.plusDays(40))
            ),
            Reminder(
                id = 2L,
                vehicleId = 1L,
                type = ReminderType.PUC_EXPIRY,
                title = "Overdue PUC",
                dueDateMillis = millisFor(today.minusDays(3))
            ),
            Reminder(
                id = 3L,
                vehicleId = 1L,
                type = ReminderType.SERVICE_DUE_KM,
                title = "15,300 KM Service",
                dueOdometerKm = 15300.0
            ),
            Reminder(
                id = 4L,
                vehicleId = 1L,
                type = ReminderType.CUSTOM,
                title = "Completed task",
                dueDateMillis = millisFor(today.minusDays(10)),
                isCompleted = true
            ),
            Reminder(
                id = 5L,
                vehicleId = 1L,
                type = ReminderType.CUSTOM,
                title = "Disabled task",
                dueDateMillis = millisFor(today.minusDays(5)),
                isEnabled = false
            ),
            Reminder(
                id = 6L,
                vehicleId = 2L,
                type = ReminderType.INSURANCE_EXPIRY,
                title = "Other vehicle reminder",
                dueDateMillis = millisFor(today.minusDays(1))
            )
        )

        val result = CarModeDataHelper.evaluateReminders(
            reminders = reminders,
            summaries = summaries,
            targetVehicleId = 1L,
            leadDays = 7,
            leadKm = 500,
            today = today,
            zoneId = zone
        )

        assertEquals(3, result.size)
        assertEquals("Overdue PUC", result[0].reminder.title)
        assertEquals(ReminderUrgency.OVERDUE, result[0].urgency)
        assertTrue(result[0].statusText.contains("Overdue by 3d"))

        assertEquals("15,300 KM Service", result[1].reminder.title)
        assertEquals(ReminderUrgency.DUE_SOON, result[1].urgency)
        assertTrue(result[1].statusText.contains("300 KM"))

        assertEquals("Upcoming Insurance", result[2].reminder.title)
        assertEquals(ReminderUrgency.UPCOMING, result[2].urgency)
    }

    @Test
    fun evaluateReminders_kmOverdueTakesPriorityOverFutureDate() {
        val v1 = vehicle(1L, "Nexon")
        val summaries = listOf(summary(v1, 20500.0))
        val reminders = listOf(
            Reminder(
                id = 10L,
                vehicleId = 1L,
                type = ReminderType.SERVICE_DUE_KM,
                title = "20,000 KM Service",
                dueDateMillis = millisFor(today.plusDays(30)),
                dueOdometerKm = 20000.0
            )
        )

        val result = CarModeDataHelper.evaluateReminders(
            reminders = reminders,
            summaries = summaries,
            targetVehicleId = 1L,
            leadDays = 7,
            leadKm = 500,
            today = today,
            zoneId = zone
        )

        assertEquals(1, result.size)
        assertEquals(ReminderUrgency.OVERDUE, result[0].urgency)
        assertTrue(result[0].statusText.contains("overdue"))
    }
}
