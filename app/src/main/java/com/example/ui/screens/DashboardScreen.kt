package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Medication
import com.example.model.MedicationLog
import com.example.model.MedicationLogStatus
import com.example.model.SymptomRecord
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WellnessDigest
import com.example.model.WellnessLog
import com.example.ui.components.AdherenceRingGauge
import com.example.ui.components.AiObservationBadge
import com.example.ui.components.CareLensCard
import com.example.ui.components.EmptyHealthState
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.SampleDataNoticeChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmergencyContainer
import com.example.ui.theme.OnEmergencyContainer
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.util.DateUtils
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    medications: List<Medication>,
    medicationLogs: List<MedicationLog>,
    symptoms: List<SymptomRecord>,
    wellnessLogs: List<WellnessLog>,
    weeklyDigestState: UiState<WellnessDigest>?,
    onNavigateScanner: () -> Unit,
    onNavigateSymptoms: () -> Unit,
    onNavigateAssistant: () -> Unit,
    onNavigateReports: () -> Unit,
    onNavigateMedications: () -> Unit,
    onNavigateWellness: () -> Unit,
    onLogDose: (Medication, String, MedicationLogStatus) -> Unit,
    onQuickAddWater: (Int) -> Unit,
    onRefreshDigest: () -> Unit,
    onClearSampleData: () -> Unit
) {
    val todayKey = DateUtils.todayKey()
    val todayWellness = wellnessLogs.firstOrNull { it.dateKey == todayKey } ?: wellnessLogs.firstOrNull()
    val firstName = profile?.displayName?.substringBefore(" ")?.ifBlank { "Friend" } ?: "Friend"

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greetingPrefix = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }

    val steps = todayWellness?.steps?.toInt() ?: 0
    val stepGoal = profile?.dailyStepGoal?.toInt()?.coerceAtLeast(1) ?: 8000
    val waterMl = todayWellness?.waterMl?.toInt() ?: 0
    val waterGoal = profile?.dailyWaterGoalMl?.toInt()?.coerceAtLeast(1) ?: 2200
    val sleepHours = todayWellness?.sleepHours ?: 0.0
    val sleepGoal = profile?.sleepGoalHours?.coerceAtLeast(1.0) ?: 7.5
    val activeMinutes = todayWellness?.activeMinutes?.toInt() ?: 0

    val stepsPct = (steps.toFloat() / stepGoal).coerceIn(0f, 1f)
    val waterPct = (waterMl.toFloat() / waterGoal).coerceIn(0f, 1f)
    val sleepPct = (sleepHours / sleepGoal).toFloat().coerceIn(0f, 1f)
    val readinessPct = (((stepsPct * 0.35f) + (waterPct * 0.30f) + (sleepPct * 0.35f)) * 100f).roundToInt()

    val hasAnySampleData = todayWellness?.sampleData == true ||
        medications.any { it.id.startsWith("sample_") } ||
        symptoms.any { it.id.startsWith("sample_") }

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
            // Greeting & Today's Wellness Summary Card
            item {
                CareLensCard(
                    containerColor = MaterialTheme.colorScheme.surface,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$greetingPrefix, $firstName",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Today's preventive health snapshot",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (hasAnySampleData) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SampleDataNoticeChip()
                                    TextButton(
                                        onClick = onClearSampleData,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("dashboard_clear_sample_button")
                                    ) {
                                        Text("Clear Demo", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AdherenceRingGauge(
                                percentage = readinessPct,
                                label = "Readiness"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryMetricTile(
                            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            label = "Steps",
                            value = "$steps",
                            sub = "of $stepGoal",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryMetricTile(
                            icon = Icons.Rounded.WaterDrop,
                            label = "Water",
                            value = "${waterMl}ml",
                            sub = "of ${waterGoal}ml",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryMetricTile(
                            icon = Icons.Rounded.Bedtime,
                            label = "Sleep",
                            value = "${"%.1f".format(sleepHours)}h",
                            sub = todayWellness?.mood ?: "Good",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Quick Actions (4 core actions)
            item {
                SectionHeader(title = "Quick Actions", subtitle = "Jump straight to care tools")
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionCard(
                        icon = Icons.Rounded.CameraAlt,
                        label = "Scan Medicine",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        testTag = "quick_action_scan_medicine",
                        onClick = onNavigateScanner,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.MonitorHeart,
                        label = "Record Symptoms",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        testTag = "quick_action_record_symptoms",
                        onClick = onNavigateSymptoms,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionCard(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "Health Assistant",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        testTag = "quick_action_ai_assistant",
                        onClick = onNavigateAssistant,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.Assessment,
                        label = "View Wellness Report",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        testTag = "quick_action_view_report",
                        onClick = onNavigateReports,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Daily Activity Overview + Instant +250ml Water
            item {
                SectionHeader(
                    title = "Daily Activity Overview",
                    actionText = "Track",
                    actionTestTag = "dashboard_track_wellness_button",
                    onActionClick = onNavigateWellness
                )
                Spacer(modifier = Modifier.height(10.dp))
                CareLensCard(modifier = Modifier.fillMaxWidth()) {
                    ActivityProgressRow(
                        label = "Movement Goal ($steps / $stepGoal steps)",
                        progress = stepsPct,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ActivityProgressRow(
                        label = "Hydration Goal ($waterMl / $waterGoal ml)",
                        progress = waterPct,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Active time today: $activeMinutes min",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { onQuickAddWater(250) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("dashboard_quick_water_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("250 ml Water", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Today's Medication Reminders
            item {
                SectionHeader(
                    title = "Medication Reminders",
                    subtitle = "User-entered schedules",
                    actionText = "Manage",
                    actionTestTag = "dashboard_manage_meds_button",
                    onActionClick = onNavigateMedications
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (medications.isEmpty()) {
                    EmptyHealthState(
                        icon = Icons.Rounded.Medication,
                        title = "No reminders scheduled",
                        description = "Add your prescribed medications or scan a bottle label to keep track.",
                        actionLabel = "Add Medicine",
                        onAction = onNavigateMedications
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        medications.take(3).forEach { med ->
                            val firstTime = med.reminderTimes.firstOrNull() ?: "Daily"
                            val todayLog = medicationLogs.firstOrNull {
                                it.medicationId == med.id && it.dateKey == todayKey
                            }
                            CareLensCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = med.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${med.strength.ifBlank { "Dose" }} • ${med.scheduleLabel} (${med.reminderTimes.joinToString(", ").ifBlank { firstTime }})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (todayLog != null) {
                                        val isTaken = todayLog.status == "taken"
                                        StatusBadge(
                                            label = MedicationLogStatus.fromRaw(todayLog.status).displayLabel,
                                            containerColor = if (isTaken) SuccessContainer else EmergencyContainer,
                                            contentColor = if (isTaken) Color(0xFF065F46) else OnEmergencyContainer,
                                            icon = if (isTaken) Icons.Rounded.CheckCircle else null
                                        )
                                    }
                                }
                                if (todayLog == null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onLogDose(med, firstTime, MedicationLogStatus.TAKEN) },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                                        ) {
                                            Text("Mark Taken")
                                        }
                                        OutlinedButton(
                                            onClick = { onLogDose(med, firstTime, MedicationLogStatus.MISSED) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Missed")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Symptom Records
            item {
                SectionHeader(
                    title = "Recent Symptom Records",
                    actionText = "Log New",
                    actionTestTag = "dashboard_log_symptom_button",
                    onActionClick = onNavigateSymptoms
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (symptoms.isEmpty()) {
                    EmptyHealthState(
                        icon = Icons.Rounded.MonitorHeart,
                        title = "No symptoms logged",
                        description = "Record symptoms by text or voice whenever you want to track how you feel."
                    )
                } else {
                    val latest = symptoms.first()
                    CareLensCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onNavigateSymptoms
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = latest.description,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusBadge(
                                label = "Severity ${latest.severity}/10",
                                containerColor = if (latest.emergencyEscalation) EmergencyContainer else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = if (latest.emergencyEscalation) OnEmergencyContainer else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${latest.duration} • ${DateUtils.formatTimestamp(latest.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (latest.aiSummary.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = latest.aiSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Preventive Health Insights (On-device summary or baseline)
            item {
                val fallbackInsight = buildString {
                    if (waterMl < waterGoal) {
                        append("You are ${waterGoal - waterMl} ml away from today's hydration target. ")
                    } else {
                        append("Great job hitting today's hydration goal! ")
                    }
                    if (sleepHours in 0.1..6.4) {
                        append("Sleep dipped below 6.5 hours — consider winding down 30 minutes earlier tonight.")
                    } else {
                        append("Consistency across sleep, hydration, and timely medication logs strengthens your weekly report.")
                    }
                }

                CareLensCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = "Health insight",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Preventive Health Insight",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (weeklyDigestState is UiState.Success) {
                            AiObservationBadge()
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    when (weeklyDigestState) {
                        is UiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Analyzing your 7-day wellness & adherence patterns...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        is UiState.Success -> {
                            val d = weeklyDigestState.data
                            Text(
                                text = d.headline,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = d.observation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Next step: ${d.actionTip}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        else -> {
                            Text(
                                text = fallbackInsight,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_wellness_companion),
                            contentDescription = "CareLens wellness emblem",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        OutlinedButton(
                            onClick = onRefreshDigest,
                            enabled = weeklyDigestState !is UiState.Loading,
                            modifier = Modifier.testTag("dashboard_ai_insight_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (weeklyDigestState is UiState.Success) "Refresh Wellness Insight" else "Generate Wellness Insight")
                        }
                    }
                }
            }

            item {
                MedicalDisclaimerBanner()
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    sub: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(82.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = containerColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(containerColor, containerColor.copy(alpha = 0.85f))
                    )
                )
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ActivityProgressRow(
    label: String,
    progress: Float,
    color: Color
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 500),
        label = "activityProgress"
    )
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round
        )
    }
}
