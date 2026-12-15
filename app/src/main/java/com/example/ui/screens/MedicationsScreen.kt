package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.Medication
import com.example.model.MedicationLog
import com.example.model.MedicationLogStatus
import com.example.ui.components.AdherenceRingGauge
import com.example.ui.components.CareLensCard
import com.example.ui.components.EmptyHealthState
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmergencyContainer
import com.example.ui.theme.OnEmergencyContainer
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.util.DateUtils
import com.example.util.MedicationReminderScheduler

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicationsScreen(
    medications: List<Medication>,
    medicationLogs: List<MedicationLog>,
    onAddMedication: (name: String, ingredient: String, strength: String, schedule: String, times: List<String>, instructions: String, warnings: String) -> Unit,
    onUpdateMedication: (id: String, name: String, ingredient: String, strength: String, schedule: String, times: List<String>, instructions: String, warnings: String, enabled: Boolean) -> Unit,
    onToggleReminder: (String, Boolean) -> Unit,
    onDeleteMedication: (String) -> Unit,
    onLogDose: (Medication, String, MedicationLogStatus) -> Unit
) {
    val context = LocalContext.current
    var showEditorFor by remember { mutableStateOf<Medication?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var hasNotifPerm by remember {
        mutableStateOf(MedicationReminderScheduler.hasNotificationPermission(context))
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    if (isCreatingNew || showEditorFor != null) {
        MedicationEditorDialog(
            existing = showEditorFor,
            onDismiss = {
                isCreatingNew = false
                showEditorFor = null
            },
            onSave = { name, ingredient, strength, schedule, times, instructions, warnings ->
                val editing = showEditorFor
                if (editing == null) {
                    onAddMedication(name, ingredient, strength, schedule, times, instructions, warnings)
                } else {
                    onUpdateMedication(
                        editing.id,
                        name,
                        ingredient,
                        strength,
                        schedule,
                        times,
                        instructions,
                        warnings,
                        editing.remindersEnabled
                    )
                }
                isCreatingNew = false
                showEditorFor = null
            }
        )
    }

    val takenCount = medicationLogs.count { it.status == "taken" }
    val adherencePct = if (medicationLogs.isNotEmpty()) (takenCount * 100 / medicationLogs.size) else 100

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Medication Reminders", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Manage prescribed schedules and dose logs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { isCreatingNew = true },
                        modifier = Modifier.testTag("medications_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Medicine")
                    }
                }
            }

            // Notification Status + Adherence Summary Card
            item {
                CareLensCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AdherenceRingGauge(percentage = adherencePct)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${medications.count { it.remindersEnabled }} Active Reminders",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (hasNotifPerm) {
                                    "Daily local reminder notifications are enabled."
                                } else {
                                    "Allow notification permission so daily dose alerts appear on your device."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    OutlinedButton(
                                        onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                                    ) {
                                        Text("Enable Alerts")
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            val sampleMed = medications.firstOrNull()
                                            MedicationReminderScheduler.showReminderNotification(
                                                context = context,
                                                notificationId = 9999,
                                                medName = sampleMed?.name ?: "CareLens Demo",
                                                scheduleLabel = sampleMed?.scheduleLabel ?: "Test reminder alert",
                                                timeLabel = sampleMed?.reminderTimes?.firstOrNull() ?: "Now"
                                            )
                                        },
                                        modifier = Modifier.testTag("medications_test_notification_button")
                                    ) {
                                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Test Alert")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                MedicalDisclaimerBanner(
                    text = "Dosage schedules are strictly user-entered from your prescription or clinician. CareLens never invents a schedule."
                )
            }

            if (medications.isEmpty()) {
                item {
                    EmptyHealthState(
                        icon = Icons.Rounded.Medication,
                        title = "No medications added",
                        description = "Tap Add Medicine to enter your prescribed schedule and reminder times.",
                        actionLabel = "Add First Medicine",
                        onAction = { isCreatingNew = true }
                    )
                }
            } else {
                items(medications, key = { it.id }) { med ->
                    val todayKey = DateUtils.todayKey()
                    val times = med.reminderTimes.ifEmpty { listOf("08:00") }

                    CareLensCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(med.name, style = MaterialTheme.typography.titleMedium)
                                if (med.activeIngredient.isNotBlank() || med.strength.isNotBlank()) {
                                    Text(
                                        text = listOf(med.activeIngredient, med.strength)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Switch(
                                checked = med.remindersEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && !hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    onToggleReminder(med.id, enabled)
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Schedule: ${med.scheduleLabel}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Source: ${med.source}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (med.instructions.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = med.instructions,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Per-dose logging for every scheduled reminder time today
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            times.forEach { slotTime ->
                                val slotLog = medicationLogs.firstOrNull {
                                    it.medicationId == med.id && it.dateKey == todayKey && it.scheduledTime == slotTime
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = slotTime,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.width(54.dp)
                                    )
                                    Button(
                                        onClick = { onLogDose(med, slotTime, MedicationLogStatus.TAKEN) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (slotLog?.status == "taken") SuccessGreen else MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (slotLog?.status == "taken") "Taken" else "Mark Taken")
                                    }
                                    OutlinedButton(
                                        onClick = { onLogDose(med, slotTime, MedicationLogStatus.MISSED) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (slotLog?.status == "missed") "Logged Missed" else "Missed")
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(onClick = { showEditorFor = med }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit medication")
                            }
                            IconButton(onClick = {
                                MedicationReminderScheduler.cancelMedicationReminders(context, med)
                                onDeleteMedication(med.id)
                            }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete medication")
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Medication History", subtitle = "${medicationLogs.size} dose logs")
            }

            if (medicationLogs.isEmpty()) {
                item {
                    CareLensCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Dose history appears here when you mark medications Taken or Missed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(medicationLogs.take(20), key = { it.id }) { log ->
                    val isTaken = log.status == "taken"
                    CareLensCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.medicationName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${log.dateKey} at ${log.scheduledTime}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(
                                label = MedicationLogStatus.fromRaw(log.status).displayLabel,
                                containerColor = if (isTaken) SuccessContainer else EmergencyContainer,
                                contentColor = if (isTaken) Color(0xFF065F46) else OnEmergencyContainer,
                                icon = if (isTaken) Icons.Rounded.CheckCircle else null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MedicationEditorDialog(
    existing: Medication?,
    onDismiss: () -> Unit,
    onSave: (name: String, ingredient: String, strength: String, schedule: String, times: List<String>, instructions: String, warnings: String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var ingredient by remember { mutableStateOf(existing?.activeIngredient.orEmpty()) }
    var strength by remember { mutableStateOf(existing?.strength.orEmpty()) }
    var schedule by remember { mutableStateOf(existing?.scheduleLabel.orEmpty()) }
    var timesText by remember { mutableStateOf(existing?.reminderTimes?.joinToString(", ").orEmpty().ifBlank { "08:00" }) }
    var instructions by remember { mutableStateOf(existing?.instructions.orEmpty()) }
    var warnings by remember { mutableStateOf(existing?.safetyWarnings.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Medication" else "Edit Medication") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Medicine Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("med_dialog_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = strength,
                        onValueChange = { strength = it },
                        label = { Text("Strength") },
                        placeholder = { Text("500 mg") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ingredient,
                        onValueChange = { ingredient = it },
                        label = { Text("Ingredient") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text("Prescribed Schedule *") },
                    placeholder = { Text("Once daily after breakfast") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("med_dialog_schedule_input")
                )
                OutlinedTextField(
                    value = timesText,
                    onValueChange = { timesText = it },
                    label = { Text("Reminder Time(s)") },
                    placeholder = { Text("08:00, 20:00") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Label Instructions") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = warnings,
                    onValueChange = { warnings = it },
                    label = { Text("Safety Notes") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val times = timesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(
                        name,
                        ingredient,
                        strength,
                        schedule,
                        times.ifEmpty { listOf("08:00") },
                        instructions,
                        warnings
                    )
                },
                enabled = name.isNotBlank() && schedule.isNotBlank(),
                modifier = Modifier.testTag("med_dialog_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
