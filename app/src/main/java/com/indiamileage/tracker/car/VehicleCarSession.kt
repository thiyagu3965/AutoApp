package com.indiamileage.tracker.car

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session

class VehicleCarSession(
    private val dataHelper: CarModeDataHelper
) : Session() {
    override fun onCreateScreen(intent: Intent): Screen {
        return CarDashboardScreen(carContext, dataHelper)
    }
}
