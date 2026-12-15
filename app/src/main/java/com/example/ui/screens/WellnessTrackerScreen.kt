package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.UserProfile
import com.example.model.WellnessLog
import com.example.model.WellnessMood
import com.example.ui.components.ActivityBarChart
import com.example.ui.components.CareLensCard
import com.example.ui.components.SampleDataNoticeChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.SleepTrendLineChart
import com.example.ui.components.UserEnteredBadge
import com.example.util.DateUtils
import com.example.util.StepCounterHelper
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WellnessTrackerScreen(
    profile: UserProfile?,
    wellnessLogs: List<WellnessLog>,
    stepSensorEnabled: Boolean,
    onToggleStepSensor: (Boolean) -> Unit,
    onSaveToday: (steps: Int, activeMinutes: Int, waterMl: Int, sleepHours: Double, mood: WellnessMood, notes: String) -> Unit,
    onQuickAddWater: (Int) -> Unit,
    onClearSampleData: () -> Unit
) {
    val context = LocalContext.current
    val stepHelper = remember(context) { StepCounterHelper(context) }
    val sessionSteps by if (stepSensorEnabled && stepHelper.isHardwareSensorAvailable) {
        stepHelper.observeSessionSteps().collectAsStateWithLifecycle(initialValue = 0)
    } else {
        remember { mutableStateOf(0) }
    }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToggleStepSensor(true)
    }

    val todayKey = DateUtils.todayKey()
    val todayLog = wellnessLogs.firstOrNull { it.dateKey == todayKey }

    var stepsInput by remember(todayLog?.steps) { mutableStateOf((todayLog?.steps ?: 6500L).toString()) }
    var activeInput by remember(todayLog?.activeMinutes) { mutableStateOf((todayLog?.activeMinutes ?: 35L).toString()) }
    var waterInput by remember(todayLog?.waterMl) { mutableStateOf((todayLog?.waterMl ?: 1750L).toString()) }
    var sleepSlider by remember(todayLog?.sleepHours) { mutableFloatStateOf((todayLog?.sleepHours ?: 7.5).toFloat()) }
    var selectedMood by remember(todayLog?.mood) { mutableStateOf(WellnessMood.fromRaw(todayLog?.mood)) }
    var notes by remember(todayLog?.notes) {
        mutableStateOf(if (todayLog?.sampleData == true) "" else todayLog?.notes.orEmpty())
    }

    LaunchedEffect(sessionSteps) {
        if (stepSensorEnabled && sessionSteps > 0) {
            val base = todayLog?.steps?.toInt() ?: 0
            stepsInput = (base + sessionSteps).toString()
        }
    }

    var chartRangeIndex by remember { mutableStateOf(0) } // 0 = Weekly, 1 = Monthly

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
                    androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wellness Tracker",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Monitor daily steps, physical activity, hydration, sleep, mood, and notes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (wellnessLogs.any { it.sampleData }) {
                        TextButton(onClick = onClearSampleData) {
                            Text("Clear Demo")
                        }
                    }
                }
            }

            // Sensor & Data Source Banner
            item {
                CareLensCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sensors,
                                contentDescription = "Step sensor",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            androidx.compose.foundation.layout.Column {
                                Text("Smartphone Step Sensor", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (stepHelper.isHardwareSensorAvailable) {
                                        if (stepSensorEnabled) "Active • Session delta: +$sessionSteps steps" else "Hardware step counter ready"
                                    } else {
                                        "Hardware step sensor unavailable on this device — manual entry enabled"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (stepHelper.isHardwareSensorAvailable) {
                            Switch(
                                checked = stepSensorEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        val perm = Manifest.permission.ACTIVITY_RECOGNITION
                                        if (ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED) {
                                            onToggleStepSensor(true)
                                        } else {
                                            activityPermissionLauncher.launch(perm)
                                        }
                                    } else {
                                        onToggleStepSensor(enable)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Today's Entry Card
            item {
                CareLensCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Today's Check-In ($todayKey)", style = MaterialTheme.typography.titleMedium)
                        if (todayLog?.sampleData == true) SampleDataNoticeChip()
                        else if (todayLog != null) UserEnteredBadge()
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = stepsInput,
                            onValueChange = { stepsInput = it.filter(Char::isDigit) },
                            label = { Text("Steps") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DirectionsWalk, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wellness_steps_input")
                        )
                        OutlinedTextField(
                            value = activeInput,
                            onValueChange = { activeInput = it.filter(Char::isDigit) },
                            label = { Text("Active Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wellness_active_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = waterInput,
                            onValueChange = { waterInput = it.filter(Char::isDigit) },
                            label = { Text("Water (ml)") },
                            leadingIcon = { Icon(Icons.Rounded.WaterDrop, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wellness_water_input")
                        )
                        OutlinedButton(onClick = {
                            val cur = waterInput.toIntOrNull() ?: 0
                            waterInput = (cur + 250).toString()
                            onQuickAddWater(250)
                        }) {
                            Text("+250ml")
                        }
                        OutlinedButton(onClick = {
                            val cur = waterInput.toIntOrNull() ?: 0
                            waterInput = (cur + 500).toString()
                            onQuickAddWater(500)
                        }) {
                            Text("+500ml")
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    val roundedSleep = ((sleepSlider * 2f).roundToInt() / 2.0)
                    Text(
                        text = "Sleep Duration: $roundedSleep hrs",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = sleepSlider,
                        onValueChange = { sleepSlider = it },
                        valueRange = 0f..14f,
                        steps = 27
                    )

                    Text("Mood", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WellnessMood.entries.forEach { mood ->
                            FilterChip(
                                selected = selectedMood == mood,
                                onClick = { selectedMood = mood },
                                label = { Text(mood.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Daily Wellness Notes") },
                        placeholder = { Text("Energy level, outdoor walk, meals, or sleep quality...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSaveToday(
                                stepsInput.toIntOrNull() ?: 0,
                                activeInput.toIntOrNull() ?: 0,
                                waterInput.toIntOrNull() ?: 0,
                                roundedSleep,
                                selectedMood,
                                notes
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("wellness_save_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Today's Wellness Log")
                    }
                }
            }

            // Weekly / Monthly Charts
            item {
                SectionHeader(
                    title = "Activity, Hydration & Sleep Trends",
                    subtitle = if (wellnessLogs.any { it.sampleData }) "Includes labeled sample demo days" else "Your logged wellness metrics"
                )
                Spacer(modifier = Modifier.height(8.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Weekly (7d)", "Monthly (30d)").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = chartRangeIndex == idx,
                            onClick = { chartRangeIndex = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                        ) {
                            Text(label)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val windowDays = if (chartRangeIndex == 0) 7 else 30
                val chartLogs = wellnessLogs.take(windowDays).reversed()
                val stepPoints = chartLogs.map {
                    val label = if (windowDays == 7) DateUtils.shortDayLabel(it.dateKey) else DateUtils.shortDateLabel(it.dateKey)
                    label to it.steps.toFloat()
                }
                val waterPoints = chartLogs.map {
                    val label = if (windowDays == 7) DateUtils.shortDayLabel(it.dateKey) else DateUtils.shortDateLabel(it.dateKey)
                    label to it.waterMl.toFloat()
                }
                val sleepPoints = chartLogs.map {
                    val label = if (windowDays == 7) DateUtils.shortDayLabel(it.dateKey) else DateUtils.shortDateLabel(it.dateKey)
                    label to it.sleepHours.toFloat()
                }

                CareLensCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Steps & Movement", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    ActivityBarChart(
                        values = stepPoints,
                        goalValue = (profile?.dailyStepGoal ?: 8000L).toFloat(),
                        unitLabel = "steps"
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                CareLensCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Daily Hydration (ml)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    ActivityBarChart(
                        values = waterPoints,
                        goalValue = (profile?.dailyWaterGoalMl ?: 2200L).toFloat(),
                        unitLabel = "ml",
                        barColor = MaterialTheme.colorScheme.secondary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                CareLensCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Sleep Duration (Hours)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    SleepTrendLineChart(
                        values = sleepPoints,
                        goalHours = (profile?.sleepGoalHours ?: 7.5).toFloat()
                    )
                }
            }
        }
    }
}
