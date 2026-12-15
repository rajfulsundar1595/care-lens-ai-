package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.SymptomAiAnalysis
import com.example.model.SymptomRecord
import com.example.model.UiState
import com.example.ui.components.AiObservationBadge
import com.example.ui.components.CareLensCard
import com.example.ui.components.EmergencyEscalationBanner
import com.example.ui.components.EmptyHealthState
import com.example.ui.components.ExplicitPermissionConsentDialog
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.UserEnteredBadge
import com.example.ui.theme.EmergencyContainer
import com.example.ui.theme.OnEmergencyContainer
import com.example.util.DateUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SymptomCheckerScreen(
    voiceConsentGranted: Boolean,
    emergencyContactPhone: String,
    symptoms: List<SymptomRecord>,
    analysisState: UiState<SymptomAiAnalysis>?,
    onGrantVoiceConsent: () -> Unit,
    onAnalyzeAndSave: (description: String, duration: String, severity: Int, notes: String, source: String) -> Unit,
    onDeleteSymptom: (String) -> Unit,
    onDiscussWithAssistant: (String) -> Unit
) {
    val context = LocalContext.current
    var description by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("Today") }
    var severity by remember { mutableFloatStateOf(4f) }
    var notes by remember { mutableStateOf("") }
    var inputSource by remember { mutableStateOf("text") }
    var showVoiceConsent by remember { mutableStateOf(false) }
    var voiceNote by remember { mutableStateOf<String?>(null) }

    val durationOptions = listOf("Just started", "Today", "2-3 days", "1 week", "2+ weeks")
    val quickSymptoms = listOf("Headache", "Sore throat", "Fatigue", "Mild fever", "Nausea", "Dizziness")

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                description = if (description.isBlank()) spoken else "$description $spoken"
                inputSource = "voice"
                voiceNote = null
            }
        }
    }

    fun startSpeechRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Describe your symptoms clearly")
        }
        try {
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            voiceNote = "Speech recognition service is unavailable on this device. Please type your symptoms."
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startSpeechRecognition()
        else voiceNote = "Microphone permission denied. You can still type your symptoms below."
    }

    fun handleVoiceTap() {
        if (!voiceConsentGranted) {
            showVoiceConsent = true
            return
        }
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasPerm) startSpeechRecognition()
        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    if (showVoiceConsent) {
        ExplicitPermissionConsentDialog(
            title = "Microphone Privacy Consent",
            description = "CareLens uses your microphone only when you tap Voice Input to transcribe spoken symptoms into text.",
            confirmLabel = "Allow Microphone",
            onConfirm = {
                showVoiceConsent = false
                onGrantVoiceConsent()
                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                if (hasPerm) startSpeechRecognition()
                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onDismiss = { showVoiceConsent = false }
        )
    }

    val activeEmergency = (analysisState as? UiState.Success)?.data?.emergencyEscalation == true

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
            Text(
                text = "Symptom Guide",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Log how you feel by text or voice to receive structured, non-diagnostic health information and warning-sign guidance.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            EmergencyEscalationBanner(
                visible = activeEmergency,
                emergencyContactPhone = emergencyContactPhone,
                onCallEmergency = {
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:911"))
                    context.startActivity(dialIntent)
                },
                onCallContact = {
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$emergencyContactPhone"))
                    context.startActivity(dialIntent)
                }
            )
        }

        item {
            CareLensCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        description = it
                        inputSource = "text"
                    },
                    label = { Text("Describe your symptoms *") },
                    placeholder = { Text("e.g., Mild sore throat and fatigue since yesterday evening") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("symptom_description_input")
                )

                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickSymptoms.forEach { tag ->
                        AssistChip(
                            onClick = {
                                description = if (description.isBlank()) tag else "$description, ${tag.lowercase()}"
                                inputSource = "text"
                            },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { handleVoiceTap() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("symptom_voice_button")
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Record Symptoms by Voice")
                }

                if (!voiceNote.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = voiceNote.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Duration", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    durationOptions.forEach { opt ->
                        FilterChip(
                            selected = duration == opt,
                            onClick = { duration = opt },
                            label = { Text(opt) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                val sevInt = severity.roundToInt()
                val sevCategory = when {
                    sevInt <= 3 -> "Mild"
                    sevInt <= 6 -> "Moderate"
                    else -> "Severe"
                }
                Text(
                    text = "Severity: $sevInt / 10 ($sevCategory)",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = severity,
                    onValueChange = { severity = it },
                    valueRange = 1f..10f,
                    steps = 8,
                    modifier = Modifier.testTag("symptom_severity_slider")
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Optional Notes (triggers, medications taken, vitals)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        onAnalyzeAndSave(description, duration, sevInt, notes, inputSource)
                    },
                    enabled = description.isNotBlank() && analysisState !is UiState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("symptom_submit_button")
                ) {
                    if (analysisState is UiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Summarizing Symptoms...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyze & Save Symptom")
                    }
                }
            }
        }

        when (analysisState) {
            is UiState.Error -> {
                item {
                    Surface(shape = RoundedCornerShape(16.dp), color = EmergencyContainer) {
                        Text(
                            text = analysisState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnEmergencyContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val res = analysisState.data
                item {
                    CareLensCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("symptom_analysis_card"),
                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                    ) {
                        AiObservationBadge()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Symptom Summary", style = MaterialTheme.typography.titleMedium)
                        Text(res.summary, style = MaterialTheme.typography.bodyMedium)

                        if (res.possibleExplanations.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Possible General Explanations (Non-Diagnostic)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            res.possibleExplanations.forEach { item ->
                                Text("• $item", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        if (res.warningSigns.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Warning Signs to Watch For",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            res.warningSigns.forEach { item ->
                                Text("• $item", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        if (res.recommendedNextSteps.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Recommended Next Steps",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            res.recommendedNextSteps.forEach { item ->
                                Text("• $item", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("When to Seek Medical Attention", style = MaterialTheme.typography.titleSmall)
                        Text(res.whenToSeekCare, style = MaterialTheme.typography.bodySmall)

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                onDiscussWithAssistant(
                                    "I logged these symptoms: \"$description\" (duration: $duration, severity: ${severity.roundToInt()}/10). What questions should I prepare for a healthcare visit and what self-care comfort measures are safe?"
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("symptom_discuss_assistant_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Discuss with Health Assistant")
                        }
                    }
                }
            }

            else -> Unit
        }

        item {
            SectionHeader(title = "Symptom History", subtitle = "${symptoms.size} recorded entries")
        }

        if (symptoms.isEmpty()) {
            item {
                EmptyHealthState(
                    icon = Icons.Rounded.MonitorHeart,
                    title = "No symptom history yet",
                    description = "Entries you record above appear here with timestamps and on-device summaries."
                )
            }
        } else {
            items(symptoms, key = { it.id }) { record ->
                CareLensCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UserEnteredBadge()
                            StatusBadge(
                                label = "Severity ${record.severity}/10",
                                containerColor = if (record.emergencyEscalation) EmergencyContainer else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (record.emergencyEscalation) OnEmergencyContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { onDeleteSymptom(record.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete symptom record")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(record.description, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${record.duration} • Source: ${record.inputSource} • ${DateUtils.formatTimestamp(record.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (record.aiSummary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "On-device Summary: ${record.aiSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        item {
            MedicalDisclaimerBanner(
                text = "CareLens never diagnoses diseases. Always consult a licensed clinician for medical advice."
            )
        }
        }
    }
}
