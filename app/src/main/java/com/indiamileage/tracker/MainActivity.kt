package com.indiamileage.tracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.indiamileage.tracker.data.local.PreferencesManager
import com.indiamileage.tracker.data.local.UserPreferences
import com.indiamileage.tracker.presentation.carmode.CarModeScreen
import com.indiamileage.tracker.presentation.theme.VehicleMileageTrackerTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesManager: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by preferencesManager.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = UserPreferences())
            VehicleMileageTrackerTheme(themeMode = prefs.themeMode) {
                CarModeScreen(
                    onExit = { finish() }
                )
            }
        }
    }

    companion object {
        const val ACTION_CAR_MODE = "com.indiamileage.autoapp.ACTION_CAR_MODE"
    }
}
