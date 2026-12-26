package com.indiamileage.tracker.car

import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.lifecycleScope
import com.indiamileage.tracker.R
import com.indiamileage.tracker.domain.model.VehicleSummary
import com.indiamileage.tracker.utils.Formatters
import kotlinx.coroutines.launch

class CarVehiclePickerScreen(
    carContext: CarContext,
    private val dataHelper: CarModeDataHelper,
    private val summaries: List<VehicleSummary>,
    private val activeVehicleId: Long
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val listBuilder = ItemList.Builder()
        // Respect Android Auto distraction limit of 6 rows
        summaries.take(6).forEach { summary ->
            val v = summary.vehicle
            val isActive = v.id == activeVehicleId
            val mileage = Formatters.formatMileage(summary.overallMileage, v.fuelType.mileageUnit)
            val title = if (isActive) "✓ ${v.name}" else v.name
            val tint = if (isActive) CarColor.PRIMARY else CarColor.DEFAULT
            listBuilder.addItem(
                Row.Builder()
                    .setTitle(title)
                    .addText("${v.registrationNumber} • ${v.fuelType.displayName}")
                    .addText("Odo: ${Formatters.formatDistance(summary.currentOdometerKm)} • Avg: $mileage")
                    .setImage(
                        CarIcon.Builder(IconCompat.createWithResource(carContext, R.drawable.ic_car_vehicle))
                            .setTint(tint)
                            .build()
                    )
                    .setOnClickListener {
                        lifecycleScope.launch {
                            dataHelper.selectVehicle(v.id)
                            CarToast.makeText(carContext, "Switched to ${v.name}", CarToast.LENGTH_SHORT).show()
                            screenManager.pop()
                        }
                    }
                    .build()
            )
        }

        return ListTemplate.Builder()
            .setTitle("Select Vehicle")
            .setHeaderAction(Action.BACK)
            .setSingleList(listBuilder.build())
            .build()
    }
}
