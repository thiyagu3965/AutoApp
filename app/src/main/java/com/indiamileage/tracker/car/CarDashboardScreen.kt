package com.indiamileage.tracker.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.indiamileage.tracker.R
import com.indiamileage.tracker.utils.Formatters
import kotlinx.coroutines.launch

class CarDashboardScreen(
    carContext: CarContext,
    private val dataHelper: CarModeDataHelper
) : Screen(carContext) {

    private var snapshot: CarModeSnapshot? = null
    private var isLoading = true
    private var errorMessage: String? = null

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                refresh()
            }
        })
    }

    private fun refresh() {
        isLoading = true
        errorMessage = null
        invalidate()
        lifecycleScope.launch {
            runCatching { dataHelper.loadSnapshot() }
                .onSuccess {
                    snapshot = it
                    isLoading = false
                    invalidate()
                }
                .onFailure { e ->
                    errorMessage = e.message ?: "Unable to load vehicle data."
                    isLoading = false
                    invalidate()
                }
        }
    }

    override fun onGetTemplate(): Template {
        if (isLoading && snapshot == null) {
            return ListTemplate.Builder()
                .setTitle("AutoApp")
                .setHeaderAction(Action.APP_ICON)
                .setLoading(true)
                .build()
        }

        val err = errorMessage
        if (err != null && snapshot == null) {
            return MessageTemplate.Builder(err)
                .setTitle("AutoApp")
                .setHeaderAction(Action.APP_ICON)
                .addAction(
                    Action.Builder()
                        .setTitle("Retry")
                        .setOnClickListener { refresh() }
                        .build()
                )
                .build()
        }

        val data = snapshot
        val active = data?.activeSummary
        if (data == null || active == null) {
            return MessageTemplate.Builder(
                "No vehicles found. Open AutoApp on your Oppo Pad Air or phone to add your first vehicle."
            )
                .setTitle("AutoApp")
                .setHeaderAction(Action.APP_ICON)
                .addAction(
                    Action.Builder()
                        .setTitle("Refresh")
                        .setOnClickListener { refresh() }
                        .build()
                )
                .build()
        }

        val vehicle = active.vehicle
        val mileageUnit = vehicle.fuelType.mileageUnit
        val overallText = Formatters.formatMileage(active.overallMileage, mileageUnit)
        val latestText = Formatters.formatMileage(active.latestMileage, mileageUnit)
        val odoText = Formatters.formatDistance(active.currentOdometerKm)
        val costPerKm = Formatters.formatCostPerKm(active.fuelCostPerKm)
        val overdueCount = data.reminders.count { it.urgency == ReminderUrgency.OVERDUE }
        val dueSoonCount = data.reminders.count { it.urgency == ReminderUrgency.DUE_SOON }

        val listBuilder = ItemList.Builder()

        // 1. Live Mileage & Odometer Summary
        val mileageSubtitle = if (active.isWaitingForFullTank) {
            "Latest: $latestText • Waiting for full tank"
        } else {
            "Latest: $latestText • Fuel/KM: $costPerKm"
        }
        listBuilder.addItem(
            Row.Builder()
                .setTitle("$overallText • $odoText")
                .addText("${vehicle.name} (${vehicle.registrationNumber})")
                .addText(mileageSubtitle)
                .setImage(carIcon(R.drawable.ic_car_speed, CarColor.PRIMARY))
                .build()
        )

        // 2. Quick Odometer Update
        listBuilder.addItem(
            Row.Builder()
                .setTitle("Quick Odometer Update")
                .addText("Current: $odoText • Tap to step +10/+25/+50/+100 KM")
                .setImage(carIcon(R.drawable.ic_car_speed, CarColor.DEFAULT))
                .setBrowsable(true)
                .setOnClickListener {
                    screenManager.push(
                        CarQuickOdometerScreen(
                            carContext = carContext,
                            dataHelper = dataHelper,
                            vehicle = vehicle,
                            currentOdometerKm = active.currentOdometerKm
                        )
                    )
                }
                .build()
        )

        // 3. Quick Fuel Log
        val lastPrice = active.lastFuelPrice ?: 100.0
        listBuilder.addItem(
            Row.Builder()
                .setTitle("Quick Fuel Log")
                .addText("Month spend: ${Formatters.formatCurrency(data.monthlyFuelCost)} • Last: ₹${Formatters.toPlainDecimalString(lastPrice, 2)}/${vehicle.fuelType.quantityUnit}")
                .setImage(carIcon(R.drawable.ic_car_fuel, CarColor.SECONDARY))
                .setBrowsable(true)
                .setOnClickListener {
                    screenManager.push(
                        CarQuickFuelScreen(
                            carContext = carContext,
                            dataHelper = dataHelper,
                            vehicle = vehicle,
                            currentOdometerKm = active.currentOdometerKm,
                            initialPricePerUnit = lastPrice
                        )
                    )
                }
                .build()
        )

        // 4. Reminders
        val reminderSummary = when {
            overdueCount > 0 -> "$overdueCount overdue, $dueSoonCount due soon"
            dueSoonCount > 0 -> "$dueSoonCount due soon"
            data.reminders.isNotEmpty() -> "${data.reminders.size} upcoming"
            else -> "All caught up"
        }
        val reminderTint = when {
            overdueCount > 0 -> CarColor.RED
            dueSoonCount > 0 -> CarColor.YELLOW
            else -> CarColor.GREEN
        }
        listBuilder.addItem(
            Row.Builder()
                .setTitle("Reminders")
                .addText(reminderSummary)
                .setImage(carIcon(R.drawable.ic_car_reminder, reminderTint))
                .setBrowsable(true)
                .setOnClickListener {
                    screenManager.push(
                        CarRemindersScreen(
                            carContext = carContext,
                            vehicleName = vehicle.name,
                            reminders = data.reminders
                        )
                    )
                }
                .build()
        )

        // 5. Switch Vehicle (when multiple vehicles exist)
        if (data.vehicles.size > 1) {
            listBuilder.addItem(
                Row.Builder()
                    .setTitle("Switch Vehicle")
                    .addText("Active: ${vehicle.name} (${data.vehicles.size} vehicles)")
                    .setImage(carIcon(R.drawable.ic_car_vehicle, CarColor.DEFAULT))
                    .setBrowsable(true)
                    .setOnClickListener {
                        screenManager.push(
                            CarVehiclePickerScreen(
                                carContext = carContext,
                                dataHelper = dataHelper,
                                summaries = data.summaries,
                                activeVehicleId = vehicle.id
                            )
                        )
                    }
                    .build()
            )
        }

        val actionStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setIcon(carIcon(R.drawable.ic_car_refresh, CarColor.DEFAULT))
                    .setOnClickListener { refresh() }
                    .build()
            )
            .build()

        return ListTemplate.Builder()
            .setTitle("${vehicle.name} • Car Mode")
            .setHeaderAction(Action.APP_ICON)
            .setActionStrip(actionStrip)
            .setSingleList(listBuilder.build())
            .build()
    }

    private fun carIcon(resId: Int, tint: CarColor): CarIcon =
        CarIcon.Builder(IconCompat.createWithResource(carContext, resId))
            .setTint(tint)
            .build()
}
