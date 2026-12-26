package com.indiamileage.tracker.car

import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.lifecycle.lifecycleScope
import com.indiamileage.tracker.domain.mileage.FuelAmountCalculator
import com.indiamileage.tracker.domain.mileage.FuelCalculationOutcome
import com.indiamileage.tracker.domain.model.FuelInputMode
import com.indiamileage.tracker.domain.model.Vehicle
import com.indiamileage.tracker.utils.Formatters
import kotlinx.coroutines.launch

class CarQuickFuelScreen(
    carContext: CarContext,
    private val dataHelper: CarModeDataHelper,
    private val vehicle: Vehicle,
    private val currentOdometerKm: Double,
    private val initialPricePerUnit: Double
) : Screen(carContext) {

    private var selectedAmount: Double = 500.0
    private var isFullTank: Boolean = false
    private var isSaving: Boolean = false

    private val presetAmounts = listOf(200.0, 500.0, 1000.0, 2000.0)

    private fun previewQuantity(amount: Double): String {
        val outcome = FuelAmountCalculator.calculateFromAmount(initialPricePerUnit, amount)
        return if (outcome is FuelCalculationOutcome.Success) {
            Formatters.formatQuantity(outcome.result.quantity, vehicle.fuelType.quantityUnit, showTrailingZeros = true)
        } else "—"
    }

    private fun saveFuel(amount: Double) {
        if (isSaving) return
        isSaving = true
        invalidate()
        lifecycleScope.launch {
            val outcome = dataHelper.saveQuickFuel(
                vehicleId = vehicle.id,
                odometerKm = currentOdometerKm,
                pricePerUnit = initialPricePerUnit,
                manualValue = amount,
                inputMode = FuelInputMode.ENTER_AMOUNT,
                isFullTank = isFullTank
            )
            when (outcome) {
                is QuickSaveOutcome.Success -> {
                    CarToast.makeText(carContext, outcome.message, CarToast.LENGTH_SHORT).show()
                    screenManager.pop()
                }
                is QuickSaveOutcome.Error -> {
                    isSaving = false
                    CarToast.makeText(carContext, outcome.message, CarToast.LENGTH_LONG).show()
                    invalidate()
                }
            }
        }
    }

    override fun onGetTemplate(): Template {
        val unit = vehicle.fuelType.quantityUnit
        val priceText = "₹${Formatters.toPlainDecimalString(initialPricePerUnit, 2)}/$unit"
        val listBuilder = ItemList.Builder()

        // 1. Toggle Full Tank
        listBuilder.addItem(
            Row.Builder()
                .setTitle(if (isFullTank) "Full Tank: ON (Tap to toggle)" else "Full Tank: OFF (Tap to toggle)")
                .addText("Odo: ${Formatters.formatDistance(currentOdometerKm)} • Rate: $priceText")
                .setOnClickListener {
                    isFullTank = !isFullTank
                    invalidate()
                }
                .build()
        )

        // 2-5. Preset amounts
        presetAmounts.forEach { amount ->
            val marker = if (selectedAmount == amount) "✓ " else ""
            listBuilder.addItem(
                Row.Builder()
                    .setTitle("${marker}Log ${Formatters.formatCurrency(amount)}")
                    .addText("≈ ${previewQuantity(amount)} at $priceText")
                    .setOnClickListener {
                        selectedAmount = amount
                        saveFuel(amount)
                    }
                    .build()
            )
        }

        // 6. Save note row
        listBuilder.addItem(
            Row.Builder()
                .setTitle(if (isSaving) "Saving fuel log..." else "Save ${Formatters.formatCurrency(selectedAmount)}")
                .addText(if (isFullTank) "Full tank refill • Recalculates mileage" else "Partial refill • Accumulates cycle")
                .setOnClickListener { saveFuel(selectedAmount) }
                .build()
        )

        val actionStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle(if (isFullTank) "Full ✓" else "Partial")
                    .setOnClickListener {
                        isFullTank = !isFullTank
                        invalidate()
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("Save")
                    .setOnClickListener { saveFuel(selectedAmount) }
                    .build()
            )
            .build()

        return ListTemplate.Builder()
            .setTitle("Quick Fuel • ${vehicle.name}")
            .setHeaderAction(Action.BACK)
            .setActionStrip(actionStrip)
            .setSingleList(listBuilder.build())
            .build()
    }
}
