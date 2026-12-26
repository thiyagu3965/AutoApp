package com.indiamileage.tracker.presentation.carmode

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indiamileage.tracker.car.CarModeDataHelper
import com.indiamileage.tracker.car.CarModeSnapshot
import com.indiamileage.tracker.car.QuickSaveOutcome
import com.indiamileage.tracker.data.local.PreferencesManager
import com.indiamileage.tracker.data.local.UserPreferences
import com.indiamileage.tracker.domain.model.ExpenseLog
import com.indiamileage.tracker.domain.model.FuelInputMode
import com.indiamileage.tracker.domain.model.FuelLog
import com.indiamileage.tracker.domain.model.FuelType
import com.indiamileage.tracker.domain.model.MileageCycle
import com.indiamileage.tracker.domain.model.OdometerLog
import com.indiamileage.tracker.domain.model.PaymentMethod
import com.indiamileage.tracker.domain.model.Reminder
import com.indiamileage.tracker.domain.model.ReminderType
import com.indiamileage.tracker.domain.model.ServiceLog
import com.indiamileage.tracker.domain.model.Vehicle
import com.indiamileage.tracker.domain.model.VehicleType
import com.indiamileage.tracker.domain.repository.ExpenseRepository
import com.indiamileage.tracker.domain.repository.FuelRepository
import com.indiamileage.tracker.domain.repository.OdometerRepository
import com.indiamileage.tracker.domain.repository.ReminderRepository
import com.indiamileage.tracker.domain.repository.ServiceRepository
import com.indiamileage.tracker.domain.repository.VehicleRepository
import com.indiamileage.tracker.domain.usecase.AnalyticsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

enum class CarModeTab(val label: String) {
    OVERVIEW("Home"),
    FUEL("Fuel"),
    ODOMETER("Odo"),
    REMINDERS("Alerts")
}

data class CarModeUiState(
    val snapshot: CarModeSnapshot = CarModeSnapshot(
        vehicles = emptyList(),
        summaries = emptyList(),
        activeSummary = null,
        monthlyDistanceKm = 0.0,
        monthlyFuelCost = 0.0,
        reminders = emptyList()
    ),
    val prefs: UserPreferences = UserPreferences(),
    val activeTab: CarModeTab = CarModeTab.OVERVIEW,
    val isLoaded: Boolean = false,
    val isSaving: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class CarModeViewModel @Inject constructor(
    private val vehicleRepository: VehicleRepository,
    fuelRepository: FuelRepository,
    odometerRepository: OdometerRepository,
    serviceRepository: ServiceRepository,
    expenseRepository: ExpenseRepository,
    private val reminderRepository: ReminderRepository,
    private val preferencesManager: PreferencesManager,
    private val analyticsUseCase: AnalyticsUseCase,
    private val carModeDataHelper: CarModeDataHelper
) : ViewModel() {

    private data class UiMeta(
        val tab: CarModeTab = CarModeTab.OVERVIEW,
        val isSaving: Boolean = false,
        val status: String? = null,
        val error: String? = null
    )

    private val _meta = MutableStateFlow(UiMeta())

    private val snapshotFlow = combine(
        vehicleRepository.observeAll(),
        preferencesManager.preferencesFlow,
        fuelRepository.observeAll(),
        odometerRepository.observeAll(),
        serviceRepository.observeAll(),
        expenseRepository.observeAll(),
        fuelRepository.observeAllCycles(),
        reminderRepository.observeAll()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val vehicles = values[0] as List<Vehicle>
        val prefs = values[1] as UserPreferences
        @Suppress("UNCHECKED_CAST")
        val fuelLogs = values[2] as List<FuelLog>
        @Suppress("UNCHECKED_CAST")
        val odometerLogs = values[3] as List<OdometerLog>
        @Suppress("UNCHECKED_CAST")
        val serviceLogs = values[4] as List<ServiceLog>
        @Suppress("UNCHECKED_CAST")
        val expenseLogs = values[5] as List<ExpenseLog>
        @Suppress("UNCHECKED_CAST")
        val cycles = values[6] as List<MileageCycle>
        @Suppress("UNCHECKED_CAST")
        val reminders = values[7] as List<Reminder>

        val summaries = vehicles.map { vehicle ->
            analyticsUseCase.buildVehicleSummary(
                vehicle = vehicle,
                fuelLogs = fuelLogs,
                odometerLogs = odometerLogs,
                serviceLogs = serviceLogs,
                expenseLogs = expenseLogs,
                mileageCycles = cycles
            )
        }
        val activeSummary = prefs.selectedVehicleId?.let { id ->
            summaries.firstOrNull { it.vehicle.id == id }
        } ?: summaries.firstOrNull()

        val zoneId = ZoneId.systemDefault()
        val currentYm = YearMonth.now(zoneId)
        val monthStart = currentYm.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val monthEnd = currentYm.atEndOfMonth().atTime(23, 59, 59, 999_000_000).atZone(zoneId).toInstant().toEpochMilli()

        val activeId = activeSummary?.vehicle?.id
        val monthlyFuelCost = if (activeId != null) {
            fuelLogs.filter { it.vehicleId == activeId && it.dateTimeMillis in monthStart..monthEnd }
                .sumOf { it.totalAmount }
        } else 0.0

        val monthlyDistance = if (activeSummary != null) {
            analyticsUseCase.buildDashboardStats(
                vehicles = vehicles,
                selectedVehicleId = activeSummary.vehicle.id,
                fuelLogs = fuelLogs,
                odometerLogs = odometerLogs,
                serviceLogs = serviceLogs,
                expenseLogs = expenseLogs,
                tripLogs = emptyList(),
                mileageCycles = cycles,
                reminders = reminders,
                zoneId = zoneId
            ).monthlyDistanceKm
        } else 0.0

        val reminderStatuses = CarModeDataHelper.evaluateReminders(
            reminders = reminders,
            summaries = summaries,
            targetVehicleId = activeId,
            leadDays = prefs.reminderLeadDays,
            leadKm = prefs.reminderKmLead,
            zoneId = zoneId
        )

        CarModeSnapshot(
            vehicles = vehicles,
            summaries = summaries,
            activeSummary = activeSummary,
            monthlyDistanceKm = monthlyDistance,
            monthlyFuelCost = monthlyFuelCost,
            reminders = reminderStatuses
        ) to prefs
    }

    val uiState: StateFlow<CarModeUiState> = combine(
        snapshotFlow,
        _meta
    ) { (snapshot, prefs), meta ->
        CarModeUiState(
            snapshot = snapshot,
            prefs = prefs,
            activeTab = meta.tab,
            isLoaded = true,
            isSaving = meta.isSaving,
            statusMessage = meta.status,
            errorMessage = meta.error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CarModeUiState())

    fun selectTab(tab: CarModeTab) {
        _meta.value = _meta.value.copy(tab = tab, status = null, error = null)
    }

    fun selectVehicle(vehicleId: Long) {
        viewModelScope.launch {
            carModeDataHelper.selectVehicle(vehicleId)
        }
    }

    fun toggleKeepScreenOn() {
        val current = uiState.value.prefs.carModeKeepScreenOn
        viewModelScope.launch { preferencesManager.setCarModeKeepScreenOn(!current) }
    }

    fun clearMessages() {
        _meta.value = _meta.value.copy(status = null, error = null)
    }

    fun saveQuickOdometer(
        vehicleId: Long,
        newOdometerKm: Double,
        isCorrection: Boolean
    ) {
        viewModelScope.launch {
            _meta.value = _meta.value.copy(isSaving = true, status = null, error = null)
            when (val outcome = carModeDataHelper.saveQuickOdometer(vehicleId, newOdometerKm, isCorrection)) {
                is QuickSaveOutcome.Success -> {
                    _meta.value = UiMeta(tab = CarModeTab.OVERVIEW, status = outcome.message)
                }
                is QuickSaveOutcome.Error -> {
                    _meta.value = _meta.value.copy(isSaving = false, error = outcome.message)
                }
            }
        }
    }

    fun saveQuickFuel(
        vehicleId: Long,
        odometerKm: Double,
        pricePerUnit: Double,
        manualValue: Double,
        inputMode: FuelInputMode,
        isFullTank: Boolean,
        paymentMethod: PaymentMethod
    ) {
        viewModelScope.launch {
            _meta.value = _meta.value.copy(isSaving = true, status = null, error = null)
            val outcome = carModeDataHelper.saveQuickFuel(
                vehicleId = vehicleId,
                odometerKm = odometerKm,
                pricePerUnit = pricePerUnit,
                manualValue = manualValue,
                inputMode = inputMode,
                isFullTank = isFullTank,
                paymentMethod = paymentMethod
            )
            when (outcome) {
                is QuickSaveOutcome.Success -> {
                    _meta.value = UiMeta(tab = CarModeTab.OVERVIEW, status = outcome.message)
                }
                is QuickSaveOutcome.Error -> {
                    _meta.value = _meta.value.copy(isSaving = false, error = outcome.message)
                }
            }
        }
    }

    fun addVehicle(
        name: String,
        registrationNumber: String,
        vehicleType: VehicleType,
        fuelType: FuelType,
        openingOdometerKm: Double,
        tankCapacity: Double?,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _meta.value = _meta.value.copy(isSaving = true, status = null, error = null)
            runCatching {
                val now = System.currentTimeMillis()
                val id = vehicleRepository.insert(
                    Vehicle(
                        name = name,
                        registrationNumber = registrationNumber,
                        vehicleType = vehicleType,
                        fuelType = fuelType,
                        openingOdometerKm = openingOdometerKm,
                        dateAddedMillis = now,
                        tankCapacity = tankCapacity,
                        isActive = true,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                carModeDataHelper.selectVehicle(id)
                id
            }.onSuccess {
                _meta.value = UiMeta(
                    tab = CarModeTab.OVERVIEW,
                    status = "Added $name (${fuelType.displayName})"
                )
                onSaved()
            }.onFailure { err ->
                _meta.value = _meta.value.copy(
                    isSaving = false,
                    error = err.message ?: "Could not save vehicle."
                )
            }
        }
    }

    fun addReminder(
        vehicleId: Long,
        type: ReminderType,
        title: String,
        dueDateMillis: Long?,
        dueOdometerKm: Double?,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _meta.value = _meta.value.copy(isSaving = true, status = null, error = null)
            runCatching {
                reminderRepository.save(
                    Reminder(
                        vehicleId = vehicleId,
                        type = type,
                        title = title,
                        dueDateMillis = dueDateMillis,
                        dueOdometerKm = dueOdometerKm
                    )
                )
            }.onSuccess {
                _meta.value = _meta.value.copy(
                    tab = CarModeTab.REMINDERS,
                    isSaving = false,
                    status = "Reminder added: $title"
                )
                onSaved()
            }.onFailure { err ->
                _meta.value = _meta.value.copy(
                    isSaving = false,
                    error = err.message ?: "Could not save reminder."
                )
            }
        }
    }

    fun markReminderCompleted(reminderId: Long) {
        viewModelScope.launch {
            reminderRepository.markCompleted(reminderId, true)
            _meta.value = _meta.value.copy(status = "Reminder marked complete")
        }
    }
}
