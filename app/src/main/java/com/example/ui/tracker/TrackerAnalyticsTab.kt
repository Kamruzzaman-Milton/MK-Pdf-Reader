package com.example.ui.tracker

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.settings.ReadingStats
import com.example.data.settings.TrackerChartMetric
import com.example.data.tracker.AchievementStatus
import com.example.data.tracker.ReadingStatus
import com.example.data.tracker.TodayGoalSummary
import com.example.ui.tracker.charts.ImprovementTrendChart
import com.example.ui.tracker.charts.ReadingBarChart
import com.example.ui.tracker.charts.ReadingHeatmap
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TrackerAnalyticsTab(
    summary: TodayGoalSummary,
    analytics: TrackerAnalyticsSnapshot,
    settings: AppSettings,
    selectedRange: ActivityRange,
    selectedMetric: TrackerChartMetric,
    achievementStatuses: List<AchievementStatus>,
    onSelectRange: (ActivityRange) -> Unit,
    onSelectMetric: (TrackerChartMetric) -> Unit,
    onUseFreeze: (Long) -> Unit,
    onOpenBook: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val dailyTargetForBar = if (selectedMetric == TrackerChartMetric.MINUTES) {
        settings.dailyMinutesTarget
    } else {
        settings.dailyPagesTarget
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("tracker_analytics_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "motivation") {
            MotivationInsightSection(
                insights = analytics.motivationInsights,
                yesterdayEpochDay = analytics.yesterdayEpochDay,
                onUseFreeze = onUseFreeze
            )
        }

        item(key = "hero_bento") {
            HeroBentoKpiGrid(
                summary = summary,
                analytics = analytics
            )
        }

        item(key = "bar_chart") {
            ReadingBarChart(
                points = analytics.barPoints,
                range = selectedRange,
                metric = selectedMetric,
                dailyTargetValue = dailyTargetForBar,
                showGoalLine = settings.showGoalLineOnCharts,
                onSelectRange = onSelectRange,
                onSelectMetric = onSelectMetric
            )
        }

        item(key = "heatmap") {
            ReadingHeatmap(
                columns = analytics.heatmapColumns,
                weekDayLabels = analytics.weekDayLabels,
                weeksCount = settings.heatmapWeeks
            )
        }

        item(key = "trend_chart") {
            ImprovementTrendChart(trend = analytics.trendSummary)
        }

        item(key = "library_breakdown") {
            LibraryAndRatingBreakdownCard(
                analytics = analytics,
                onOpenBook = onOpenBook
            )
        }

        item(key = "achievements") {
            AchievementsSection(statuses = achievementStatuses)
        }
    }
}

@Composable
private fun HeroBentoKpiGrid(
    summary: TodayGoalSummary,
    analytics: TrackerAnalyticsSnapshot
) {
    val isAmoled = MaterialTheme.colorScheme.background == Color.Black
    val cardBg = if (isAmoled) Color(0xFF0F0F0F) else MaterialTheme.colorScheme.surfaceContainerLow
    val borderStroke = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    val eval = summary.evaluation

    val animatedToday by animateFloatAsState(
        targetValue = eval.progressFraction,
        animationSpec = tween(550),
        label = "bentoToday"
    )
    val yearlyTarget = summary.yearlyBooksTarget.coerceAtLeast(1)
    val yearlyFrac = (summary.booksFinishedThisYear.toFloat() / yearlyTarget.toFloat()).coerceIn(0f, 1f)
    val animatedYearly by animateFloatAsState(
        targetValue = yearlyFrac,
        animationSpec = tween(550),
        label = "bentoYearly"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Row 1: Today's Goal + Streak & Consistency
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 1: Today's Goal
            Card(
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_today_goal"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = borderStroke
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniRing(
                            fraction = animatedToday,
                            showCheck = eval.isGoalMet,
                            centerLabel = "${(animatedToday * 100f).roundToInt()}%",
                            color = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Today's Goal",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (eval.isGoalMet) "Goal Met!" else "In Progress",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (eval.isGoalMet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val statusDetail = when {
                        eval.isGoalMet -> "${eval.pagesRead}p • ${eval.minutesRead}m logged"
                        eval.mode == DailyGoalMode.PAGES_ONLY -> "${(eval.pagesTarget - eval.pagesRead).coerceAtLeast(0)} pages left"
                        eval.mode == DailyGoalMode.TIME_ONLY -> "${(eval.minutesTarget - eval.minutesRead).coerceAtLeast(0)} min left"
                        else -> "${eval.pagesRead}/${eval.pagesTarget}p • ${eval.minutesRead}/${eval.minutesTarget}m"
                    }
                    Text(
                        text = statusDetail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Card 2: Streak & Consistency
            Card(
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_streak"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = borderStroke
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Streak",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (summary.freezeLimitPerWeek > 0) {
                            val left = (summary.freezeLimitPerWeek - summary.freezesUsedThisWeek).coerceAtLeast(0)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AcUnit,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "$left",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "${summary.currentStreak} ${if (summary.currentStreak == 1) "day" else "days"}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = if (summary.isFreezeActiveToday) {
                            "Best: ${summary.bestStreak}d • Freeze active"
                        } else {
                            "Best: ${summary.bestStreak}d • ${summary.freezeLimitPerWeek}/wk freeze"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Row 2: Yearly Challenge + Lifetime & Speed
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 3: Yearly Book Challenge
            Card(
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_yearly_challenge"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = borderStroke
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniRing(
                            fraction = animatedYearly,
                            showCheck = summary.booksFinishedThisYear >= yearlyTarget,
                            centerLabel = "${summary.booksFinishedThisYear}",
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Challenge",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${summary.booksFinishedThisYear} / $yearlyTarget books",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = analytics.yearlyPaceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Card 4: Lifetime & Speed
            Card(
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_lifetime_speed"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = borderStroke
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Lifetime & Pace",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "${analytics.lifetimePages} pages",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    val hoursText = String.format(Locale.US, "%.1fh", analytics.lifetimeHours)
                    val speedText = "${analytics.averagePagesPerHour.roundToInt()} p/h"
                    val ratingText = if (analytics.ratedBooksCount > 0) {
                        String.format(Locale.US, "★ %.1f", analytics.averageRating)
                    } else {
                        "Unrated"
                    }
                    Text(
                        text = "$hoursText • $speedText • $ratingText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniRing(
    fraction: Float,
    showCheck: Boolean,
    centerLabel: String,
    color: Color
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = Modifier.size(44.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 4.5.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        if (showCheck) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun LibraryAndRatingBreakdownCard(
    analytics: TrackerAnalyticsSnapshot,
    onOpenBook: (Uri) -> Unit
) {
    val isAmoled = MaterialTheme.colorScheme.background == Color.Black
    val containerColor = if (isAmoled) Color(0xFF0F0F0F) else MaterialTheme.colorScheme.surfaceContainerLow

    val totalShelfCount = analytics.statusCounts.values.sum()
    val maxRatingBucket = (analytics.ratingDistribution.values.maxOrNull() ?: 0).coerceAtLeast(1)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_breakdown_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Library & Rating Breakdown",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Stacked horizontal bar for ReadingStatus counts
            val statusSegments = listOf(
                Triple(ReadingStatus.FINISHED, "Done", MaterialTheme.colorScheme.primary),
                Triple(ReadingStatus.CURRENTLY_READING, "Reading", MaterialTheme.colorScheme.tertiary),
                Triple(ReadingStatus.WANT_TO_READ, "Plan", MaterialTheme.colorScheme.secondary),
                Triple(ReadingStatus.ON_HOLD, "Hold", MaterialTheme.colorScheme.outline)
            )

            if (totalShelfCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    statusSegments.forEach { (status, _, color) ->
                        val count = analytics.statusCounts[status] ?: 0
                        if (count > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(count.toFloat())
                                    .fillMaxSize()
                                    .background(color)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                statusSegments.forEach { (status, label, color) ->
                    val count = analytics.statusCounts[status] ?: 0
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$label ($count)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // 5★ down to 1★ distribution
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Rating Distribution",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                for (star in 5 downTo 1) {
                    val count = analytics.ratingDistribution[star] ?: 0
                    val frac = if (analytics.ratedBooksCount > 0) {
                        count.toFloat() / maxRatingBucket.toFloat()
                    } else 0f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.width(34.dp)
                        ) {
                            Text(
                                text = "$star",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFB300),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        LinearProgressIndicator(
                            progress = { frac.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = Color(0xFFFFB300),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(20.dp)
                        )
                    }
                }
            }

            if (analytics.top3Books.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                Text(
                    text = "Top Most-Read Books",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                analytics.top3Books.forEachIndexed { idx, book ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = book.uriString.contains("://")) {
                                onOpenBook(Uri.parse(book.uriString))
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = book.fileName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val timeText = if (book.totalMs > 0) ReadingStats.formatDuration(book.totalMs) else "0m"
                                Text(
                                    text = "$timeText • ${book.pagesRead} pages read",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (book.uriString.contains("://")) {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Open book",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
