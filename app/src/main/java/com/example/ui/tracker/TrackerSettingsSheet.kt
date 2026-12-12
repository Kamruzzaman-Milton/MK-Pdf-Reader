package com.example.ui.tracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.settings.AppSettings
import com.example.data.settings.DailyGoalMode
import com.example.data.settings.GoalWidgetStyle
import com.example.data.settings.TrackerChartMetric
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TrackerSettingsSheet(
    settings: AppSettings,
    onUpdateDailyGoalMode: (DailyGoalMode) -> Unit,
    onUpdateDailyPagesTarget: (Int) -> Unit,
    onUpdateDailyMinutesTarget: (Int) -> Unit,
    onUpdateYearlyBooksTarget: (Int) -> Unit,
    onUpdateShowHomeGoalWidget: (Boolean) -> Unit,
    onUpdateHomeGoalWidgetStyle: (GoalWidgetStyle) -> Unit,
    onUpdateShowEtaOnCards: (Boolean) -> Unit,
    onUpdateShowTrackerBadgesOnCards: (Boolean) -> Unit,
    onUpdateAutoSetCurrentlyReading: (Boolean) -> Unit,
    onUpdateAutoPromptFinishPercent: (Int) -> Unit,
    onUpdatePageDwellSeconds: (Int) -> Unit,
    onUpdateStreakFreezePerWeek: (Int) -> Unit,
    onUpdateWeekStartDay: (Int) -> Unit,
    onUpdateDefaultChartRangeDays: (Int) -> Unit,
    onUpdateDefaultChartMetric: (TrackerChartMetric) -> Unit,
    onUpdateHeatmapWeeks: (Int) -> Unit,
    onUpdateShowGoalLineOnCharts: (Boolean) -> Unit,
    onOpenBackupSettings: () -> Unit,
    onResetAllTrackerHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showResetConfirmDialog by remember { mutableStateOf(false) }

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
                .padding(bottom = 32.dp)
                .testTag("tracker_settings_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Tracker Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tracker_settings_close_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            // §1 Daily & Yearly Goals
            SectionTitle("1. DAILY & YEARLY GOALS")

            Text(
                text = "Daily Goal Mode",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DailyGoalMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.dailyGoalMode == mode,
                        onClick = { onUpdateDailyGoalMode(mode) },
                        label = { Text(mode.displayName, fontSize = 12.sp) },
                        modifier = Modifier.testTag("ts_goal_mode_${mode.name}")
                    )
                }
            }

            StepperSliderRow(
                title = "Daily Pages Target",
                valueText = "${settings.dailyPagesTarget} pages",
                value = settings.dailyPagesTarget,
                range = 1..500,
                sliderMax = 150f,
                step = 1,
                onValueChange = onUpdateDailyPagesTarget,
                testTagPrefix = "ts_daily_pages"
            )

            StepperSliderRow(
                title = "Daily Minutes Target",
                valueText = "${settings.dailyMinutesTarget} min",
                value = settings.dailyMinutesTarget,
                range = 1..480,
                sliderMax = 180f,
                step = 5,
                onValueChange = onUpdateDailyMinutesTarget,
                testTagPrefix = "ts_daily_minutes"
            )

            StepperSliderRow(
                title = "Yearly Books Challenge",
                valueText = "${settings.yearlyBooksTarget} books",
                value = settings.yearlyBooksTarget,
                range = 1..365,
                sliderMax = 100f,
                step = 1,
                onValueChange = onUpdateYearlyBooksTarget,
                testTagPrefix = "ts_yearly_books"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // §2 Home & Card Customization
            SectionTitle("2. HOME & CARD CUSTOMIZATION")

            SettingSwitchRow(
                title = "Show Home Goal Widget",
                subtitle = "Display daily reading progress ring on Home screen",
                checked = settings.showHomeGoalWidget,
                onCheckedChange = onUpdateShowHomeGoalWidget,
                testTag = "ts_show_home_widget"
            )

            if (settings.showHomeGoalWidget) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Widget Style",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    GoalWidgetStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.homeGoalWidgetStyle == style,
                            onClick = { onUpdateHomeGoalWidgetStyle(style) },
                            label = { Text(style.displayName) },
                            modifier = Modifier.testTag("ts_widget_style_${style.name}")
                        )
                    }
                }
            }

            SettingSwitchRow(
                title = "Show ETA on Document Cards",
                subtitle = "Estimate remaining reading time from your pace",
                checked = settings.showEtaOnCards,
                onCheckedChange = onUpdateShowEtaOnCards,
                testTag = "ts_show_eta_cards"
            )

            SettingSwitchRow(
                title = "Show Status & Star Badges",
                subtitle = "Display reading status, star rating & notes on cards",
                checked = settings.showTrackerBadgesOnCards,
                onCheckedChange = onUpdateShowTrackerBadgesOnCards,
                testTag = "ts_show_tracker_badges"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // §3 Smart Tracking & Automation
            SectionTitle("3. SMART TRACKING & AUTOMATION")

            SettingSwitchRow(
                title = "Auto-set Currently Reading",
                subtitle = "Automatically track opened untracked PDFs after reading",
                checked = settings.autoSetCurrentlyReading,
                onCheckedChange = onUpdateAutoSetCurrentlyReading,
                testTag = "ts_auto_currently_reading"
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Completion Prompt Threshold",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "Off", 85 to "85%", 90 to "90%", 95 to "95%", 100 to "100%").forEach { (pct, label) ->
                        FilterChip(
                            selected = settings.autoPromptFinishPercent == pct,
                            onClick = { onUpdateAutoPromptFinishPercent(pct) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("ts_finish_prompt_$pct")
                        )
                    }
                }
            }

            StepperSliderRow(
                title = "Page Dwell Time",
                valueText = "${settings.pageDwellSeconds} sec",
                value = settings.pageDwellSeconds,
                range = 1..15,
                sliderMax = 15f,
                step = 1,
                onValueChange = onUpdatePageDwellSeconds,
                testTagPrefix = "ts_page_dwell"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Weekly Streak Freezes",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Protect your streak if you miss a day",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 1, 2).forEach { count ->
                        FilterChip(
                            selected = settings.streakFreezePerWeek == count,
                            onClick = { onUpdateStreakFreezePerWeek(count) },
                            label = { Text("$count/wk") },
                            modifier = Modifier.testTag("ts_freeze_count_$count")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Week Starts On",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Calendar.SATURDAY to "Sat",
                        Calendar.SUNDAY to "Sun",
                        Calendar.MONDAY to "Mon"
                    ).forEach { (calDay, label) ->
                        FilterChip(
                            selected = settings.weekStartDay == calDay,
                            onClick = { onUpdateWeekStartDay(calDay) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("ts_week_start_$label")
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // §4 Charts & Analytics Defaults
            SectionTitle("4. CHARTS & ANALYTICS DEFAULTS")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Default Chart Range",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7 to "7D", 30 to "30D", 90 to "90D").forEach { (days, label) ->
                        FilterChip(
                            selected = settings.defaultChartRangeDays == days,
                            onClick = { onUpdateDefaultChartRangeDays(days) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("ts_chart_range_$days")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Default Chart Metric",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(TrackerChartMetric.PAGES, TrackerChartMetric.MINUTES).forEach { metric ->
                        FilterChip(
                            selected = settings.defaultChartMetric == metric,
                            onClick = { onUpdateDefaultChartMetric(metric) },
                            label = { Text(metric.displayName) },
                            modifier = Modifier.testTag("ts_chart_metric_${metric.name}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Heatmap History Range",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(12, 16, 24, 52).forEach { wks ->
                        FilterChip(
                            selected = settings.heatmapWeeks == wks,
                            onClick = { onUpdateHeatmapWeeks(wks) },
                            label = { Text("${wks}w") },
                            modifier = Modifier.testTag("ts_heatmap_weeks_$wks")
                        )
                    }
                }
            }

            SettingSwitchRow(
                title = "Show Goal Line on Charts",
                subtitle = "Overlay dashed daily target line on bar charts",
                checked = settings.showGoalLineOnCharts,
                onCheckedChange = onUpdateShowGoalLineOnCharts,
                testTag = "ts_show_goal_line"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // §5 Data Management
            SectionTitle("5. DATA MANAGEMENT")

            FilledTonalButton(
                onClick = {
                    onDismiss()
                    onOpenBackupSettings()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("tracker_backup_shortcut_btn")
            ) {
                Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export / Import Full Backup")
            }

            OutlinedButton(
                onClick = { showResetConfirmDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("tracker_reset_history_btn")
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reset Tracker History")
            }
        }
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            modifier = Modifier.testTag("tracker_reset_confirm_dialog"),
            title = { Text("Reset Tracker History?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This clears all tracked book statuses, ratings, notes, daily logs, streaks, and unlocked achievements. Your PDF files and bookmarks are not affected."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllTrackerHistory()
                        showResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("tracker_reset_confirm_btn")
                ) {
                    Text("Reset Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun StepperSliderRow(
    title: String,
    valueText: String,
    value: Int,
    range: IntRange,
    sliderMax: Float,
    step: Int,
    onValueChange: (Int) -> Unit,
    testTagPrefix: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onValueChange((value - step).coerceIn(range)) },
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("${testTagPrefix}_dec")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease $title", modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = { onValueChange((value + step).coerceIn(range)) },
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("${testTagPrefix}_inc")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase $title", modifier = Modifier.size(16.dp))
                    }
                }
            }
            Slider(
                value = value.toFloat().coerceIn(range.first.toFloat(), sliderMax),
                onValueChange = { onValueChange(it.roundToInt().coerceIn(range)) },
                valueRange = range.first.toFloat()..sliderMax
            )
        }
    }
}
