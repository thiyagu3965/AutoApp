package com.indiamileage.tracker

import com.indiamileage.tracker.domain.mileage.MileageCalculationEngine
import com.indiamileage.tracker.domain.model.FuelLog
import com.indiamileage.tracker.domain.model.MileageCycleStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MileageCalculationEngineTest {

    private fun fuelLog(
        id: Long,
        vehicleId: Long = 1L,
        odometer: Double,
        qty: Double,
        fullTank: Boolean,
        price: Double = 103.50,
        day: Long = id
    ) = FuelLog(
        id = id,
        vehicleId = vehicleId,
        dateTimeMillis = day * 86_400_000L,
        odometerKm = odometer,
        pricePerUnit = price,
        quantity = qty,
        totalAmount = qty * price,
        isFullTank = fullTank
    )

    // 1. First full tank establishes baseline (no completed cycle, baseline fuel excluded)
    @Test
    fun firstFullTank_establishesBaselineOnly() {
        val logs = listOf(fuelLog(1, odometer = 25200.0, qty = 20.0, fullTank = true))
        val summary = MileageCalculationEngine.calculateForVehicle(1L, logs)

        assertTrue(summary.completedCycles.isEmpty())
        assertNull(summary.latestMileage)
        assertNull(summary.overallMileage)
        assertNotNull(summary.activeIncompleteCycle)
        assertEquals(MileageCycleStatus.WAITING_FOR_NEXT_FULL_TANK, summary.activeIncompleteCycle?.status)
        assertEquals(0.0, summary.activeIncompleteCycle?.fuelConsumed ?: -1.0, 0.0001)
    }

    // 2. Second full tank calculates mileage correctly
    @Test
    fun secondFullTank_calculatesMileageExcludingBaseline() {
        val logs = listOf(
            fuelLog(1, odometer = 10000.0, qty = 35.0, fullTank = true),
            fuelLog(2, odometer = 10400.0, qty = 20.0, fullTank = true)
        )
        val summary = MileageCalculationEngine.calculateForVehicle(1L, logs)

        assertEquals(1, summary.completedCycles.size)
        val cycle = summary.completedCycles.first()
        assertEquals(400.0, cycle.distanceKm, 0.0001)
        assertEquals(20.0, cycle.fuelConsumed, 0.0001)
        assertEquals(20.0, cycle.actualMileage!!, 0.0001)
    }

    // 3, 4, 5. Prompt example: multiple partial refills accumulate, final full tank included, baseline excluded
    @Test
    fun promptExample_fullPartialFull_returns20Kmpl() {
        val logs = listOf(
            fuelLog(1, odometer = 25200.0, qty = 20.0, fullTank = true),
            fuelLog(2, odometer = 25450.0, qty = 10.0, fullTank = false),
            fuelLog(3, odometer = 25600.0, qty = 10.0, fullTank = true)
        )
        val summary = MileageCalculationEngine.calculateForVehicle(1L, logs)

        assertEquals(1, summary.completedCycles.size)
        val c = summary.completedCycles[0]
        assertEquals(400.0, c.distanceKm, 0.0001)
        assertEquals(20.0, c.fuelConsumed, 0.0001) // 10 + 10, excludes baseline 20L
        assertEquals(20.0, c.actualMileage!!, 0.0001)
        assertEquals(2, c.refillCount)
    }

    // 6. Incomplete cycle displays no final mileage, tracks distance & accumulated fuel
    @Test
    fun incompleteCycle_hasNoFinalMileageAndTracksPendingValues() {
        val logs = listOf(
            fuelLog(1, odometer = 25200.0, qty = 20.0, fullTank = true),
            fuelLog(2, odometer = 25450.0, qty = 10.0, fullTank = false),
            fuelLog(3, odometer = 25620.0, qty = 5.5, fullTank = false)
        )
        val summary = MileageCalculationEngine.calculateForVehicle(1L, logs)

        assertTrue(summary.completedCycles.isEmpty())
        assertNull(summary.latestMileage)
        assertNull(summary.overallMileage)
        val open = summary.activeIncompleteCycle
        assertNotNull(open)
        assertEquals(MileageCycleStatus.WAITING_FOR_NEXT_FULL_TANK, open!!.status)
        assertEquals(420.0, open.distanceKm, 0.0001)
        assertEquals(15.5, open.fuelConsumed, 0.0001)
        assertNull(open.actualMileage)
    }

    // 7. Weighted average is correct (NOT simple average of cycle mileages)
    @Test
    fun overallMileage_usesWeightedAverageNotSimpleAverage() {
        // Cycle 1: 100 KM / 10 L = 10 KM/L
        // Cycle 2: 900 KM / 30 L = 30 KM/L
        // Simple avg would be 20 KM/L (WRONG). Weighted avg = 1000 / 40 = 25 KM/L (RIGHT).
        val logs = listOf(
            fuelLog(1, odometer = 1000.0, qty = 40.0, fullTank = true),
            fuelLog(2, odometer = 1100.0, qty = 10.0, fullTank = true),
            fuelLog(3, odometer = 2000.0, qty = 30.0, fullTank = true)
        )
        val summary = MileageCalculationEngine.calculateForVehicle(1L, logs)

        assertEquals(2, summary.completedCycles.size)
        assertEquals(25.0, summary.overallMileage!!, 0.0001)
        assertEquals(30.0, summary.bestMileage!!, 0.0001)
        assertEquals(10.0, summary.lowestMileage!!, 0.0001)
        assertEquals(30.0, summary.latestMileage!!, 0.0001)
    }

    // 8. Editing a historical record recalculates mileage
    @Test
    fun editingHistoricalRecord_recalculatesMileage() {
        val original = listOf(
            fuelLog(1, odometer = 25200.0, qty = 20.0, fullTank = true),
            fuelLog(2, odometer = 25450.0, qty = 10.0, fullTank = false),
            fuelLog(3, odometer = 25600.0, qty = 10.0, fullTank = true)
        )
        assertEquals(20.0, MileageCalculationEngine.calculateForVehicle(1L, original).overallMileage!!, 0.0001)

        // Edit partial log qty from 10L to 15L -> total fuel 25L -> 400/25 = 16 KM/L
        val edited = original.map { if (it.id == 2L) it.copy(quantity = 15.0) else it }
        assertEquals(16.0, MileageCalculationEngine.calculateForVehicle(1L, edited).overallMileage!!, 0.0001)
    }

    // 9. Deleting a historical record recalculates mileage
    @Test
    fun deletingHistoricalRecord_recalculatesMileage() {
        val original = listOf(
            fuelLog(1, odometer = 25200.0, qty = 20.0, fullTank = true),
            fuelLog(2, odometer = 25450.0, qty = 10.0, fullTank = false),
            fuelLog(3, odometer = 25600.0, qty = 10.0, fullTank = true)
        )
        val afterDelete = original.filterNot { it.id == 2L }
        // 400 / 10 = 40 KM/L
        assertEquals(40.0, MileageCalculationEngine.calculateForVehicle(1L, afterDelete).overallMileage!!, 0.0001)
    }

    // 10. Adding an earlier record out-of-order recalculates mileage
    @Test
    fun addingEarlierRecord_recalculatesMileageInOdometerOrder() {
        val logs = listOf(
            fuelLog(1, odometer = 25600.0, qty = 10.0, fullTank = true, day = 3),
            fuelLog(2, odometer = 25200.0, qty = 20.0, fullTank = true, day = 1),
            fuelLog(3, odometer = 25450.0, qty = 10.0, fullTank = false, day = 2)
        )
        val summary = MileageCalculationEngine.calculateForVehicle(1L, logs)
        assertEquals(1, summary.completedCycles.size)
        assertEquals(20.0, summary.overallMileage!!, 0.0001)
    }

    // 11. Multiple vehicles remain strictly isolated
    @Test
    fun multipleVehicles_remainIsolated() {
        val logs = listOf(
            fuelLog(1, vehicleId = 1L, odometer = 1000.0, qty = 10.0, fullTank = true),
            fuelLog(2, vehicleId = 1L, odometer = 1500.0, qty = 10.0, fullTank = true), // Bike: 50 KM/L
            fuelLog(3, vehicleId = 2L, odometer = 10000.0, qty = 40.0, fullTank = true),
            fuelLog(4, vehicleId = 2L, odometer = 10450.0, qty = 30.0, fullTank = true) // Car: 15 KM/L
        )
        val v1 = MileageCalculationEngine.calculateForVehicle(1L, logs)
        val v2 = MileageCalculationEngine.calculateForVehicle(2L, logs)

        assertEquals(50.0, v1.overallMileage!!, 0.0001)
        assertEquals(15.0, v2.overallMileage!!, 0.0001)
    }

    // 12. Zero fuel is rejected in validation and flagged invalid in cycle engine
    @Test
    fun zeroFuel_rejectedAndMarkedInvalid() {
        val err = MileageCalculationEngine.validateFuelLog(
            quantity = 0.0, totalAmount = 500.0, pricePerUnit = 100.0, odometerKm = 1000.0, openingOdometerKm = 0.0
        )
        assertNotNull(err)

        val logs = listOf(
            fuelLog(1, odometer = 1000.0, qty = 10.0, fullTank = true),
            fuelLog(2, odometer = 1200.0, qty = 0.0, fullTank = true)
        )
        val summary = MileageCalculationEngine.calculateForVehicle(1L, logs)
        assertTrue(summary.completedCycles.isEmpty())
        assertEquals(MileageCycleStatus.INVALID, summary.cycles.first().status)
    }

    // 13. Invalid odometer values are handled
    @Test
    fun invalidOdometerValues_rejectedAndHandledSafely() {
        val errBelowOpening = MileageCalculationEngine.validateFuelLog(
            quantity = 5.0, totalAmount = 500.0, pricePerUnit = 100.0, odometerKm = 900.0, openingOdometerKm = 1000.0
        )
        assertNotNull(errBelowOpening)

        val errNegative = MileageCalculationEngine.validateFuelLog(
            quantity = 5.0, totalAmount = 500.0, pricePerUnit = 100.0, odometerKm = -5.0, openingOdometerKm = 0.0
        )
        assertNotNull(errNegative)

        // Same odometer between two full tanks -> distance = 0 -> INVALID
        val sameOdo = listOf(
            fuelLog(1, odometer = 1000.0, qty = 10.0, fullTank = true),
            fuelLog(2, odometer = 1000.0, qty = 5.0, fullTank = true)
        )
        val summary = MileageCalculationEngine.calculateForVehicle(1L, sameOdo)
        assertTrue(summary.completedCycles.isEmpty())
        assertEquals(MileageCycleStatus.INVALID, summary.cycles.first().status)
    }

    @Test
    fun partialRefillsBeforeFirstFullTank_doNotCorruptFirstCycle() {
        val logs = listOf(
            fuelLog(1, odometer = 1000.0, qty = 5.0, fullTank = false),
            fuelLog(2, odometer = 1100.0, qty = 10.0, fullTank = true),
            fuelLog(3, odometer = 1300.0, qty = 10.0, fullTank = true)
        )
        val summary = MileageCalculationEngine.calculateForVehicle(1L, logs)
        assertEquals(1, summary.completedCycles.size)
        assertEquals(20.0, summary.overallMileage!!, 0.0001)
    }
}
