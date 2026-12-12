package com.example.ui.tracker.charts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.tracker.HeatmapDayCell

@Composable
fun ReadingHeatmap(
    columns: List<List<HeatmapDayCell>>,
    weekDayLabels: List<String>,
    weeksCount: Int,
    modifier: Modifier = Modifier
) {
    val isAmoled = MaterialTheme.colorScheme.background == Color.Black
    val containerColor = if (isAmoled) Color(0xFF0F0F0F) else MaterialTheme.colorScheme.surfaceContainerLow
    val primary = MaterialTheme.colorScheme.primary
    val emptyColor = if (isAmoled) Color(0xFF1A1A1A) else MaterialTheme.colorScheme.surfaceContainerHighest

    var selectedCell by remember(columns) {
        mutableStateOf(
            columns.flatten().firstOrNull { it.isToday }
        )
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(columns.size) {
        // Scroll to the rightmost (most recent) week automatically
        scrollState.scrollTo(scrollState.maxValue)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("reading_heatmap_card"),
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
                    text = "Reading Consistency",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Last $weeksCount weeks",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                // Day-of-week labels column aligned with weekStartDay
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    weekDayLabels.forEachIndexed { idx, label ->
                        Box(
                            modifier = Modifier.size(width = 14.dp, height = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (idx % 2 == 0) {
                                Text(
                                    text = label,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Scrollable GitHub-style Grid
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    columns.forEach { weekCol ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            weekCol.forEach { cell ->
                                val cellColor = when {
                                    cell.isFuture -> Color.Transparent
                                    cell.level == 0 -> emptyColor
                                    cell.level == 1 -> primary.copy(alpha = 0.28f)
                                    cell.level == 2 -> primary.copy(alpha = 0.52f)
                                    cell.level == 3 -> primary.copy(alpha = 0.76f)
                                    else -> primary
                                }
                                val isSelected = selectedCell?.epochDay == cell.epochDay
                                val cellBorderColor = when {
                                    isSelected -> MaterialTheme.colorScheme.onSurface
                                    cell.isToday -> primary
                                    else -> Color.Transparent
                                }
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(cellColor)
                                        .then(
                                            if (cellBorderColor != Color.Transparent) {
                                                Modifier.border(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = cellBorderColor,
                                                    shape = RoundedCornerShape(3.dp)
                                                )
                                            } else Modifier
                                        )
                                        .then(
                                            if (!cell.isFuture) {
                                                Modifier.clickable { selectedCell = cell }
                                            } else Modifier
                                        )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Legend + Selected Day Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Less",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                    listOf(0, 1, 2, 3, 4).forEach { lvl ->
                        val swatch = when (lvl) {
                            0 -> emptyColor
                            1 -> primary.copy(alpha = 0.28f)
                            2 -> primary.copy(alpha = 0.52f)
                            3 -> primary.copy(alpha = 0.76f)
                            else -> primary
                        }
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(swatch)
                        )
                    }
                    Text(
                        text = "More",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                }
            }

            AnimatedVisibility(visible = selectedCell != null) {
                selectedCell?.let { day ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("heatmap_selected_detail")
                    ) {
                        val bookLabel = "${day.booksCount} ${if (day.booksCount == 1) "book" else "books"}"
                        Text(
                            text = "${day.dateLabel} • ${day.pages} pages • ${day.minutes} min • $bookLabel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}
