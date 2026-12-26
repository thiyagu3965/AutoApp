package com.indiamileage.tracker.presentation.carmode

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.indiamileage.tracker.domain.model.FuelType
import com.indiamileage.tracker.domain.model.VehicleType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddVehicleDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        registrationNumber: String,
        vehicleType: VehicleType,
        fuelType: FuelType,
        openingOdometerKm: Double,
        tankCapacity: Double?
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var regNumber by remember { mutableStateOf("") }
    var selectedVehicleType by remember { mutableStateOf(VehicleType.CAR) }
    var selectedFuelType by remember { mutableStateOf(FuelType.PETROL) }
    var odometerText by remember { mutableStateOf("0") }
    var tankText by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val primaryVehicleTypes = remember {
        listOf(
            VehicleType.CAR,
            VehicleType.SUV,
            VehicleType.MOTORCYCLE,
            VehicleType.SCOOTER,
            VehicleType.AUTO_RICKSHAW,
            VehicleType.COMMERCIAL,
            VehicleType.OTHER
        )
    }

    val primaryFuelTypes = remember {
        listOf(
            FuelType.PETROL,
            FuelType.DIESEL,
            FuelType.CNG,
            FuelType.LPG,
            FuelType.ELECTRIC,
            FuelType.HYBRID
        )
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        shape = RoundedCornerShape(22.dp),
        title = { Text("Add Vehicle", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        validationError = null
                    },
                    label = { Text("Vehicle Name *") },
                    placeholder = { Text("e.g. Swift, Creta, Activa") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = regNumber,
                    onValueChange = { regNumber = it.uppercase() },
                    label = { Text("Registration Number (optional)") },
                    placeholder = { Text("e.g. TN 01 AB 1234") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Vehicle Type",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        primaryVehicleTypes.forEach { type ->
                            FilterChip(
                                selected = selectedVehicleType == type,
                                onClick = { selectedVehicleType = type },
                                label = { Text(type.displayName) }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Fuel Type",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        primaryFuelTypes.forEach { fuel ->
                            FilterChip(
                                selected = selectedFuelType == fuel,
                                onClick = { selectedFuelType = fuel },
                                label = { Text("${fuel.displayName} (${fuel.quantityUnit})") }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = odometerText,
                        onValueChange = {
                            odometerText = it
                            validationError = null
                        },
                        label = { Text("Odometer (KM)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tankText,
                        onValueChange = {
                            tankText = it
                            validationError = null
                        },
                        label = { Text("Tank (${selectedFuelType.quantityUnit})") },
                        placeholder = { Text("Optional") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                validationError?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                shape = RoundedCornerShape(12.dp),
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        validationError = "Please enter a vehicle name."
                        return@Button
                    }
                    val odo = odometerText.trim().toDoubleOrNull()
                    if (odo == null || odo < 0.0) {
                        validationError = "Enter a valid opening odometer (>= 0)."
                        return@Button
                    }
                    val tank = if (tankText.isBlank()) {
                        null
                    } else {
                        tankText.trim().toDoubleOrNull()?.takeIf { it > 0.0 } ?: run {
                            validationError = "Tank capacity must be positive."
                            return@Button
                        }
                    }
                    onSave(
                        trimmedName,
                        regNumber.trim().ifEmpty { "UNREGISTERED" },
                        selectedVehicleType,
                        selectedFuelType,
                        odo,
                        tank
                    )
                }
            ) {
                Text(if (isSaving) "Saving..." else "Save Vehicle", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
