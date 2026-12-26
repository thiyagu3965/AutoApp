package com.indiamileage.tracker

import com.indiamileage.tracker.domain.mileage.FuelAmountCalculator
import com.indiamileage.tracker.domain.mileage.FuelCalculationOutcome
import com.indiamileage.tracker.domain.mileage.TripCalculationOutcome
import com.indiamileage.tracker.domain.mileage.TripCostCalculator
import com.indiamileage.tracker.domain.model.FuelInputMode
import com.indiamileage.tracker.domain.model.TripType
import com.indiamileage.tracker.utils.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelAndTripCalculatorsTest {

    // 14. Amount-to-litres calculation (prompt Example A: ₹500 @ ₹103.50/L -> 4.8309 L, display 4.831)
    @Test
    fun amountToLitres_promptExampleA() {
        val outcome = FuelAmountCalculator.calculateFromAmount(pricePerUnit = 103.50, totalAmount = 500.0)
        assertTrue(outcome is FuelCalculationOutcome.Success)
        val res = (outcome as FuelCalculationOutcome.Success).result

        assertEquals(4.830918, res.quantity, 0.00001)
        assertEquals("4.831", FuelAmountCalculator.formatDisplayQuantity(res.quantity))
        assertEquals("500.00", FuelAmountCalculator.formatDisplayAmount(res.totalAmount))
    }

    // 15. Litres-to-amount calculation (prompt Example B: 5 L @ ₹103.50/L -> ₹517.50)
    @Test
    fun litresToAmount_promptExampleB() {
        val outcome = FuelAmountCalculator.calculateFromQuantity(pricePerUnit = 103.50, quantity = 5.0)
        assertTrue(outcome is FuelCalculationOutcome.Success)
        val res = (outcome as FuelCalculationOutcome.Success).result

        assertEquals(517.50, res.totalAmount, 0.00001)
        assertEquals("517.50", FuelAmountCalculator.formatDisplayAmount(res.totalAmount))
        assertEquals("5.000", FuelAmountCalculator.formatDisplayQuantity(res.quantity))
    }

    // 16. Changing fuel price updates ONLY calculated field
    @Test
    fun changingFuelPrice_recalculatesDerivedFieldOnly() {
        val at100 = FuelAmountCalculator.calculate(FuelInputMode.ENTER_AMOUNT, "100", "500")
            as FuelCalculationOutcome.Success
        assertEquals(5.0, at100.result.quantity, 0.0001)
        assertEquals(500.0, at100.result.totalAmount, 0.0001)

        val at105 = FuelAmountCalculator.calculate(FuelInputMode.ENTER_AMOUNT, "105", "500")
            as FuelCalculationOutcome.Success
        assertEquals(4.761905, at105.result.quantity, 0.0001)
        assertEquals(500.0, at105.result.totalAmount, 0.0001) // manual amount untouched

        val litresModeAt105 = FuelAmountCalculator.calculate(FuelInputMode.ENTER_LITRES, "105", "5")
            as FuelCalculationOutcome.Success
        assertEquals(5.0, litresModeAt105.result.quantity, 0.0001) // manual litres untouched
        assertEquals(525.0, litresModeAt105.result.totalAmount, 0.0001)
    }

    @Test
    fun zeroOrNegativeValues_areRejected() {
        assertTrue(FuelAmountCalculator.calculateFromAmount(0.0, 500.0) is FuelCalculationOutcome.Error)
        assertTrue(FuelAmountCalculator.calculateFromAmount(100.0, 0.0) is FuelCalculationOutcome.Error)
        assertTrue(FuelAmountCalculator.calculateFromAmount(100.0, -50.0) is FuelCalculationOutcome.Error)
        assertTrue(FuelAmountCalculator.calculateFromQuantity(-100.0, 5.0) is FuelCalculationOutcome.Error)
        assertTrue(FuelAmountCalculator.calculateFromQuantity(100.0, 0.0) is FuelCalculationOutcome.Error)
    }

    @Test
    fun tripCostCalculator_roundTripWithPassengersAndExtras() {
        val outcome = TripCostCalculator.calculate(
            oneWayDistanceKm = 150.0,
            tripType = TripType.ROUND_TRIP,
            mileage = 15.0,
            fuelPricePerUnit = 100.0,
            passengers = 4,
            tollCost = 300.0,
            parkingCost = 100.0,
            otherExpenses = 0.0
        )
        assertTrue(outcome is TripCalculationOutcome.Success)
        val est = (outcome as TripCalculationOutcome.Success).estimate
        assertEquals(300.0, est.effectiveDistanceKm, 0.001)
        assertEquals(20.0, est.requiredFuel, 0.001)
        assertEquals(2000.0, est.fuelCost, 0.001)
        assertEquals(2400.0, est.totalTripCost, 0.001)
        assertEquals(600.0, est.costPerPassenger, 0.001)
    }

    @Test
    fun indianFormatters_formatCurrencyQuantityAndDistanceCorrectly() {
        assertEquals("₹517.50", Formatters.formatCurrency(517.50))
        assertEquals("₹1,23,456.78", Formatters.formatCurrency(123456.78))
        assertEquals("4.831 L", Formatters.formatQuantity(4.8309, "L", showTrailingZeros = true))
        assertEquals("25,200 KM", Formatters.formatDistance(25200.0))
        assertEquals("20.0 KM/L", Formatters.formatMileage(20.0, "KM/L"))
    }
}
