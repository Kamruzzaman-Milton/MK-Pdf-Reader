package com.example.ui.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.pdf.PdfDocumentInfo
import com.example.data.settings.ReadingStats
import com.example.data.tracker.BookTrackerEntry
import com.example.data.tracker.ReadingStatus
import java.util.Locale

@Composable
fun DocumentInfoDialog(
    documentInfo: PdfDocumentInfo,
    timeSpentMs: Long = 0L,
    trackerEntry: BookTrackerEntry? = null,
    notesCount: Int = 0,
    onEditInTracker: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "Unknown"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.2f MB", mb)
        } else {
            String.format(Locale.US, "%.1f KB", kb)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.file_info),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                InfoRow(label = "File Name", value = documentInfo.fileName)
                Spacer(modifier = Modifier.height(8.dp))
                InfoRow(label = "Total Pages", value = "${documentInfo.pageCount} pages")
                Spacer(modifier = Modifier.height(8.dp))
                InfoRow(label = "File Size", value = formatFileSize(documentInfo.fileSize))
                Spacer(modifier = Modifier.height(8.dp))
                InfoRow(
                    label = "Source",
                    value = if (documentInfo.isSample) "Demo Showcase PDF" else "Local Storage"
                )
                Spacer(modifier = Modifier.height(8.dp))
                InfoRow(
                    label = "Time Spent",
                    value = ReadingStats.formatDuration(timeSpentMs)
                )
                if (trackerEntry != null && trackerEntry.status != ReadingStatus.NONE) {
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoRow(
                        label = "Status",
                        value = trackerEntry.status.displayName
                    )
                }
                if (trackerEntry != null && trackerEntry.rating > 0f) {
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoRow(
                        label = "Rating",
                        value = String.format(Locale.US, "★ %.1f / 5.0", trackerEntry.rating)
                    )
                }
                if (notesCount > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoRow(
                        label = "Notes",
                        value = "$notesCount saved"
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_info_btn")
            ) {
                Text("Close")
            }
        },
        dismissButton = if (onEditInTracker != null) {
            {
                TextButton(
                    onClick = {
                        onDismiss()
                        onEditInTracker()
                    },
                    modifier = Modifier.testTag("info_edit_tracker_btn")
                ) {
                    Text("Edit in Tracker")
                }
            }
        } else null
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(100.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
