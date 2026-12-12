package com.example.ui.tracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.settings.ReadingStats
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun BookCompletionDialog(
    bookTitle: String,
    totalPages: Int,
    pagesReadCount: Int,
    timeSpentMs: Long,
    pagesPerHour: Float,
    startedAt: Long?,
    initialRating: Float,
    initialReview: String,
    onDismiss: () -> Unit,
    onSave: (markFinished: Boolean, rating: Float, reviewComment: String) -> Unit
) {
    var markFinished by remember { mutableStateOf(true) }
    var rating by remember(initialRating) { mutableFloatStateOf(initialRating) }
    var reviewComment by remember(initialReview) { mutableStateOf(initialReview) }

    val effectivePages = maxOf(pagesReadCount, 1).coerceAtMost(totalPages.coerceAtLeast(1))
    val daysTakenText = remember(startedAt) {
        if (startedAt == null || startedAt <= 0L) {
            "Today"
        } else {
            val diffDays = ((System.currentTimeMillis() - startedAt) / 86_400_000L).coerceAtLeast(0L) + 1L
            if (diffDays <= 1L) "1 day" else "$diffDays days"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "Book Finished!",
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
                    text = bookTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Stats grid (2 rows x 2 cols)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompletionStatTile(
                            label = "Time Spent",
                            value = ReadingStats.formatDuration(timeSpentMs),
                            modifier = Modifier.weight(1f)
                        )
                        CompletionStatTile(
                            label = "Pages Read",
                            value = if (totalPages > 0) "$effectivePages / $totalPages" else "$effectivePages",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompletionStatTile(
                            label = "Reading Speed",
                            value = "${pagesPerHour.roundToInt()} p/h",
                            modifier = Modifier.weight(1f)
                        )
                        CompletionStatTile(
                            label = "Days Taken",
                            value = daysTakenText,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Mark as finished toggle
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mark as Finished",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Counts toward your yearly reading goal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = markFinished,
                            onCheckedChange = { markFinished = it },
                            modifier = Modifier.testTag("completion_mark_finished_switch")
                        )
                    }
                }

                // Star rating
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rate this book",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (rating > 0f) {
                                String.format(Locale.US, "%.1f / 5.0", rating)
                            } else {
                                "Tap or drag stars"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HalfStepStarRatingBar(
                        rating = rating,
                        onRatingChange = { rating = it },
                        starSizeDp = 30
                    )
                }

                // Final reflection / comment
                OutlinedTextField(
                    value = reviewComment,
                    onValueChange = { reviewComment = it },
                    label = { Text("Final thoughts & review (optional)") },
                    placeholder = { Text("What stood out in this book?") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("completion_review_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(markFinished, rating, reviewComment) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("completion_save_btn")
            ) {
                Text("Save & Celebrate")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("completion_dismiss_btn")
            ) {
                Text("Not Finished Yet")
            }
        }
    )
}

@Composable
private fun CompletionStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
