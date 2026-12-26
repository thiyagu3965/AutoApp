package com.indiamileage.tracker.domain.mileage

import com.indiamileage.tracker.domain.model.TripType
import java.math.BigDecimal
import java.math.RoundingMode

data class TripCostEstimate(
    val effectiveDistanceKm: Double,
    val requiredFuel: Double,
    val fuelCost: Double,
    val totalTripCost: Double,
    val costPerPassenger: Double
)

sealed interface TripCalculationOutcome {
    data class Success(val estimate: TripCostEstimate) : TripCalculationOutcome
    data class Error(val message: String) : TripCalculationOutcome
}

object TripCostCalculator {
    fun calculate(
        oneWayDistanceKm: Double,
        tripType: TripType,
        mileage: Double,
        fuelPricePerUnit: Double,
        passengers: Int,
        tollCost: Double = 0.0,
        parkingCost: Double = 0.0,
        otherExpenses: Double = 0.0
    ): TripCalculationOutcome {
        if (!oneWayDistanceKm.isFinite() || oneWayDistanceKm <= 0.0) {
            return TripCalculationOutcome.Error("Trip distance must be greater than zero.")
        }
        if (!mileage.isFinite() || mileage <= 0.0) {
            return TripCalculationOutcome.Error("Mileage must be greater than zero.")
        }
        if (!fuelPricePerUnit.isFinite() || fuelPricePerUnit <= 0.0) {
            return TripCalculationOutcome.Error("Fuel price must be greater than zero.")
        }
        if (passengers < 1) {
            return TripCalculationOutcome.Error("Passenger count must be at least 1.")
        }
        if (tollCost < 0.0 || parkingCost < 0.0 || otherExpenses < 0.0) {
            return TripCalculationOutcome.Error("Trip expenses cannot be negative.")
        }

        val effectiveDistance = if (tripType == TripType.ROUND_TRIP) oneWayDistanceKm * 2.0 else oneWayDistanceKm
        val distBd = BigDecimal.valueOf(effectiveDistance)
        val mileageBd = BigDecimal.valueOf(mileage)
        val priceBd = BigDecimal.valueOf(fuelPricePerUnit)

        val requiredFuelBd = distBd.divide(mileageBd, 6, RoundingMode.HALF_UP)
        val fuelCostBd = requiredFuelBd.multiply(priceBd).setScale(2, RoundingMode.HALF_UP)
        val extrasBd = BigDecimal.valueOf(tollCost) + BigDecimal.valueOf(parkingCost) + BigDecimal.valueOf(otherExpenses)
        val totalCostBd = fuelCostBd.add(extrasBd).setScale(2, RoundingMode.HALF_UP)
        val perPassengerBd = totalCostBd.divide(BigDecimal.valueOf(passengers.toLong()), 2, RoundingMode.HALF_UP)

        return TripCalculationOutcome.Success(
            TripCostEstimate(
                effectiveDistanceKm = effectiveDistance,
                requiredFuel = requiredFuelBd.toDouble(),
                fuelCost = fuelCostBd.toDouble(),
                totalTripCost = totalCostBd.toDouble(),
                costPerPassenger = perPassengerBd.toDouble()
            )
        )
    }
}
