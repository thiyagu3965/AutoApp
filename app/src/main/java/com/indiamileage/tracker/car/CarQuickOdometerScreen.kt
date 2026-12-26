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
import com.indiamileage.tracker.domain.model.Vehicle
import com.indiamileage.tracker.utils.Formatters
import kotlinx.coroutines.launch

class CarQuickOdometerScreen(
    carContext: CarContext,
    private val dataHelper: CarModeDataHelper,
    private val vehicle: Vehicle,
    private val currentOdometerKm: Double
) : Screen(carContext) {

    private var stagedOdometerKm: Double = currentOdometerKm
    private var isSaving = false

    private fun adjustBy(deltaKm: Double) {
        if (isSaving) return
        stagedOdometerKm = (stagedOdometerKm + deltaKm).coerceAtLeast(currentOdometerKm)
        invalidate()
    }

    private fun saveReading() {
        if (isSaving) return
        if (stagedOdometerKm <= currentOdometerKm) {
            CarToast.makeText(carContext, "Tap +10 / +25 / +50 / +100 KM first", CarToast.LENGTH_SHORT).show()
            return
        }
        isSaving = true
        invalidate()
        lifecycleScope.launch {
            when (val outcome = dataHelper.saveQuickOdometer(vehicle.id, stagedOdometerKm)) {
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
        val addedKm = (stagedOdometerKm - currentOdometerKm).coerceAtLeast(0.0)
        val listBuilder = ItemList.Builder()
            .addItem(
                Row.Builder()
                    .setTitle("New: ${Formatters.formatDistance(stagedOdometerKm)}")
                    .addText("Previous: ${Formatters.formatDistance(currentOdometerKm)} (+${Formatters.formatDistance(addedKm)})")
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("+10 KM")
                    .addText("Set to ${Formatters.formatDistance(stagedOdometerKm + 10)}")
                    .setOnClickListener { adjustBy(10.0) }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("+25 KM")
                    .addText("Set to ${Formatters.formatDistance(stagedOdometerKm + 25)}")
                    .setOnClickListener { adjustBy(25.0) }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("+50 KM")
                    .addText("Set to ${Formatters.formatDistance(stagedOdometerKm + 50)}")
                    .setOnClickListener { adjustBy(50.0) }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("+100 KM")
                    .addText("Set to ${Formatters.formatDistance(stagedOdometerKm + 100)}")
                    .setOnClickListener { adjustBy(100.0) }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle(if (isSaving) "Saving..." else "Save Odometer Reading")
                    .addText("Saves ${Formatters.formatDistance(stagedOdometerKm)} for ${vehicle.name}")
                    .setOnClickListener { saveReading() }
                    .build()
            )

        val actionStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle("Reset")
                    .setOnClickListener {
                        stagedOdometerKm = currentOdometerKm
                        invalidate()
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("Save")
                    .setOnClickListener { saveReading() }
                    .build()
            )
            .build()

        return ListTemplate.Builder()
            .setTitle("Quick Odometer • ${vehicle.name}")
            .setHeaderAction(Action.BACK)
            .setActionStrip(actionStrip)
            .setSingleList(listBuilder.build())
            .build()
    }
}
