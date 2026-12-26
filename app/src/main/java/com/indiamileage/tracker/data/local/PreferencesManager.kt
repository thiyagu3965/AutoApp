package com.indiamileage.tracker.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.indiamileage.tracker.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mileage_tracker_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val selectedVehicleId: Long? = null, // null means All Vehicles
    val notificationsEnabled: Boolean = true,
    val reminderLeadDays: Int = 7,
    val reminderKmLead: Int = 500,
    val lastBackupMillis: Long? = null,
    val defaultFuelPrice: Double? = null,
    val carModeKeepScreenOn: Boolean = true,
    val carModeAutoLandscape: Boolean = true,
    val carModeDarkTheme: Boolean = true
)

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SELECTED_VEHICLE_ID = longPreferencesKey("selected_vehicle_id")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMINDER_LEAD_DAYS = intPreferencesKey("reminder_lead_days")
        val REMINDER_KM_LEAD = intPreferencesKey("reminder_km_lead")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
        val CAR_MODE_KEEP_SCREEN_ON = booleanPreferencesKey("car_mode_keep_screen_on")
        val CAR_MODE_AUTO_LANDSCAPE = booleanPreferencesKey("car_mode_auto_landscape")
        val CAR_MODE_DARK_THEME = booleanPreferencesKey("car_mode_dark_theme")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.SYSTEM)
        } ?: ThemeMode.SYSTEM

        val selectedId = prefs[Keys.SELECTED_VEHICLE_ID]?.takeIf { it > 0L }
        val lastBackup = prefs[Keys.LAST_BACKUP_MILLIS]?.takeIf { it > 0L }

        UserPreferences(
            themeMode = theme,
            selectedVehicleId = selectedId,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            reminderLeadDays = prefs[Keys.REMINDER_LEAD_DAYS] ?: 7,
            reminderKmLead = prefs[Keys.REMINDER_KM_LEAD] ?: 500,
            lastBackupMillis = lastBackup,
            carModeKeepScreenOn = prefs[Keys.CAR_MODE_KEEP_SCREEN_ON] ?: true,
            carModeAutoLandscape = prefs[Keys.CAR_MODE_AUTO_LANDSCAPE] ?: true,
            carModeDarkTheme = prefs[Keys.CAR_MODE_DARK_THEME] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSelectedVehicleId(vehicleId: Long?) {
        context.dataStore.edit { prefs ->
            if (vehicleId == null || vehicleId <= 0L) prefs.remove(Keys.SELECTED_VEHICLE_ID)
            else prefs[Keys.SELECTED_VEHICLE_ID] = vehicleId
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setReminderLeadDays(days: Int) {
        context.dataStore.edit { it[Keys.REMINDER_LEAD_DAYS] = days.coerceIn(1, 60) }
    }

    suspend fun setReminderKmLead(km: Int) {
        context.dataStore.edit { it[Keys.REMINDER_KM_LEAD] = km.coerceIn(100, 5000) }
    }

    suspend fun setLastBackupMillis(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_MILLIS] = millis }
    }

    suspend fun setCarModeKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CAR_MODE_KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setCarModeAutoLandscape(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CAR_MODE_AUTO_LANDSCAPE] = enabled }
    }

    suspend fun setCarModeDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CAR_MODE_DARK_THEME] = enabled }
    }
}
