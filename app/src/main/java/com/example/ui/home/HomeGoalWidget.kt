package com.example.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.settings.AppSettings
import com.example.data.settings.DailyGoalMode
import com.example.data.settings.GoalWidgetStyle
import com.example.data.tracker.BookNote
import com.example.data.tracker.BookTrackerEntry
import com.example.data.tracker.ReadingStatus
import com.example.data.tracker.TodayGoalSummary
import kotlin.math.roundToInt

@Composable
fun HomeGoalWidget(
    summary: TodayGoalSummary,
    settings: AppSettings,
    onClickWidget: () -> Unit,
    onCycleGoalMode: () -> Unit,
    onEditGoals: () -> Unit,
    motivationSubtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val eval = summary.evaluation
    val isAmoled = MaterialTheme.colorScheme.background == Color.Black
    val containerColor = if (isAmoled) Color(0xFF0F0F0F) else MaterialTheme.colorScheme.surfaceContainerLow
    val borderAlpha = if (eval.isGoalMet) 0.55f else 0.25f

    val animatedProgress by animateFloatAsState(
        targetValue = eval.progressFraction,
        animationSpec = tween(durationMillis = 550),
        label = "goalRingProgress"
    )
    val animatedPagesProgress by animateFloatAsState(
        targetValue = eval.pagesFraction,
        animationSpec = tween(durationMillis = 550),
        label = "goalPagesRingProgress"
    )
    val animatedMinutesProgress by animateFloatAsState(
        targetValue = eval.minutesFraction,
        animationSpec = tween(durationMillis = 550),
        label = "goalMinutesRingProgress"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClickWidget)
            .testTag("home_goal_widget"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = borderAlpha))
    ) {
        if (settings.homeGoalWidgetStyle == GoalWidgetStyle.COMPACT) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GoalProgressRing(
                    mode = eval.mode,
                    overallProgress = animatedProgress,
                    pagesProgress = animatedPagesProgress,
                    minutesProgress = animatedMinutesProgress,
                    isGoalMet = eval.isGoalMet,
                    sizeDp = 42,
                    strokeWidthDp = 4.5f,
                    showCenterText = false
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val metricsText = when (eval.mode) {
                        DailyGoalMode.PAGES_ONLY -> "${eval.pagesRead}/${eval.pagesTarget}p"
                        DailyGoalMode.TIME_ONLY -> "${eval.minutesRead}/${eval.minutesTarget}m"
                        DailyGoalMode.EITHER, DailyGoalMode.BOTH ->
                            "${eval.pagesRead}/${eval.pagesTarget}p • ${eval.minutesRead}/${eval.minutesTarget}m"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = metricsText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        StreakBadgePill(
                            streakDays = summary.currentStreak,
                            isFreezeActive = summary.isFreezeActiveToday
                        )
                    }
                    Text(
                        text = if (eval.isGoalMet) "Daily goal met • ${eval.mode.shortLabel}" else "Today's goal • ${eval.mode.shortLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (eval.isGoalMet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onEditGoals,
                    modifier = Modifier.testTag("home_goal_edit_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit reading goals",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open tracker",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GoalProgressRing(
                        mode = eval.mode,
                        overallProgress = animatedProgress,
                        pagesProgress = animatedPagesProgress,
                        minutesProgress = animatedMinutesProgress,
                        isGoalMet = eval.isGoalMet,
                        sizeDp = 74,
                        strokeWidthDp = 6.5f,
                        showCenterText = true
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Today's Reading Goal",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            StreakBadgePill(
                                streakDays = summary.currentStreak,
                                isFreezeActive = summary.isFreezeActiveToday
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        when (eval.mode) {
                            DailyGoalMode.PAGES_ONLY -> {
                                GoalMetricLine(
                                    label = "${eval.pagesRead} / ${eval.pagesTarget} pages",
                                    fraction = animatedPagesProgress,
                                    met = eval.pagesRead >= eval.pagesTarget
                                )
                            }
                            DailyGoalMode.TIME_ONLY -> {
                                GoalMetricLine(
                                    label = "${eval.minutesRead} / ${eval.minutesTarget} min",
                                    fraction = animatedMinutesProgress,
                                    met = eval.minutesRead >= eval.minutesTarget
                                )
                            }
                            DailyGoalMode.EITHER -> {
                                val pagesMet = eval.pagesRead >= eval.pagesTarget
                                val minsMet = eval.minutesRead >= eval.minutesTarget
                                Text(
                                    text = "${eval.pagesRead}/${eval.pagesTarget} pages  OR  ${eval.minutesRead}/${eval.minutesTarget} min",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (pagesMet || minsMet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                            DailyGoalMode.BOTH -> {
                                GoalMetricLine(
                                    label = "${eval.pagesRead}/${eval.pagesTarget} pages",
                                    fraction = animatedPagesProgress,
                                    met = eval.pagesRead >= eval.pagesTarget
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                GoalMetricLine(
                                    label = "${eval.minutesRead}/${eval.minutesTarget} min",
                                    fraction = animatedMinutesProgress,
                                    met = eval.minutesRead >= eval.minutesTarget,
                                    barColor = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }

                        if (eval.isGoalMet) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Goal Met Today",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                if (!motivationSubtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = motivationSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(8.dp))

                // Footer row: Yearly Goal, Goal Mode Switcher Pill, Quick Edit, Tracker ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Yearly: ${summary.booksFinishedThisYear}/${summary.yearlyBooksTarget} books",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = onCycleGoalMode,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .testTag("home_goal_mode_pill")
                        ) {
                            Text(
                                text = settings.dailyGoalMode.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }

                        IconButton(
                            onClick = onEditGoals,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("home_goal_edit_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit goals",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 2.dp)
                        ) {
                            Text(
                                text = "Tracker",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalProgressRing(
    mode: DailyGoalMode,
    overallProgress: Float,
    pagesProgress: Float,
    minutesProgress: Float,
    isGoalMet: Boolean,
    sizeDp: Int,
    strokeWidthDp: Float,
    showCenterText: Boolean
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = Modifier.size(sizeDp.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidthDp.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (mode == DailyGoalMode.BOTH) {
                drawArc(
                    color = primaryColor,
                    startAngle = -90f,
                    sweepAngle = 360f * pagesProgress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                val innerStroke = (strokePx * 0.72f).coerceAtLeast(3f)
                val innerInset = strokePx + innerStroke / 2f + 3.dp.toPx()
                val innerSide = (size.width - innerInset * 2f).coerceAtLeast(8f)
                val innerTopLeft = Offset(innerInset, innerInset)
                val innerSize = Size(innerSide, innerSide)

                drawArc(
                    color = trackColor.copy(alpha = 0.75f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerSize,
                    style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = tertiaryColor,
                    startAngle = -90f,
                    sweepAngle = 360f * minutesProgress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerSize,
                    style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                )
            } else {
                drawArc(
                    color = primaryColor,
                    startAngle = -90f,
                    sweepAngle = 360f * overallProgress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        if (isGoalMet) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Goal met",
                tint = primaryColor,
                modifier = Modifier.size((sizeDp * 0.38f).dp)
            )
        } else if (showCenterText) {
            Text(
                text = "${(overallProgress * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun StreakBadgePill(
    streakDays: Int,
    isFreezeActive: Boolean
) {
    val hasStreak = streakDays > 0
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (hasStreak) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.LocalFireDepartment,
                contentDescription = null,
                tint = if (hasStreak) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "${streakDays}d",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (hasStreak) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isFreezeActive) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.AcUnit,
                    contentDescription = "Streak freeze active",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun GoalMetricLine(
    label: String,
    fraction: Float,
    met: Boolean,
    barColor: Color = MaterialTheme.colorScheme.primary
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (met) barColor else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${(fraction * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickGoalEditDialog(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (
        mode: DailyGoalMode,
        pagesTarget: Int,
        minutesTarget: Int,
        yearlyBooksTarget: Int,
        widgetStyle: GoalWidgetStyle
    ) -> Unit
) {
    var mode by remember(settings.dailyGoalMode) { mutableStateOf(settings.dailyGoalMode) }
    var pagesTarget by remember(settings.dailyPagesTarget) { mutableIntStateOf(settings.dailyPagesTarget) }
    var minutesTarget by remember(settings.dailyMinutesTarget) { mutableIntStateOf(settings.dailyMinutesTarget) }
    var yearlyTarget by remember(settings.yearlyBooksTarget) { mutableIntStateOf(settings.yearlyBooksTarget) }
    var widgetStyle by remember(settings.homeGoalWidgetStyle) { mutableStateOf(settings.homeGoalWidgetStyle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Reading Goals",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "GOAL MODE",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DailyGoalMode.entries.forEach { option ->
                        FilterChip(
                            selected = mode == option,
                            onClick = { mode = option },
                            label = { Text(option.displayName, fontSize = 12.sp) },
                            modifier = Modifier.testTag("goal_mode_chip_${option.name}")
                        )
                    }
                }

                if (mode != DailyGoalMode.TIME_ONLY) {
                    GoalSliderField(
                        title = "Daily Pages Target",
                        valueText = "$pagesTarget pages",
                        value = pagesTarget.toFloat(),
                        valueRange = 5f..150f,
                        onValueChange = { pagesTarget = it.roundToInt().coerceIn(1, 500) }
                    )
                }

                if (mode != DailyGoalMode.PAGES_ONLY) {
                    GoalSliderField(
                        title = "Daily Time Target",
                        valueText = "$minutesTarget min",
                        value = minutesTarget.toFloat(),
                        valueRange = 5f..180f,
                        onValueChange = { minutesTarget = it.roundToInt().coerceIn(1, 480) }
                    )
                }

                GoalSliderField(
                    title = "Yearly Books Target",
                    valueText = "$yearlyTarget books",
                    value = yearlyTarget.toFloat(),
                    valueRange = 1f..100f,
                    onValueChange = { yearlyTarget = it.roundToInt().coerceIn(1, 365) }
                )

                Text(
                    text = "WIDGET STYLE",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalWidgetStyle.entries.forEach { style ->
                        FilterChip(
                            selected = widgetStyle == style,
                            onClick = { widgetStyle = style },
                            label = { Text(style.displayName) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(mode, pagesTarget, minutesTarget, yearlyTarget, widgetStyle)
                    onDismiss()
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("goal_edit_save_btn")
            ) {
                Text("Save Goals")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun GoalSliderField(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerPreviewSheet(
    summary: TodayGoalSummary,
    settings: AppSettings,
    trackerBooks: Map<String, BookTrackerEntry>,
    notes: List<BookNote>,
    onEditGoals: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val eval = summary.evaluation
    val currentlyReadingCount = remember(trackerBooks) {
        trackerBooks.values.count { it.status == ReadingStatus.CURRENTLY_READING }
    }
    val finishedCount = remember(trackerBooks) {
        trackerBooks.values.count { it.status == ReadingStatus.FINISHED }
    }
    val wantToReadCount = remember(trackerBooks) {
        trackerBooks.values.count { it.status == ReadingStatus.WANT_TO_READ }
    }
    val freezesRemaining = (summary.freezeLimitPerWeek - summary.freezesUsedThisWeek).coerceAtLeast(0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Insights,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Reading Tracker",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            // Today card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GoalProgressRing(
                        mode = eval.mode,
                        overallProgress = eval.progressFraction,
                        pagesProgress = eval.pagesFraction,
                        minutesProgress = eval.minutesFraction,
                        isGoalMet = eval.isGoalMet,
                        sizeDp = 70,
                        strokeWidthDp = 6f,
                        showCenterText = true
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (eval.isGoalMet) "Daily Goal Complete!" else "Today's Progress",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${eval.pagesRead}/${eval.pagesTarget} pages • ${eval.minutesRead}/${eval.minutesTarget} min",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Mode: ${settings.dailyGoalMode.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Streaks & Speed row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PreviewStatCard(
                    icon = Icons.Default.LocalFireDepartment,
                    label = "Streak",
                    value = "${summary.currentStreak} days",
                    subtitle = "Best: ${summary.bestStreak}d • Freezes left: $freezesRemaining",
                    modifier = Modifier.weight(1f)
                )
                PreviewStatCard(
                    icon = Icons.Default.Speed,
                    label = "Avg Pace",
                    value = "${summary.pagesPerHour.roundToInt()} p/h",
                    subtitle = "Yearly: ${summary.booksFinishedThisYear}/${summary.yearlyBooksTarget} books",
                    modifier = Modifier.weight(1f)
                )
            }

            // Library shelves summary
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tracked Shelf Summary",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "$currentlyReadingCount reading • $wantToReadCount planned • $finishedCount finished • ${notes.size} notes & quotes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FilledTonalButton(
                onClick = {
                    onDismiss()
                    onEditGoals()
                },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("tracker_preview_edit_goals_btn")
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Customize Daily & Yearly Goals")
            }
        }
    }
}

@Composable
private fun PreviewStatCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
