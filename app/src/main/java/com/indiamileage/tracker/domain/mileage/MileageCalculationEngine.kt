package com.indiamileage.tracker.domain.mileage

import com.indiamileage.tracker.domain.model.FuelLog
import com.indiamileage.tracker.domain.model.MileageCycle
import com.indiamileage.tracker.domain.model.MileageCycleStatus

data class MileageSummary(
    val vehicleId: Long,
    val cycles: List<MileageCycle>,
    val completedCycles: List<MileageCycle>,
    val activeIncompleteCycle: MileageCycle?,
    val latestMileage: Double?,
    val overallMileage: Double?,
    val bestMileage: Double?,
    val lowestMileage: Double?,
    val totalCompletedDistanceKm: Double,
    val totalCompletedFuel: Double
)

/**
 * Pure Kotlin Full-Tank-to-Full-Tank Actual Mileage Calculation Engine.
 *
 * Rules:
 * 1. Logs are isolated per vehicle and ordered chronologically by odometer ASC, dateTime ASC, id ASC.
 * 2. First full-tank entry establishes the baseline. Baseline fuel quantity is EXCLUDED.
 * 3. Subsequent partial refill quantities accumulate (must be > 0).
 * 4. Next full-tank refill closes the cycle; its fuel quantity IS included.
 * 5. Distance = endOdometer - startOdometer. Actual Mileage = distance / accumulatedFuel.
 * 6. After closing a cycle, the closing full-tank entry becomes the new baseline.
 * 7. Overall mileage = weighted average (total completed distance / total completed fuel).
 *    NEVER average individual mileage figures.
 * 8. If no closing full tank exists, expose WAITING_FOR_NEXT_FULL_TANK with accumulated fuel and distance.
 */
object MileageCalculationEngine {

    fun calculateForVehicle(vehicleId: Long, logs: List<FuelLog>): MileageSummary {
        val vehicleLogs = logs
            .filter { it.vehicleId == vehicleId }
            .sortedWith(
                compareBy<FuelLog> { it.odometerKm }
                    .thenBy { it.dateTimeMillis }
                    .thenBy { it.id }
            )

        val cycles = mutableListOf<MileageCycle>()
        var baseline: FuelLog? = null
        var accumulatedFuel = 0.0
        var accumulatedRefillCount = 0
        var lastKnownOdometer = 0.0
        var invalidFuelEncounteredInCycle = false
        var invalidFuelReason: String? = null

        for (log in vehicleLogs) {
            if (baseline == null) {
                if (log.isFullTank) {
                    baseline = log
                    accumulatedFuel = 0.0
                    accumulatedRefillCount = 0
                    lastKnownOdometer = log.odometerKm
                    invalidFuelEncounteredInCycle = false
                    invalidFuelReason = null
                }
                // Partial refills before the very first full tank cannot form a baseline.
                continue
            }

            if (log.quantity <= 0.0 || !log.quantity.isFinite()) {
                invalidFuelEncounteredInCycle = true
                invalidFuelReason = "Zero or invalid fuel quantity found at ${log.odometerKm} KM."
            } else {
                accumulatedFuel += log.quantity
            }
            accumulatedRefillCount += 1

            if (log.odometerKm > lastKnownOdometer) {
                lastKnownOdometer = log.odometerKm
            }

            if (log.isFullTank) {
                val distance = log.odometerKm - baseline.odometerKm
                val isValid = !invalidFuelEncounteredInCycle && distance > 0.0 && accumulatedFuel > 0.0
                val errorReason = when {
                    invalidFuelEncounteredInCycle -> invalidFuelReason
                    distance <= 0.0 -> "Odometer did not advance between full-tank refills."
                    accumulatedFuel <= 0.0 -> "Total fuel consumed must be greater than zero."
                    else -> null
                }
                val mileage = if (isValid) distance / accumulatedFuel else null

                cycles.add(
                    MileageCycle(
                        vehicleId = vehicleId,
                        startFuelLogId = baseline.id,
                        endFuelLogId = log.id,
                        startDateMillis = baseline.dateTimeMillis,
                        endDateMillis = log.dateTimeMillis,
                        startOdometerKm = baseline.odometerKm,
                        endOdometerKm = log.odometerKm,
                        distanceKm = distance.coerceAtLeast(0.0),
                        fuelConsumed = accumulatedFuel.coerceAtLeast(0.0),
                        actualMileage = mileage,
                        refillCount = accumulatedRefillCount,
                        status = if (isValid) MileageCycleStatus.COMPLETED else MileageCycleStatus.INVALID,
                        errorReason = errorReason
                    )
                )

                // Reset cycle with current full tank as the new baseline (excluding its fuel from next cycle)
                baseline = log
                accumulatedFuel = 0.0
                accumulatedRefillCount = 0
                lastKnownOdometer = log.odometerKm
                invalidFuelEncounteredInCycle = false
                invalidFuelReason = null
            }
        }

        // Open/incomplete cycle after the latest baseline full tank
        if (baseline != null) {
            val openDistance = (lastKnownOdometer - baseline.odometerKm).coerceAtLeast(0.0)
            cycles.add(
                MileageCycle(
                    vehicleId = vehicleId,
                    startFuelLogId = baseline.id,
                    endFuelLogId = null,
                    startDateMillis = baseline.dateTimeMillis,
                    endDateMillis = null,
                    startOdometerKm = baseline.odometerKm,
                    endOdometerKm = null,
                    distanceKm = openDistance,
                    fuelConsumed = accumulatedFuel.coerceAtLeast(0.0),
                    actualMileage = null,
                    refillCount = accumulatedRefillCount,
                    status = MileageCycleStatus.WAITING_FOR_NEXT_FULL_TANK,
                    errorReason = null
                )
            )
        }

        return summarize(vehicleId, cycles)
    }

    fun summarize(vehicleId: Long, cycles: List<MileageCycle>): MileageSummary {
        val vehicleCycles = cycles.filter { it.vehicleId == vehicleId }
            .sortedWith(compareBy<MileageCycle> { it.startOdometerKm }.thenBy { it.startDateMillis })

        val completed = vehicleCycles.filter {
            it.status == MileageCycleStatus.COMPLETED &&
                it.actualMileage != null &&
                it.actualMileage.isFinite() &&
                it.distanceKm > 0.0 &&
                it.fuelConsumed > 0.0
        }

        val activeIncomplete = vehicleCycles.lastOrNull {
            it.status == MileageCycleStatus.WAITING_FOR_NEXT_FULL_TANK
        }

        val totalCompletedDistance = completed.sumOf { it.distanceKm }
        val totalCompletedFuel = completed.sumOf { it.fuelConsumed }

        // Weighted average: Total Completed Cycle Distance / Total Completed Cycle Fuel
        val overallMileage = if (totalCompletedFuel > 0.0 && totalCompletedDistance > 0.0) {
            totalCompletedDistance / totalCompletedFuel
        } else {
            null
        }

        val latestMileage = completed.lastOrNull()?.actualMileage
        val bestMileage = completed.maxOfOrNull { it.actualMileage!! }
        val lowestMileage = completed.minOfOrNull { it.actualMileage!! }

        return MileageSummary(
            vehicleId = vehicleId,
            cycles = vehicleCycles,
            completedCycles = completed,
            activeIncompleteCycle = activeIncomplete,
            latestMileage = latestMileage,
            overallMileage = overallMileage,
            bestMileage = bestMileage,
            lowestMileage = lowestMileage,
            totalCompletedDistanceKm = totalCompletedDistance,
            totalCompletedFuel = totalCompletedFuel
        )
    }

    /**
     * Validates a candidate fuel log entry before persisting.
     */
    fun validateFuelLog(
        quantity: Double,
        totalAmount: Double,
        pricePerUnit: Double,
        odometerKm: Double,
        openingOdometerKm: Double
    ): String? {
        if (!odometerKm.isFinite() || odometerKm < 0.0) return "Odometer reading cannot be negative."
        if (odometerKm < openingOdometerKm) {
            return "Odometer reading cannot be less than opening odometer (${openingOdometerKm.toInt()} KM)."
        }
        if (!pricePerUnit.isFinite() || pricePerUnit <= 0.0) return "Fuel price must be greater than zero."
        if (!quantity.isFinite() || quantity <= 0.0) return "Fuel quantity must be greater than zero."
        if (!totalAmount.isFinite() || totalAmount <= 0.0) return "Total amount must be greater than zero."
        return null
    }
}
