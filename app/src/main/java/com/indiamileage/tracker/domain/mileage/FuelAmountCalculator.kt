package com.indiamileage.tracker.domain.mileage

import com.indiamileage.tracker.domain.model.FuelInputMode
import java.math.BigDecimal
import java.math.RoundingMode

data class FuelCalculationResult(
    val pricePerUnit: Double,
    val quantity: Double,
    val totalAmount: Double,
    val inputMode: FuelInputMode
)

sealed interface FuelCalculationOutcome {
    data class Success(val result: FuelCalculationResult) : FuelCalculationOutcome
    data class Error(val message: String) : FuelCalculationOutcome
}

/**
 * Pure Kotlin fuel amount <-> quantity calculator using BigDecimal for full internal precision.
 *
 * Rules:
 * - Store full precision internally (scale 6 for derived values).
 * - Display litres up to 3 decimal places, currency up to 2 decimal places.
 * - Reject zero or negative values.
 * - Never use monetary amount as fuel quantity in mileage calculations.
 */
object FuelAmountCalculator {
    private const val INTERNAL_SCALE = 6

    fun calculateFromAmount(pricePerUnit: Double, totalAmount: Double): FuelCalculationOutcome {
        if (!pricePerUnit.isFinite() || pricePerUnit <= 0.0) {
            return FuelCalculationOutcome.Error("Fuel price must be greater than zero.")
        }
        if (!totalAmount.isFinite() || totalAmount <= 0.0) {
            return FuelCalculationOutcome.Error("Total amount must be greater than zero.")
        }
        val priceBd = BigDecimal.valueOf(pricePerUnit)
        val amountBd = BigDecimal.valueOf(totalAmount)
        val quantityBd = amountBd.divide(priceBd, INTERNAL_SCALE, RoundingMode.HALF_UP)

        return FuelCalculationOutcome.Success(
            FuelCalculationResult(
                pricePerUnit = priceBd.setScale(INTERNAL_SCALE, RoundingMode.HALF_UP).toDouble(),
                quantity = quantityBd.toDouble(),
                totalAmount = amountBd.setScale(INTERNAL_SCALE, RoundingMode.HALF_UP).toDouble(),
                inputMode = FuelInputMode.ENTER_AMOUNT
            )
        )
    }

    fun calculateFromQuantity(pricePerUnit: Double, quantity: Double): FuelCalculationOutcome {
        if (!pricePerUnit.isFinite() || pricePerUnit <= 0.0) {
            return FuelCalculationOutcome.Error("Fuel price must be greater than zero.")
        }
        if (!quantity.isFinite() || quantity <= 0.0) {
            return FuelCalculationOutcome.Error("Fuel quantity must be greater than zero.")
        }
        val priceBd = BigDecimal.valueOf(pricePerUnit)
        val quantityBd = BigDecimal.valueOf(quantity)
        val amountBd = quantityBd.multiply(priceBd).setScale(INTERNAL_SCALE, RoundingMode.HALF_UP)

        return FuelCalculationOutcome.Success(
            FuelCalculationResult(
                pricePerUnit = priceBd.setScale(INTERNAL_SCALE, RoundingMode.HALF_UP).toDouble(),
                quantity = quantityBd.setScale(INTERNAL_SCALE, RoundingMode.HALF_UP).toDouble(),
                totalAmount = amountBd.toDouble(),
                inputMode = FuelInputMode.ENTER_LITRES
            )
        )
    }

    /**
     * Unified entry point matching the active input mode.
     * Ensures the manually edited field is never overwritten and only the derived value updates.
     */
    fun calculate(
        mode: FuelInputMode,
        pricePerUnitText: String,
        manualInputText: String
    ): FuelCalculationOutcome {
        val price = pricePerUnitText.trim().toDoubleOrNull()
            ?: return FuelCalculationOutcome.Error("Enter a valid fuel price.")
        val manual = manualInputText.trim().toDoubleOrNull()
            ?: return FuelCalculationOutcome.Error(
                if (mode == FuelInputMode.ENTER_AMOUNT) "Enter a valid amount." else "Enter a valid quantity."
            )

        return when (mode) {
            FuelInputMode.ENTER_AMOUNT -> calculateFromAmount(price, manual)
            FuelInputMode.ENTER_LITRES -> calculateFromQuantity(price, manual)
        }
    }

    fun formatDisplayQuantity(quantity: Double): String {
        if (!quantity.isFinite()) return "0.000"
        return BigDecimal.valueOf(quantity).setScale(3, RoundingMode.HALF_UP).toPlainString()
    }

    fun formatDisplayAmount(amount: Double): String {
        if (!amount.isFinite()) return "0.00"
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP).toPlainString()
    }
}
