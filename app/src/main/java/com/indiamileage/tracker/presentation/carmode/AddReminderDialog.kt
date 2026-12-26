package com.indiamileage.tracker.presentation.carmode

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.indiamileage.tracker.domain.model.ReminderType
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddReminderDialog(
    currentOdometerKm: Double,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        type: ReminderType,
        title: String,
        dueDateMillis: Long?,
        dueOdometerKm: Double?
    ) -> Unit
) {
    var selectedType by remember { mutableStateOf(ReminderType.SERVICE_DUE_KM) }
    var title by remember { mutableStateOf(ReminderType.SERVICE_DUE_KM.displayName) }
    var dueInDaysText by remember { mutableStateOf("") }
    var dueOdoText by remember(currentOdometerKm) {
        mutableStateOf((currentOdometerKm.toInt() + 5000).toString())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val quickTypes = remember {
        listOf(
            ReminderType.SERVICE_DUE_KM,
            ReminderType.SERVICE_DUE_DATE,
            ReminderType.INSURANCE_EXPIRY,
            ReminderType.PUC_EXPIRY,
            ReminderType.TYRE_REPLACEMENT,
            ReminderType.BATTERY_REPLACEMENT,
            ReminderType.CUSTOM
        )
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        shape = RoundedCornerShape(22.dp),
        title = { Text("Add Reminder", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickTypes.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                if (title.isBlank() || quickTypes.any { it.displayName == title }) {
                                    title = type.displayName
                                }
                                validationError = null
                            },
                            label = { Text(type.displayName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("Reminder Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dueOdoText,
                    onValueChange = {
                        dueOdoText = it
                        validationError = null
                    },
                    label = { Text("Due Odometer (KM, optional)") },
                    placeholder = { Text("e.g. ${(currentOdometerKm.toInt() + 5000)}") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dueInDaysText,
                    onValueChange = {
                        dueInDaysText = it
                        validationError = null
                    },
                    label = { Text("Due In Days (optional)") },
                    placeholder = { Text("e.g. 30") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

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
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isEmpty()) {
                        validationError = "Please enter a reminder title."
                        return@Button
                    }
                    val dueOdo = if (dueOdoText.isBlank()) {
                        null
                    } else {
                        dueOdoText.trim().toDoubleOrNull()?.takeIf { it > 0.0 } ?: run {
                            validationError = "Enter a valid odometer reading."
                            return@Button
                        }
                    }
                    val dueDateMillis = if (dueInDaysText.isBlank()) {
                        null
                    } else {
                        val days = dueInDaysText.trim().toLongOrNull()
                        if (days == null || days < 0L) {
                            validationError = "Enter a valid number of days (>= 0)."
                            return@Button
                        }
                        LocalDate.now()
                            .plusDays(days)
                            .atStartOfDay(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli()
                    }
                    if (dueOdo == null && dueDateMillis == null) {
                        validationError = "Set a due odometer (KM) or due in days."
                        return@Button
                    }
                    onSave(selectedType, trimmedTitle, dueDateMillis, dueOdo)
                }
            ) {
                Text(if (isSaving) "Saving..." else "Save Reminder", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
