package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmergencyContainer
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.OnEmergencyContainer
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer
import kotlin.math.roundToInt

@Composable
fun CareLensCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val cardModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier
    }

    Card(
        modifier = cardModifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    actionTestTag: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionText != null && onActionClick != null) {
            Surface(
                onClick = onActionClick,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun StatusBadge(
    label: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MedicalDisclaimerBanner(
    text: String = "Preventive wellness companion only — not a substitute for professional medical diagnosis or treatment.",
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.HealthAndSafety,
                contentDescription = "Medical disclaimer",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun SampleDataNoticeChip() {
    StatusBadge(
        label = "Sample Demo Data",
        containerColor = WarningContainer,
        contentColor = Color(0xFF92400E),
        icon = Icons.Rounded.Info
    )
}

@Composable
fun UserEnteredBadge() {
    StatusBadge(
        label = "User Entered",
        containerColor = SuccessContainer,
        contentColor = Color(0xFF065F46)
    )
}

@Composable
fun AiObservationBadge() {
    StatusBadge(
        label = "On-device Observation (Non-Diagnostic)",
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    )
}

@Composable
fun FormattedHealthText(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    modifier: Modifier = Modifier
) {
    val annotated = remember(text) {
        buildAnnotatedString {
            val normalized = text
                .replace(Regex("(?m)^\\s*[*-]\\s+"), "• ")
                .replace(Regex("(?m)^#{1,3}\\s+(.+)$")) { match -> "**${match.groupValues[1]}**" }

            var idx = 0
            val boldPattern = Regex("\\*\\*(.+?)\\*\\*")
            for (match in boldPattern.findAll(normalized)) {
                if (match.range.first > idx) {
                    append(normalized.substring(idx, match.range.first))
                }
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(match.groupValues[1])
                }
                idx = match.range.last + 1
            }
            if (idx < normalized.length) {
                append(normalized.substring(idx))
            }
        }
    }
    Text(
        text = annotated,
        style = style,
        color = color,
        modifier = modifier
    )
}

@Composable
fun EmptyHealthState(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    CareLensCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ExplicitPermissionConsentDialog(
    title: String,
    description: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = "Privacy consent",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Text(text = description, style = MaterialTheme.typography.bodyMedium)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("consent_confirm_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("consent_dismiss_button")
            ) {
                Text("Not Now")
            }
        }
    )
}

@Composable
fun EmergencyEscalationBanner(
    visible: Boolean,
    emergencyContactPhone: String,
    onCallEmergency: () -> Unit,
    onCallContact: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("emergency_escalation_banner"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = EmergencyContainer),
            border = BorderStroke(1.5.dp, EmergencyRed)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Urgent Warning Signs Detected",
                    style = MaterialTheme.typography.titleMedium,
                    color = OnEmergencyContainer,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Your reported symptoms may require prompt medical evaluation. If you experience severe pain, trouble breathing, chest pressure, or sudden neurological changes, contact local emergency services immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnEmergencyContainer
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onCallEmergency,
                        colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed),
                        modifier = Modifier.testTag("call_emergency_button")
                    ) {
                        Text("Call Emergency (911)")
                    }
                    if (emergencyContactPhone.isNotBlank()) {
                        OutlinedButton(
                            onClick = onCallContact,
                            border = BorderStroke(1.dp, EmergencyRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OnEmergencyContainer)
                        ) {
                            Text("Call Contact")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityBarChart(
    values: List<Pair<String, Float>>,
    goalValue: Float,
    unitLabel: String = "",
    barColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val safeValues = values.ifEmpty { listOf("--" to 0f) }
    val maxVal = maxOf(safeValues.maxOf { it.second }, goalValue, 1f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val goalLineColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
    val selectedColor = MaterialTheme.colorScheme.tertiary

    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(safeValues) { animateTrigger = true }
    val animProgress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "barChartAnim"
    )
    var selectedIndex by remember(safeValues) { mutableStateOf<Int?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val activeIdx = selectedIndex?.takeIf { it in safeValues.indices }
            if (activeIdx != null) {
                val (lbl, valNum) = safeValues[activeIdx]
                StatusBadge(
                    label = "$lbl: ${valNum.roundToInt()} $unitLabel".trim(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            } else {
                Text(
                    text = "Tap any bar to inspect • Goal: ${goalValue.roundToInt()} $unitLabel".trim(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(safeValues) {
                    detectTapGestures { offset ->
                        val count = safeValues.size.coerceAtLeast(1)
                        val idx = ((offset.x / size.width) * count).toInt().coerceIn(0, count - 1)
                        selectedIndex = if (selectedIndex == idx) null else idx
                    }
                }
        ) {
            val count = safeValues.size
            val slotWidth = size.width / count.coerceAtLeast(1)
            val barWidth = (slotWidth * 0.52f).coerceIn(6.dp.toPx(), 28.dp.toPx())
            val topPad = 10.dp.toPx()
            val chartHeight = (size.height - topPad).coerceAtLeast(1f)

            val goalY = topPad + chartHeight * (1f - (goalValue / maxVal).coerceIn(0f, 1f))
            drawLine(
                color = goalLineColor,
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 1.5.dp.toPx()
            )

            safeValues.forEachIndexed { index, (_, value) ->
                val centerX = slotWidth * index + slotWidth / 2f
                val left = centerX - barWidth / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, topPad),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                val ratio = (value / maxVal).coerceIn(0f, 1f) * animProgress
                val barHeight = chartHeight * ratio
                if (barHeight > 0f) {
                    val fillColor = when {
                        selectedIndex == index -> selectedColor
                        value >= goalValue -> SuccessGreen
                        else -> barColor
                    }
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(left, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val step = if (safeValues.size > 10) (safeValues.size / 6).coerceAtLeast(1) else 1
            safeValues.forEachIndexed { index, (label, _) ->
                if (index % step == 0 || index == safeValues.lastIndex) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selectedIndex == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selectedIndex == index) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun SleepTrendLineChart(
    values: List<Pair<String, Float>>,
    goalHours: Float = 8f,
    lineColor: Color = MaterialTheme.colorScheme.secondary,
    modifier: Modifier = Modifier
) {
    val safeValues = values.ifEmpty { listOf("--" to 0f) }
    val maxHours = maxOf(safeValues.maxOf { it.second }, goalHours, 10f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val goalLineColor = SuccessGreen.copy(alpha = 0.55f)

    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(safeValues) { animateTrigger = true }
    val animProgress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "sleepChartAnim"
    )
    var selectedIndex by remember(safeValues) { mutableStateOf<Int?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val activeIdx = selectedIndex?.takeIf { it in safeValues.indices }
            if (activeIdx != null) {
                val (lbl, hrs) = safeValues[activeIdx]
                StatusBadge(
                    label = "$lbl: ${"%.1f".format(hrs)} hrs",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            } else {
                Text(
                    text = "Tap any point to inspect • Target: ${"%.1f".format(goalHours)} hrs",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .pointerInput(safeValues) {
                    detectTapGestures { offset ->
                        val count = safeValues.size.coerceAtLeast(1)
                        val idx = if (count == 1) 0 else {
                            ((offset.x / size.width) * (count - 1) + 0.5f).toInt().coerceIn(0, count - 1)
                        }
                        selectedIndex = if (selectedIndex == idx) null else idx
                    }
                }
        ) {
            val h = size.height
            val w = size.width
            val padY = 12.dp.toPx()
            val usableH = (h - padY * 2).coerceAtLeast(1f)

            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                val y = padY + usableH * frac
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val goalY = padY + usableH * (1f - (goalHours / maxHours).coerceIn(0f, 1f))
            drawLine(
                color = goalLineColor,
                start = Offset(0f, goalY),
                end = Offset(w, goalY),
                strokeWidth = 1.5.dp.toPx()
            )

            if (safeValues.size == 1) {
                val y = padY + usableH * (1f - ((safeValues[0].second / maxHours) * animProgress).coerceIn(0f, 1f))
                drawCircle(color = lineColor, radius = 5.dp.toPx(), center = Offset(w / 2f, y))
                return@Canvas
            }

            val stepX = w / (safeValues.size - 1).coerceAtLeast(1)
            val points = safeValues.mapIndexed { idx, (_, hrs) ->
                val x = idx * stepX
                val y = padY + usableH * (1f - ((hrs / maxHours) * animProgress).coerceIn(0f, 1f))
                Offset(x, y)
            }

            val fillPath = Path().apply {
                moveTo(points.first().x, h)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, h)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent),
                    startY = padY,
                    endY = h
                )
            )

            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    lineTo(points[i].x, points[i].y)
                }
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            points.forEachIndexed { idx, pt ->
                val isSelected = selectedIndex == idx
                drawCircle(color = Color.White, radius = if (isSelected) 7.dp.toPx() else 5.dp.toPx(), center = pt)
                drawCircle(
                    color = if (isSelected) SuccessGreen else lineColor,
                    radius = if (isSelected) 5.dp.toPx() else 3.5.dp.toPx(),
                    center = pt
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val step = if (safeValues.size > 10) (safeValues.size / 6).coerceAtLeast(1) else 1
            safeValues.forEachIndexed { index, (label, _) ->
                if (index % step == 0 || index == safeValues.lastIndex) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selectedIndex == index) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selectedIndex == index) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
fun AdherenceRingGauge(
    percentage: Int,
    label: String = "Adherence",
    modifier: Modifier = Modifier
) {
    val clamped = percentage.coerceIn(0, 100)
    val animatedSweep by animateFloatAsState(
        targetValue = 360f * (clamped / 100f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "ringGaugeAnim"
    )
    val ringColor = when {
        clamped >= 80 -> SuccessGreen
        clamped >= 50 -> WarningAmber
        else -> MaterialTheme.colorScheme.secondary
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier.size(88.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(88.dp)) {
            val stroke = 9.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
