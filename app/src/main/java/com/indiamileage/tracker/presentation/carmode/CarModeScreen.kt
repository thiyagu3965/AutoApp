package com.indiamileage.tracker.presentation.carmode

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.indiamileage.tracker.car.CarReminderStatus
import com.indiamileage.tracker.car.ReminderUrgency
import com.indiamileage.tracker.domain.mileage.FuelAmountCalculator
import com.indiamileage.tracker.domain.mileage.FuelCalculationOutcome
import com.indiamileage.tracker.domain.model.FuelInputMode
import com.indiamileage.tracker.domain.model.PaymentMethod
import com.indiamileage.tracker.domain.model.ReminderType
import com.indiamileage.tracker.domain.model.ThemeMode
import com.indiamileage.tracker.domain.model.VehicleSummary
import com.indiamileage.tracker.presentation.theme.LocalSemanticColors
import com.indiamileage.tracker.presentation.theme.VehicleMileageTrackerTheme
import com.indiamileage.tracker.utils.Formatters
import kotlinx.coroutines.delay

@Composable
fun CarModeScreen(
    onExit: () -> Unit,
    viewModel: CarModeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var showVehicleDialog by remember { mutableStateOf(false) }
    var showAddVehicleDialog by remember { mutableStateOf(false) }
    var showAddReminderDialog by remember { mutableStateOf(false) }

    // Manage screen awake flag cleanly while in Car Mode
    val keepAwake = state.prefs.carModeKeepScreenOn
    DisposableEffect(activity, keepAwake) {
        val window = activity?.window
        val hadFlag = window != null &&
            (window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        if (keepAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (window != null && !hadFlag) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    // Manage landscape lock cleanly while in Car Mode
    val autoLandscape = state.prefs.carModeAutoLandscape
    DisposableEffect(activity, autoLandscape) {
        val previousOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        if (autoLandscape && activity != null) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        onDispose {
            if (autoLandscape && activity != null) {
                activity.requestedOrientation = previousOrientation
            }
        }
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val themeMode = if (state.prefs.carModeDarkTheme) ThemeMode.DARK else state.prefs.themeMode

    VehicleMileageTrackerTheme(themeMode = themeMode) {
        val cockpitBg = if (state.prefs.carModeDarkTheme) Color(0xFF070C0A) else MaterialTheme.colorScheme.background
        val dockBg = if (state.prefs.carModeDarkTheme) Color(0xFF0D1512) else MaterialTheme.colorScheme.surface
        val alertCount = state.snapshot.reminders.count {
            it.urgency == ReminderUrgency.OVERDUE || it.urgency == ReminderUrgency.DUE_SOON
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(cockpitBg)
        ) {
            val isWide = maxWidth >= 700.dp

            if (isWide) {
                // Coolwalk-inspired landscape split cockpit for Oppo Pad Air
                Row(modifier = Modifier.fillMaxSize()) {
                    CarModeNavRail(
                        activeTab = state.activeTab,
                        alertCount = alertCount,
                        nowMillis = nowMillis,
                        keepAwake = keepAwake,
                        dockBg = dockBg,
                        onSelectTab = viewModel::selectTab,
                        onToggleAwake = viewModel::toggleKeepScreenOn,
                        onExit = onExit
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CarModeHeaderBar(
                            state = state,
                            nowMillis = nowMillis,
                            showClock = false,
                            onOpenVehiclePicker = { showVehicleDialog = true },
                            onAddVehicle = { showAddVehicleDialog = true }
                        )
                        CarModeFeedbackBanners(state = state, onDismiss = viewModel::clearMessages)
                        CarModeContentHost(
                            state = state,
                            isWide = true,
                            onSelectTab = viewModel::selectTab,
                            onAddVehicle = { showAddVehicleDialog = true },
                            onAddReminder = { showAddReminderDialog = true },
                            onCompleteReminder = viewModel::markReminderCompleted,
                            onSaveOdometer = viewModel::saveQuickOdometer,
                            onSaveFuel = viewModel::saveQuickFuel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                // Portrait / phone fallback layout
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CarModeHeaderBar(
                            state = state,
                            nowMillis = nowMillis,
                            showClock = true,
                            onOpenVehiclePicker = { showVehicleDialog = true },
                            onAddVehicle = { showAddVehicleDialog = true }
                        )
                        CarModeFeedbackBanners(state = state, onDismiss = viewModel::clearMessages)
                        CarModeContentHost(
                            state = state,
                            isWide = false,
                            onSelectTab = viewModel::selectTab,
                            onAddVehicle = { showAddVehicleDialog = true },
                            onAddReminder = { showAddReminderDialog = true },
                            onCompleteReminder = viewModel::markReminderCompleted,
                            onSaveOdometer = viewModel::saveQuickOdometer,
                            onSaveFuel = viewModel::saveQuickFuel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    CarModeBottomDock(
                        activeTab = state.activeTab,
                        alertCount = alertCount,
                        dockBg = dockBg,
                        onSelectTab = viewModel::selectTab,
                        onExit = onExit
                    )
                }
            }
        }

        if (showVehicleDialog && state.snapshot.summaries.isNotEmpty()) {
            AlertDialog(
                onDismissRequest = { showVehicleDialog = false },
                title = { Text("Switch Vehicle", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.snapshot.summaries.forEach { summary ->
                            val isSelected = summary.vehicle.id == state.snapshot.activeSummary?.vehicle?.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectVehicle(summary.vehicle.id)
                                        showVehicleDialog = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            summary.vehicle.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "${summary.vehicle.registrationNumber} • ${summary.vehicle.fuelType.displayName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            Formatters.formatMileage(
                                                summary.overallMileage,
                                                summary.vehicle.fuelType.mileageUnit
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            Formatters.formatDistance(summary.currentOdometerKm),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showVehicleDialog = false }) {
                        Text("Close")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showVehicleDialog = false
                            showAddVehicleDialog = true
                        }
                    ) {
                        Text("+ Add Vehicle")
                    }
                }
            )
        }

        if (showAddVehicleDialog) {
            AddVehicleDialog(
                isSaving = state.isSaving,
                onDismiss = { showAddVehicleDialog = false },
                onSave = { name, regNumber, vehicleType, fuelType, openingOdo, tankCap ->
                    viewModel.addVehicle(
                        name = name,
                        registrationNumber = regNumber,
                        vehicleType = vehicleType,
                        fuelType = fuelType,
                        openingOdometerKm = openingOdo,
                        tankCapacity = tankCap,
                        onSaved = { showAddVehicleDialog = false }
                    )
                }
            )
        }

        val activeForReminder = state.snapshot.activeSummary
        if (showAddReminderDialog && activeForReminder != null) {
            AddReminderDialog(
                currentOdometerKm = activeForReminder.currentOdometerKm,
                isSaving = state.isSaving,
                onDismiss = { showAddReminderDialog = false },
                onSave = { type: ReminderType, title: String, dueDateMillis: Long?, dueOdo: Double? ->
                    viewModel.addReminder(
                        vehicleId = activeForReminder.vehicle.id,
                        type = type,
                        title = title,
                        dueDateMillis = dueDateMillis,
                        dueOdometerKm = dueOdo,
                        onSaved = { showAddReminderDialog = false }
                    )
                }
            )
        }
    }
}

@Composable
private fun CarModeNavRail(
    activeTab: CarModeTab,
    alertCount: Int,
    nowMillis: Long,
    keepAwake: Boolean,
    dockBg: Color,
    onSelectTab: (CarModeTab) -> Unit,
    onToggleAwake: () -> Unit,
    onExit: () -> Unit
) {
    Surface(
        color = dockBg,
        modifier = Modifier
            .width(92.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = Formatters.formatTime(nowMillis).replace(" AM", "").replace(" PM", ""),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (Formatters.formatTime(nowMillis).endsWith("PM")) "PM" else "AM",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CarModeTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val icon = when (tab) {
                        CarModeTab.OVERVIEW -> Icons.Outlined.Home
                        CarModeTab.FUEL -> Icons.Outlined.LocalGasStation
                        CarModeTab.ODOMETER -> Icons.Outlined.Speed
                        CarModeTab.REMINDERS -> Icons.Outlined.Notifications
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        modifier = Modifier
                            .size(width = 74.dp, height = 64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectTab(tab) }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            BadgedBox(
                                badge = {
                                    if (tab == CarModeTab.REMINDERS && alertCount > 0) {
                                        Badge { Text(alertCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (keepAwake) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(width = 74.dp, height = 50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleAwake)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Outlined.WbSunny,
                            contentDescription = "Keep screen awake",
                            tint = if (keepAwake) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            if (keepAwake) "Awake" else "Auto off",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = if (keepAwake) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(width = 74.dp, height = 50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onExit)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ExitToApp,
                            contentDescription = "Exit Car Mode",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            "Exit",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CarModeBottomDock(
    activeTab: CarModeTab,
    alertCount: Int,
    dockBg: Color,
    onSelectTab: (CarModeTab) -> Unit,
    onExit: () -> Unit
) {
    Surface(color = dockBg, tonalElevation = 4.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CarModeTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val icon = when (tab) {
                    CarModeTab.OVERVIEW -> Icons.Outlined.Home
                    CarModeTab.FUEL -> Icons.Outlined.LocalGasStation
                    CarModeTab.ODOMETER -> Icons.Outlined.Speed
                    CarModeTab.REMINDERS -> Icons.Outlined.Notifications
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    BadgedBox(
                        badge = {
                            if (tab == CarModeTab.REMINDERS && alertCount > 0) {
                                Badge { Text(alertCount.toString()) }
                            }
                        }
                    ) {
                        Icon(
                            icon,
                            contentDescription = tab.label,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onExit)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.ExitToApp,
                    contentDescription = "Exit",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Exit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CarModeHeaderBar(
    state: CarModeUiState,
    nowMillis: Long,
    showClock: Boolean,
    onOpenVehiclePicker: () -> Unit,
    onAddVehicle: () -> Unit
) {
    val active = state.snapshot.activeSummary
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = state.snapshot.vehicles.isNotEmpty(), onClick = onOpenVehiclePicker)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Outlined.DirectionsCar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = active?.vehicle?.name ?: "Car Mode",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = active?.let {
                            "${it.vehicle.registrationNumber} • ${it.vehicle.fuelType.displayName}"
                        } ?: "Add a vehicle to start",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (state.snapshot.vehicles.size > 1) {
                    Icon(
                        Icons.Outlined.KeyboardArrowDown,
                        contentDescription = "Switch vehicle",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (showClock) Formatters.formatTime(nowMillis) else "Car Mode • Offline",
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = Formatters.formatDate(nowMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!showClock) {
                OutlinedButton(
                    onClick = onAddVehicle,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Vehicle")
                }
            }
        }
    }
}

@Composable
private fun CarModeFeedbackBanners(
    state: CarModeUiState,
    onDismiss: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    state.statusMessage?.let { msg ->
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = semantics.positiveContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = semantics.positive)
                    Spacer(Modifier.width(8.dp))
                    Text(msg, color = semantics.positive, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Close, "Dismiss", tint = semantics.positive, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
    state.errorMessage?.let { msg ->
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = semantics.negativeContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    msg,
                    color = semantics.negative,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Close, "Dismiss", tint = semantics.negative, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun CarModeContentHost(
    state: CarModeUiState,
    isWide: Boolean,
    onSelectTab: (CarModeTab) -> Unit,
    onAddVehicle: () -> Unit,
    onAddReminder: () -> Unit,
    onCompleteReminder: (Long) -> Unit,
    onSaveOdometer: (Long, Double, Boolean) -> Unit,
    onSaveFuel: (Long, Double, Double, Double, FuelInputMode, Boolean, PaymentMethod) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state.snapshot.activeSummary
    if (state.isLoaded && active == null) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.DirectionsCar, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
                    Text("No Vehicles Added Yet", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Add your car or bike to unlock live mileage, odometer tracking, quick fuel logs, and reminders on your Oppo Pad Air.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onAddVehicle,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Add Your First Vehicle", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    if (active == null) return

    when (state.activeTab) {
        CarModeTab.OVERVIEW -> CarModeOverviewTab(
            summary = active,
            monthlyDistanceKm = state.snapshot.monthlyDistanceKm,
            monthlyFuelCost = state.snapshot.monthlyFuelCost,
            reminders = state.snapshot.reminders,
            isWide = isWide,
            onSelectTab = onSelectTab,
            modifier = modifier
        )
        CarModeTab.FUEL -> CarModeQuickFuelTab(
            summary = active,
            isSaving = state.isSaving,
            isWide = isWide,
            onSave = onSaveFuel,
            modifier = modifier
        )
        CarModeTab.ODOMETER -> CarModeQuickOdometerTab(
            summary = active,
            isSaving = state.isSaving,
            isWide = isWide,
            onSave = onSaveOdometer,
            modifier = modifier
        )
        CarModeTab.REMINDERS -> CarModeRemindersTab(
            reminders = state.snapshot.reminders,
            vehicleName = active.vehicle.name,
            onAddReminder = onAddReminder,
            onCompleteReminder = onCompleteReminder,
            modifier = modifier
        )
    }
}

@Composable
private fun CarModeOverviewTab(
    summary: VehicleSummary,
    monthlyDistanceKm: Double,
    monthlyFuelCost: Double,
    reminders: List<CarReminderStatus>,
    isWide: Boolean,
    onSelectTab: (CarModeTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantics = LocalSemanticColors.current
    val unit = summary.vehicle.fuelType.mileageUnit
    val qtyUnit = summary.vehicle.fuelType.quantityUnit

    val heroCard: @Composable (Modifier) -> Unit = { m ->
        Card(
            shape = RoundedCornerShape(26.dp),
            modifier = m
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0A4E40), Color(0xFF0E6B58), Color(0xFF08352C))
                        )
                    )
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                "OVERALL ACTUAL MILEAGE",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f),
                                letterSpacing = 1.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = Formatters.formatMileage(summary.overallMileage, unit),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = if (isWide) 46.sp else 36.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    "ODOMETER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Text(
                                    Formatters.formatDistance(summary.currentOdometerKm),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    if (summary.isWaitingForFullTank) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFBBF24).copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = "Waiting for next full-tank • ${Formatters.formatDistance(summary.pendingCycleDistanceKm)} • ${Formatters.formatQuantity(summary.pendingCycleFuel, qtyUnit, true)}",
                                color = Color(0xFFFFE5B8),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CockpitSubStat("LATEST", Formatters.formatMileage(summary.latestMileage, unit))
                        CockpitSubStat("BEST", Formatters.formatMileage(summary.bestMileage, unit))
                        CockpitSubStat("FUEL / KM", Formatters.formatCostPerKm(summary.fuelCostPerKm))
                        CockpitSubStat("TOTAL / KM", Formatters.formatCostPerKm(summary.totalRunningCostPerKm))
                    }
                }
            }
        }
    }

    val rightPanel: @Composable (Modifier) -> Unit = { m ->
        Column(
            modifier = m,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CarActionTile(
                    title = "Quick Odometer",
                    subtitle = Formatters.formatDistance(summary.currentOdometerKm),
                    icon = Icons.Outlined.Speed,
                    accent = Color(0xFF38BDF8),
                    onClick = { onSelectTab(CarModeTab.ODOMETER) },
                    modifier = Modifier.weight(1f)
                )
                CarActionTile(
                    title = "Quick Fuel Log",
                    subtitle = summary.lastFuelPrice?.let { "Last ₹${Formatters.toPlainDecimalString(it, 2)}/$qtyUnit" } ?: "Add refill",
                    icon = Icons.Outlined.LocalGasStation,
                    accent = Color(0xFF6DDAB8),
                    onClick = { onSelectTab(CarModeTab.FUEL) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CarStatTile(
                    label = "This Month Fuel",
                    value = Formatters.formatCurrency(monthlyFuelCost),
                    modifier = Modifier.weight(1f)
                )
                CarStatTile(
                    label = "This Month Distance",
                    value = Formatters.formatDistance(monthlyDistanceKm),
                    modifier = Modifier.weight(1f)
                )
            }

            // Alerts preview
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isWide) Modifier.weight(1f) else Modifier)
                    .clickable { onSelectTab(CarModeTab.REMINDERS) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Upcoming Reminders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "View all",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (reminders.isEmpty()) {
                        Text(
                            "All caught up — no active reminders due.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantics.positive
                        )
                    } else {
                        reminders.take(3).forEach { r ->
                            val badgeColor = when (r.urgency) {
                                ReminderUrgency.OVERDUE -> semantics.negative
                                ReminderUrgency.DUE_SOON -> semantics.warning
                                ReminderUrgency.UPCOMING -> semantics.positive
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.reminder.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(r.statusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (isWide) {
        Row(
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            heroCard(Modifier.weight(1.15f).fillMaxHeight())
            rightPanel(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            heroCard(Modifier.fillMaxWidth().height(250.dp))
            rightPanel(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun CockpitSubStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = Color.White
        )
    }
}

@Composable
private fun CarActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .height(98.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(28.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun CarStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CarModeQuickOdometerTab(
    summary: VehicleSummary,
    isSaving: Boolean,
    isWide: Boolean,
    onSave: (Long, Double, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var readingText by remember(summary.vehicle.id, summary.currentOdometerKm) {
        mutableStateOf(Formatters.toPlainDecimalString(summary.currentOdometerKm, 1))
    }
    var isCorrection by remember { mutableStateOf(false) }

    val parsedReading = readingText.trim().toDoubleOrNull()
    val delta = if (parsedReading != null) parsedReading - summary.currentOdometerKm else null

    val stepBy: (Double) -> Unit = { step ->
        val base = readingText.trim().toDoubleOrNull() ?: summary.currentOdometerKm
        val updated = (base + step).coerceAtLeast(0.0)
        readingText = Formatters.toPlainDecimalString(updated, 1)
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Quick Odometer Update", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Current: ${Formatters.formatDistance(summary.currentOdometerKm)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (delta != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${if (delta >= 0) "+" else ""}${Formatters.formatDistance(delta)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = readingText,
                onValueChange = { readingText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("New Odometer (KM)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val steps = if (isWide) listOf(-10.0, 10.0, 25.0, 50.0, 100.0, 250.0)
            else listOf(10.0, 25.0, 50.0, 100.0)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(steps) { step ->
                    val label = if (step > 0) "+${step.toInt()} KM" else "${step.toInt()} KM"
                    OutlinedButton(
                        onClick = { stepBy(step) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Icon(if (step > 0) Icons.Outlined.Add else Icons.Outlined.Remove, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(label, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Correction entry", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Enable only if fixing a lower/incorrect reading",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = isCorrection, onCheckedChange = { isCorrection = it })
            }

            Button(
                onClick = {
                    val value = parsedReading ?: return@Button
                    onSave(summary.vehicle.id, value, isCorrection)
                },
                enabled = !isSaving && parsedReading != null && parsedReading > 0.0,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                Text(
                    if (isSaving) "Saving..." else "Save Odometer Reading",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CarModeQuickFuelTab(
    summary: VehicleSummary,
    isSaving: Boolean,
    isWide: Boolean,
    onSave: (Long, Double, Double, Double, FuelInputMode, Boolean, PaymentMethod) -> Unit,
    modifier: Modifier = Modifier
) {
    val qtyUnit = summary.vehicle.fuelType.quantityUnit
    var inputMode by remember { mutableStateOf(FuelInputMode.ENTER_AMOUNT) }
    var priceText by remember(summary.vehicle.id, summary.lastFuelPrice) {
        mutableStateOf(Formatters.toPlainDecimalString(summary.lastFuelPrice ?: 100.0, 2))
    }
    var manualValueText by remember(inputMode) {
        mutableStateOf(if (inputMode == FuelInputMode.ENTER_AMOUNT) "500" else "5")
    }
    var odoText by remember(summary.vehicle.id, summary.currentOdometerKm) {
        mutableStateOf(Formatters.toPlainDecimalString(summary.currentOdometerKm, 1))
    }
    var isFullTank by remember { mutableStateOf(false) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.UPI) }

    val calcOutcome = FuelAmountCalculator.calculate(inputMode, priceText, manualValueText)
    val previewResult = (calcOutcome as? FuelCalculationOutcome.Success)?.result

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Quick Fuel Log", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                SingleChoiceSegmentedButtonRow {
                    FuelInputMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = inputMode == mode,
                            onClick = { inputMode = mode },
                            shape = SegmentedButtonDefaults.itemShape(idx, FuelInputMode.entries.size)
                        ) {
                            Text(if (mode == FuelInputMode.ENTER_AMOUNT) "Amount (₹)" else qtyUnit)
                        }
                    }
                }
            }

            if (inputMode == FuelInputMode.ENTER_AMOUNT) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(200, 500, 1000, 2000, 3000, 5000)) { amt ->
                        FilterChip(
                            selected = manualValueText == amt.toString(),
                            onClick = { manualValueText = amt.toString() },
                            label = { Text("₹$amt", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp)) }
                        )
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(1, 2, 5, 10, 20, 30)) { qty ->
                        FilterChip(
                            selected = manualValueText == qty.toString(),
                            onClick = { manualValueText = qty.toString() },
                            label = { Text("$qty $qtyUnit", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp)) }
                        )
                    }
                }
            }

            val fieldsContent: @Composable () -> Unit = {
                if (isWide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = manualValueText,
                            onValueChange = { manualValueText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text(if (inputMode == FuelInputMode.ENTER_AMOUNT) "Amount (₹)" else "Quantity ($qtyUnit)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Price (${summary.vehicle.fuelType.priceUnit})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = odoText,
                            onValueChange = { odoText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Odometer (KM)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = manualValueText,
                                onValueChange = { manualValueText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text(if (inputMode == FuelInputMode.ENTER_AMOUNT) "Amount (₹)" else "Qty ($qtyUnit)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = priceText,
                                onValueChange = { priceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Price (${summary.vehicle.fuelType.priceUnit})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = odoText,
                            onValueChange = { odoText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Odometer (KM)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            fieldsContent()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PaymentMethod.UPI, PaymentMethod.CASH, PaymentMethod.CREDIT_CARD).forEach { pm ->
                        FilterChip(
                            selected = paymentMethod == pm,
                            onClick = { paymentMethod = pm },
                            label = { Text(pm.displayName) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Full Tank", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Switch(checked = isFullTank, onCheckedChange = { isFullTank = it })
                }
            }

            if (previewResult != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (inputMode == FuelInputMode.ENTER_AMOUNT) {
                                "Calculated: ${Formatters.formatQuantity(previewResult.quantity, qtyUnit, true)}"
                            } else {
                                "Calculated: ${Formatters.formatCurrency(previewResult.totalAmount)}"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = if (isFullTank) "Recalculates mileage" else "Partial cycle",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val odo = odoText.trim().toDoubleOrNull() ?: return@Button
                    val price = priceText.trim().toDoubleOrNull() ?: return@Button
                    val manual = manualValueText.trim().toDoubleOrNull() ?: return@Button
                    onSave(summary.vehicle.id, odo, price, manual, inputMode, isFullTank, paymentMethod)
                },
                enabled = !isSaving && previewResult != null && (odoText.trim().toDoubleOrNull() ?: 0.0) > 0.0,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                Text(
                    if (isSaving) "Saving..." else "Save Fuel Entry",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CarModeRemindersTab(
    reminders: List<CarReminderStatus>,
    vehicleName: String,
    onAddReminder: () -> Unit,
    onCompleteReminder: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantics = LocalSemanticColors.current
    if (reminders.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = semantics.positive, modifier = Modifier.size(48.dp))
                    Text("All Caught Up!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "No active reminders for $vehicleName.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onAddReminder,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Reminder", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${reminders.size} Active Alert${if (reminders.size == 1) "" else "s"}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(
                onClick = onAddReminder,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Reminder")
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(reminders, key = { it.reminder.id }) { status ->
                val (badgeColor, badgeBg, label) = when (status.urgency) {
                    ReminderUrgency.OVERDUE -> Triple(semantics.negative, semantics.negativeContainer, "OVERDUE")
                    ReminderUrgency.DUE_SOON -> Triple(semantics.warning, semantics.warningContainer, "DUE SOON")
                    ReminderUrgency.UPCOMING -> Triple(semantics.positive, semantics.positiveContainer, "UPCOMING")
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(status.reminder.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${status.reminder.type.displayName} • ${status.statusText}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = RoundedCornerShape(10.dp), color = badgeBg) {
                                Text(
                                    label,
                                    color = badgeColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            TextButton(onClick = { onCompleteReminder(status.reminder.id) }) {
                                Text("Done")
                            }
                        }
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
