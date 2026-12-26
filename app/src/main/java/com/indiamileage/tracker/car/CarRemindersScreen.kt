package com.indiamileage.tracker.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import com.indiamileage.tracker.R

class CarRemindersScreen(
    carContext: CarContext,
    private val vehicleName: String,
    private val reminders: List<CarReminderStatus>
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        if (reminders.isEmpty()) {
            return MessageTemplate.Builder("No active reminders for $vehicleName.")
                .setTitle("Reminders • $vehicleName")
                .setHeaderAction(Action.BACK)
                .build()
        }

        val listBuilder = ItemList.Builder()
        reminders.take(6).forEach { status ->
            val tint = when (status.urgency) {
                ReminderUrgency.OVERDUE -> CarColor.RED
                ReminderUrgency.DUE_SOON -> CarColor.YELLOW
                ReminderUrgency.UPCOMING -> CarColor.GREEN
            }
            listBuilder.addItem(
                Row.Builder()
                    .setTitle(status.reminder.title)
                    .addText(status.statusText)
                    .addText(status.reminder.type.displayName)
                    .setImage(
                        CarIcon.Builder(IconCompat.createWithResource(carContext, R.drawable.ic_car_reminder))
                            .setTint(tint)
                            .build()
                    )
                    .build()
            )
        }

        return ListTemplate.Builder()
            .setTitle("Reminders • $vehicleName")
            .setHeaderAction(Action.BACK)
            .setSingleList(listBuilder.build())
            .build()
    }
}
