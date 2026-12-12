package com.example.ui.tracker.charts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.settings.TrackerChartMetric
import com.example.ui.tracker.ActivityRange
import com.example.ui.tracker.BarChartPoint
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReadingBarChart(
    points: List<BarChartPoint>,
    range: ActivityRange,
    metric: TrackerChartMetric,
    dailyTargetValue: Int,
    showGoalLine: Boolean,
    onSelectRange: (ActivityRange) -> Unit,
    onSelectMetric: (TrackerChartMetric) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAmoled = MaterialTheme.colorScheme.background == Color.Black
    val containerColor = if (isAmoled) Color(0xFF0F0F0F) else MaterialTheme.colorScheme.surfaceContainerLow

    var selectedIndex by remember(points, range, metric) { mutableIntStateOf(-1) }
    val textMeasurer = rememberTextMeasurer()

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    val values = remember(points, metric) {
        points.map { if (metric == TrackerChartMetric.MINUTES) it.minutes else it.pages }
    }
    val showTargetOverlay = showGoalLine && range != ActivityRange.TWELVE_MONTHS && dailyTargetValue > 0
    val averageValue = remember(values) {
        if (values.isEmpty()) 0f else values.average().toFloat()
    }
    val maxVal = remember(values, dailyTargetValue, showTargetOverlay) {
        val rawMax = values.maxOrNull() ?: 0
        val withGoal = if (showTargetOverlay) max(rawMax, dailyTargetValue) else rawMax
        max(withGoal, 4)
    }

    val animFraction by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 480),
        label = "barChartReveal"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("reading_bar_chart_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reading Activity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (metric == TrackerChartMetric.MINUTES) "Minutes" else "Pages",
                    style = MaterialTheme.typography.labelMedium,
                    color = primaryColor,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Range & Metric switchers
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActivityRange.entries.forEach { option ->
                        FilterChip(
                            selected = range == option,
                            onClick = { onSelectRange(option) },
                            label = { Text(option.label, fontSize = 12.sp) },
                            modifier = Modifier.testTag("bar_range_${option.name}")
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(TrackerChartMetric.PAGES, TrackerChartMetric.MINUTES).forEach { m ->
                        FilterChip(
                            selected = metric == m,
                            onClick = { onSelectMetric(m) },
                            label = { Text(m.displayName, fontSize = 12.sp) },
                            modifier = Modifier.testTag("bar_metric_${m.name}")
                        )
                    }
                }
            }

            // Floating Inspection Tooltip
            val inspected = points.getOrNull(selectedIndex)
            AnimatedVisibility(visible = inspected != null) {
                if (inspected != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .testTag("bar_chart_tooltip")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = inspected.fullDateLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${inspected.pages} pages • ${inspected.minutes} min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            if (inspected.isGoalMet) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = primaryColor
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.height(14.dp)
                                        )
                                        Text(
                                            text = "Goal Met",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Custom Canvas Bar Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(188.dp)
            ) {
                val leftPadDp = 34.dp
                val bottomPadDp = 24.dp
                val topPadDp = 10.dp

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(points) {
                            if (points.isEmpty()) return@pointerInput
                            val leftPadPx = leftPadDp.toPx()
                            fun updateSelection(xPx: Float) {
                                val chartWidth = (size.width - leftPadPx).coerceAtLeast(1f)
                                val relX = (xPx - leftPadPx).coerceIn(0f, chartWidth - 0.01f)
                                val idx = ((relX / chartWidth) * points.size).toInt().coerceIn(0, points.lastIndex)
                                selectedIndex = idx
                            }
                            detectTapGestures { offset -> updateSelection(offset.x) }
                        }
                        .pointerInput(points) {
                            if (points.isEmpty()) return@pointerInput
                            val leftPadPx = leftPadDp.toPx()
                            fun updateSelection(xPx: Float) {
                                val chartWidth = (size.width - leftPadPx).coerceAtLeast(1f)
                                val relX = (xPx - leftPadPx).coerceIn(0f, chartWidth - 0.01f)
                                val idx = ((relX / chartWidth) * points.size).toInt().coerceIn(0, points.lastIndex)
                                selectedIndex = idx
                            }
                            detectHorizontalDragGestures(
                                onDragStart = { offset -> updateSelection(offset.x) },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    updateSelection(change.position.x)
                                }
                            )
                        }
                ) {
                    val leftPad = leftPadDp.toPx()
                    val bottomPad = bottomPadDp.toPx()
                    val topPad = topPadDp.toPx()
                    val chartW = (size.width - leftPad).coerceAtLeast(1f)
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                    val baseLineY = topPad + chartH

                    // Y-axis gridlines (0, 50%, 100%)
                    val ySteps = listOf(0, (maxVal / 2f).roundToInt(), maxVal)
                    ySteps.forEachIndexed { i, value ->
                        val frac = i / 2f
                        val y = baseLineY - frac * chartH
                        drawLine(
                            color = gridColor,
                            start = Offset(leftPad, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawAxisText(
                            measurer = textMeasurer,
                            text = value.toString(),
                            x = 0f,
                            y = y - 8.dp.toPx(),
                            color = labelColor
                        )
                    }

                    // Bars
                    if (points.isNotEmpty()) {
                        val slotW = chartW / points.size.toFloat()
                        val barW = (slotW * 0.56f).coerceIn(4.dp.toPx(), 26.dp.toPx())
                        val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())

                        points.forEachIndexed { idx, pt ->
                            val rawValue = if (metric == TrackerChartMetric.MINUTES) pt.minutes else pt.pages
                            val barFrac = (rawValue.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * animFraction
                            val barH = (barFrac * chartH).coerceAtLeast(if (rawValue > 0) 3.dp.toPx() else 0f)
                            val barX = leftPad + idx * slotW + (slotW - barW) / 2f
                            val barY = baseLineY - barH

                            val isSelected = idx == selectedIndex
                            val barColor = when {
                                isSelected -> onSurfaceColor
                                pt.isGoalMet -> primaryColor
                                rawValue > 0 -> primaryColor.copy(alpha = 0.58f)
                                else -> labelColor.copy(alpha = 0.16f)
                            }

                            if (barH > 0f) {
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(barX, barY),
                                    size = Size(barW, barH),
                                    cornerRadius = corner
                                )
                            } else {
                                // subtle baseline tick for 0-value day
                                drawRoundRect(
                                    color = labelColor.copy(alpha = 0.18f),
                                    topLeft = Offset(barX, baseLineY - 2.dp.toPx()),
                                    size = Size(barW, 2.dp.toPx()),
                                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                                )
                            }

                            if (pt.shortLabel.isNotBlank()) {
                                val textRes = textMeasurer.measure(
                                    text = pt.shortLabel,
                                    style = TextStyle(fontSize = 10.sp, color = labelColor)
                                )
                                val labelX = (barX + barW / 2f - textRes.size.width / 2f)
                                    .coerceIn(leftPad, size.width - textRes.size.width)
                                drawText(
                                    textLayoutResult = textRes,
                                    topLeft = Offset(labelX, baseLineY + 5.dp.toPx())
                                )
                            }
                        }
                    }

                    // Average horizontal subtle dashed line
                    if (averageValue > 0f) {
                        val avgY = baseLineY - (averageValue / maxVal.toFloat()).coerceIn(0f, 1f) * chartH
                        drawLine(
                            color = secondaryColor.copy(alpha = 0.7f),
                            start = Offset(leftPad, avgY),
                            end = Offset(size.width, avgY),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        )
                    }

                    // Goal target dashed line
                    if (showTargetOverlay) {
                        val goalY = baseLineY - (dailyTargetValue.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * chartH
                        drawLine(
                            color = tertiaryColor,
                            start = Offset(leftPad, goalY),
                            end = Offset(size.width, goalY),
                            strokeWidth = 1.6.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    }
                }
            }

            // Compact Legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem(color = primaryColor, label = "Goal met")
                if (showTargetOverlay) {
                    LegendItem(color = tertiaryColor, label = "Target ($dailyTargetValue)")
                }
                if (averageValue > 0f) {
                    LegendItem(color = secondaryColor, label = "Avg (${averageValue.roundToInt()})")
                }
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Canvas(modifier = Modifier.height(8.dp).padding(end = 2.dp)) {
            drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(4.dp.toPx(), size.height / 2f))
        }
        Spacer(modifier = Modifier.padding(start = 2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAxisText(
    measurer: TextMeasurer,
    text: String,
    x: Float,
    y: Float,
    color: Color
) {
    val result = measurer.measure(
        text = text,
        style = TextStyle(fontSize = 10.sp, color = color, fontWeight = FontWeight.Medium)
    )
    drawText(
        textLayoutResult = result,
        topLeft = Offset(x, y.coerceIn(0f, (size.height - result.size.height).coerceAtLeast(0f)))
    )
}
