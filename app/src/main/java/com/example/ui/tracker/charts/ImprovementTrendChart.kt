package com.example.ui.tracker.charts

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.tracker.TrendSummary
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ImprovementTrendChart(
    trend: TrendSummary,
    modifier: Modifier = Modifier
) {
    val isAmoled = MaterialTheme.colorScheme.background == Color.Black
    val containerColor = if (isAmoled) Color(0xFF0F0F0F) else MaterialTheme.colorScheme.surfaceContainerLow

    val primaryColor = MaterialTheme.colorScheme.primary
    val priorColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()

    val points = trend.points
    val maxVal = remember(points) {
        val maxCur = points.maxOfOrNull { it.currentValue } ?: 0f
        val maxPrev = points.maxOfOrNull { it.previousValue } ?: 0f
        max(max(maxCur, maxPrev), 4f)
    }

    val reveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 550),
        label = "trendReveal"
    )

    val isPositive = trend.deltaPercent >= 0
    val deltaText = when {
        !trend.hasPriorData -> "Building baseline"
        trend.deltaPercent > 0 -> "+${trend.deltaPercent}% ${trend.unitLabel}"
        trend.deltaPercent < 0 -> "${trend.deltaPercent}% ${trend.unitLabel}"
        else -> "Steady pace"
    }
    val deltaContainer = when {
        !trend.hasPriorData -> MaterialTheme.colorScheme.surfaceContainerHigh
        trend.deltaPercent > 0 -> MaterialTheme.colorScheme.primaryContainer
        trend.deltaPercent < 0 -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val deltaOnColor = when {
        !trend.hasPriorData -> MaterialTheme.colorScheme.onSurfaceVariant
        trend.deltaPercent > 0 -> MaterialTheme.colorScheme.onPrimaryContainer
        trend.deltaPercent < 0 -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("improvement_trend_card"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reading Improvement",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = trend.periodSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = deltaContainer,
                    modifier = Modifier.testTag("trend_delta_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (trend.hasPriorData) {
                            Icon(
                                imageVector = if (isPositive) {
                                    Icons.AutoMirrored.Filled.TrendingUp
                                } else {
                                    Icons.AutoMirrored.Filled.TrendingDown
                                },
                                contentDescription = null,
                                tint = deltaOnColor,
                                modifier = Modifier.height(14.dp)
                            )
                        }
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = deltaOnColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftPad = 30.dp.toPx()
                    val topPad = 10.dp.toPx()
                    val bottomPad = 22.dp.toPx()
                    val rightPad = 8.dp.toPx()
                    val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                    val baseLineY = topPad + chartH

                    // Subtle gridlines
                    for (i in 0..2) {
                        val y = baseLineY - (i / 2f) * chartH
                        drawLine(
                            color = gridColor,
                            start = Offset(leftPad, y),
                            end = Offset(size.width - rightPad, y),
                            strokeWidth = 0.8.dp.toPx()
                        )
                        val labelVal = ((maxVal * i) / 2f).roundToInt().toString()
                        val res = textMeasurer.measure(
                            labelVal,
                            TextStyle(fontSize = 10.sp, color = labelColor)
                        )
                        drawText(res, topLeft = Offset(0f, (y - res.size.height / 2f).coerceAtLeast(0f)))
                    }

                    if (points.size >= 2) {
                        val stepX = chartW / (points.size - 1).toFloat()

                        fun mapCurrentOffset(i: Int): Offset {
                            val x = leftPad + i * stepX
                            val frac = (points[i].currentValue / maxVal).coerceIn(0f, 1f) * reveal
                            return Offset(x, baseLineY - frac * chartH)
                        }

                        fun mapPriorOffset(i: Int): Offset {
                            val x = leftPad + i * stepX
                            val frac = (points[i].previousValue / maxVal).coerceIn(0f, 1f) * reveal
                            return Offset(x, baseLineY - frac * chartH)
                        }

                        // Previous period dashed smooth curve
                        if (trend.hasPriorData) {
                            val priorPath = Path().apply {
                                val first = mapPriorOffset(0)
                                moveTo(first.x, first.y)
                                for (i in 1 until points.size) {
                                    val p0 = mapPriorOffset(i - 1)
                                    val p1 = mapPriorOffset(i)
                                    val midX = (p0.x + p1.x) / 2f
                                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                }
                            }
                            drawPath(
                                path = priorPath,
                                color = priorColor,
                                style = Stroke(
                                    width = 1.6.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                )
                            )
                        }

                        // Current period smooth cubic bezier curve + area gradient
                        val linePath = Path()
                        val areaPath = Path()
                        val firstPt = mapCurrentOffset(0)
                        linePath.moveTo(firstPt.x, firstPt.y)
                        areaPath.moveTo(firstPt.x, baseLineY)
                        areaPath.lineTo(firstPt.x, firstPt.y)

                        for (i in 1 until points.size) {
                            val p0 = mapCurrentOffset(i - 1)
                            val p1 = mapCurrentOffset(i)
                            val midX = (p0.x + p1.x) / 2f
                            linePath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            areaPath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                        val lastPt = mapCurrentOffset(points.lastIndex)
                        areaPath.lineTo(lastPt.x, baseLineY)
                        areaPath.close()

                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.34f),
                                    primaryColor.copy(alpha = 0.02f)
                                ),
                                startY = topPad,
                                endY = baseLineY
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = primaryColor,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Data node dots & X labels
                        points.forEachIndexed { idx, pt ->
                            val center = mapCurrentOffset(idx)
                            if (pt.currentValue > 0f || idx == points.lastIndex) {
                                drawCircle(
                                    color = primaryColor,
                                    radius = if (idx == points.lastIndex) 4.dp.toPx() else 2.5.dp.toPx(),
                                    center = center
                                )
                            }
                            if (pt.label.isNotBlank()) {
                                val res = textMeasurer.measure(
                                    pt.label,
                                    TextStyle(fontSize = 10.sp, color = labelColor)
                                )
                                drawText(
                                    res,
                                    topLeft = Offset(
                                        (center.x - res.size.width / 2f).coerceIn(leftPad, size.width - res.size.width),
                                        baseLineY + 5.dp.toPx()
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Current avg: ${String.format(java.util.Locale.US, "%.1f", trend.currentAvg)} ${trend.unitLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = primaryColor,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Prior avg: ${String.format(java.util.Locale.US, "%.1f", trend.previousAvg)} ${trend.unitLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
