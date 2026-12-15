package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.UserProfile
import com.example.ui.components.CareLensCard
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.theme.EmergencyRed

@Composable
fun ProfileSettingsScreen(
    profile: UserProfile?,
    isDeletingRecords: Boolean,
    onSaveProfile: (
        displayName: String,
        age: Int,
        wellnessGoal: String,
        dailyStepGoal: Int,
        dailyWaterGoalMl: Int,
        sleepGoalHours: Double,
        emergencyName: String,
        emergencyPhone: String,
        cameraConsent: Boolean,
        voiceConsent: Boolean,
        shareAnalyticsWithAi: Boolean,
        darkMode: Boolean
    ) -> Unit,
    onShowWelcomeOverview: () -> Unit,
    onClearSampleData: () -> Unit,
    onDeleteAllRecords: () -> Unit
) {
    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var ageText by remember(profile?.age) { mutableStateOf((profile?.age ?: 30L).toString()) }
    var wellnessGoal by remember(profile?.wellnessGoal) { mutableStateOf(profile?.wellnessGoal.orEmpty()) }
    var stepGoalText by remember(profile?.dailyStepGoal) { mutableStateOf((profile?.dailyStepGoal ?: 8000L).toString()) }
    var waterGoalText by remember(profile?.dailyWaterGoalMl) { mutableStateOf((profile?.dailyWaterGoalMl ?: 2200L).toString()) }
    var sleepGoalText by remember(profile?.sleepGoalHours) { mutableStateOf((profile?.sleepGoalHours ?: 7.5).toString()) }
    var emergencyName by remember(profile?.emergencyContactName) { mutableStateOf(profile?.emergencyContactName.orEmpty()) }
    var emergencyPhone by remember(profile?.emergencyContactPhone) { mutableStateOf(profile?.emergencyContactPhone.orEmpty()) }

    var cameraConsent by remember(profile?.cameraConsentGranted) { mutableStateOf(profile?.cameraConsentGranted ?: false) }
    var voiceConsent by remember(profile?.voiceConsentGranted) { mutableStateOf(profile?.voiceConsentGranted ?: false) }
    var shareWithAi by remember(profile?.shareAnalyticsWithAi) { mutableStateOf(profile?.shareAnalyticsWithAi ?: true) }
    var darkMode by remember(profile?.darkModeEnabled) { mutableStateOf(profile?.darkModeEnabled ?: false) }

    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete All Health Records?") },
            text = {
                Text(
                    "This permanently erases your local CareLens profile, medication reminders, adherence logs, symptom history, wellness logs, and assistant chat messages from this device. This cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAllRecords()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed),
                    modifier = Modifier.testTag("confirm_delete_records_button")
                ) {
                    Text("Permanently Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        item {
            Text("Profile & Privacy Settings", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Stored privately on this device — no sign-in required",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Personal Profile & Goals
        item {
            CareLensCard(modifier = Modifier.fillMaxWidth()) {
                Text("Personal Profile & Wellness Targets", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter(Char::isDigit) },
                        label = { Text("Age") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sleepGoalText,
                        onValueChange = { sleepGoalText = it },
                        label = { Text("Sleep Goal (hrs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stepGoalText,
                        onValueChange = { stepGoalText = it.filter(Char::isDigit) },
                        label = { Text("Daily Step Goal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = waterGoalText,
                        onValueChange = { waterGoalText = it.filter(Char::isDigit) },
                        label = { Text("Water Goal (ml)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = wellnessGoal,
                    onValueChange = { wellnessGoal = it },
                    label = { Text("Wellness Focus") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Emergency Contact
        item {
            CareLensCard(modifier = Modifier.fillMaxWidth()) {
                Text("Emergency Contact", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Quick-dial option shown during Symptom Checker urgent escalation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = emergencyName,
                    onValueChange = { emergencyName = it },
                    label = { Text("Contact Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = emergencyPhone,
                    onValueChange = { emergencyPhone = it },
                    label = { Text("Phone Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Privacy & Consent Controls
        item {
            CareLensCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Privacy & Device Permissions", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))

                SettingsToggleRow(
                    title = "Camera Scanning Consent",
                    subtitle = "Allow Medicine Scanner to capture bottle labels",
                    checked = cameraConsent,
                    onCheckedChange = { cameraConsent = it }
                )
                SettingsToggleRow(
                    title = "Microphone Voice Consent",
                    subtitle = "Allow voice transcription for symptoms and assistant",
                    checked = voiceConsent,
                    onCheckedChange = { voiceConsent = it }
                )
                SettingsToggleRow(
                    title = "Share Wellness Context with Offline Assistant",
                    subtitle = "Uses your health logs locally to tailor general wellness guidance",
                    checked = shareWithAi,
                    onCheckedChange = { shareWithAi = it }
                )
                SettingsToggleRow(
                    title = "Dark Appearance",
                    subtitle = "Switch between light clinical and dark mode",
                    checked = darkMode,
                    onCheckedChange = { darkMode = it }
                )

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveProfile(
                            displayName,
                            ageText.toIntOrNull() ?: 30,
                            wellnessGoal,
                            stepGoalText.toIntOrNull() ?: 8000,
                            waterGoalText.toIntOrNull() ?: 2200,
                            sleepGoalText.toDoubleOrNull() ?: 7.5,
                            emergencyName,
                            emergencyPhone,
                            cameraConsent,
                            voiceConsent,
                            shareWithAi,
                            darkMode
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_save_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Profile & Preferences")
                }
            }
        }

        // Data & Welcome Actions
        item {
            CareLensCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onShowWelcomeOverview,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_welcome_overview_button")
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View Welcome Overview")
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onClearSampleData,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_clear_sample_button")
                ) {
                    Text("Clear Sample Demo Data Only")
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { showDeleteConfirm = true },
                    enabled = !isDeletingRecords,
                    colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_delete_records_button")
                ) {
                    if (isDeletingRecords) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onError)
                    } else {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete All Local Health Records")
                }
            }
        }

        item { MedicalDisclaimerBanner() }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
