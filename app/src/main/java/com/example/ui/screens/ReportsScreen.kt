package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Medication
import com.example.model.MedicationLog
import com.example.model.SymptomRecord
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WellnessDigest
import com.example.model.WellnessLog
import com.example.ui.components.ActivityBarChart
import com.example.ui.components.AdherenceRingGauge
import com.example.ui.components.AiObservationBadge
import com.example.ui.components.CareLensCard
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.SampleDataNoticeChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.SleepTrendLineChart
import com.example.ui.components.UserEnteredBadge
import com.example.util.DateUtils

@Composable
fun ReportsScreen(
    profile: UserProfile?,
    medications: List<Medication>,
    medicationLogs: List<MedicationLog>,
    symptoms: List<SymptomRecord>,
    wellnessLogs: List<WellnessLog>,
    weeklyDigestState: UiState<WellnessDigest>?,
    onRefreshDigest: () -> Unit,
    onExportPdf: (onUriReady: (android.net.Uri) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val recent7 = wellnessLogs.take(7).reversed()
    val avgSteps = if (recent7.isNotEmpty()) recent7.map { it.steps }.average().toInt() else 0
    val avgWater = if (recent7.isNotEmpty()) recent7.map { it.waterMl }.average().toInt() else 0
    val avgSleep = if (recent7.isNotEmpty()) recent7.map { it.sleepHours }.average() else 0.0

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Health Reports & Insights", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Distinguishes user records from on-device observations",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            onExportPdf { uri ->
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(Intent.EXTRA_SUBJECT, "CareLens Health Summary Report")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Health Report PDF"))
                            }
                        },
                        modifier = Modifier.testTag("reports_export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export PDF")
                    }
                }
            }

            // Personal Wellness Summary (User-Entered)
            item {
                CareLensCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserEnteredBadge()
                        if (recent7.any { it.sampleData }) SampleDataNoticeChip()
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Personal Wellness Summary (Last 7 Days)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Average Daily Steps: $avgSteps • Avg Hydration: ${avgWater}ml • Avg Sleep: ${"%.1f".format(avgSleep)} hrs/night",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tracked Medications: ${medications.size} • Symptom Records: ${symptoms.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // On-device Preventive Wellness Summary (Clearly Distinguished)
            item {
                CareLensCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AiObservationBadge()
                        OutlinedButton(
                            onClick = onRefreshDigest,
                            enabled = weeklyDigestState !is UiState.Loading,
                            modifier = Modifier.testTag("reports_ai_digest_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (weeklyDigestState is UiState.Success) "Refresh" else "Generate")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    when (weeklyDigestState) {
                        is UiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Summarizing weekly trends...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is UiState.Error -> {
                            Text(
                                text = weeklyDigestState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        is UiState.Success -> {
                            val d = weeklyDigestState.data
                            Text(d.headline, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(d.observation, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Actionable Tip: ${d.actionTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = d.encouragement,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        null -> {
                            Text(
                                text = "Tap Generate to create a non-diagnostic AI summary of your weekly movement, hydration, sleep, and medication adherence patterns.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Medication Adherence
            item {
                CareLensCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AdherenceRingGauge(percentage = adherencePct)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Medication Adherence", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (medicationLogs.isEmpty()) {
                                    "No dose logs recorded yet. Mark doses Taken or Missed in Reminders."
                                } else {
                                    "$takenCount of ${medicationLogs.size} logged doses marked Taken."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Activity, Hydration & Sleep Charts
            item {
                CareLensCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Weekly Activity Trend", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    ActivityBarChart(
                        values = recent7.map { DateUtils.shortDayLabel(it.dateKey) to it.steps.toFloat() },
                        goalValue = (profile?.dailyStepGoal ?: 8000L).toFloat(),
                        unitLabel = "steps"
                    )
                }
            }

            item {
                CareLensCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Weekly Hydration Trend", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    ActivityBarChart(
                        values = recent7.map { DateUtils.shortDayLabel(it.dateKey) to it.waterMl.toFloat() },
                        goalValue = (profile?.dailyWaterGoalMl ?: 2200L).toFloat(),
                        unitLabel = "ml",
                        barColor = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            item {
                CareLensCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Weekly Sleep Trend (Hours)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    SleepTrendLineChart(
                        values = recent7.map { DateUtils.shortDayLabel(it.dateKey) to it.sleepHours.toFloat() },
                        goalHours = (profile?.sleepGoalHours ?: 7.5).toFloat()
                    )
                }
            }

            // Symptom History & AI Separation
            item {
                SectionHeader(
                    title = "Symptom Log & On-device Observations",
                    subtitle = "Clearly separated for clinician review"
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (symptoms.isEmpty()) {
                    CareLensCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No symptom records logged.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        symptoms.take(5).forEach { sym ->
                            CareLensCard(modifier = Modifier.fillMaxWidth()) {
                                UserEnteredBadge()
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${sym.description} (Severity ${sym.severity}/10 • ${sym.duration})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = DateUtils.formatTimestamp(sym.createdAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (sym.aiSummary.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    AiObservationBadge()
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(sym.aiSummary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            item {
                MedicalDisclaimerBanner()
            }
        }
    }
}
