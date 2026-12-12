package com.example.ui.tracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.tracker.BookNote
import com.example.data.tracker.BookNoteType

@Composable
fun QuickNoteDialog(
    currentPageIndex: Int?,
    existingNote: BookNote? = null,
    onDismiss: () -> Unit,
    onSave: (pageIndex: Int?, noteType: BookNoteType, title: String, content: String) -> Unit
) {
    val initialIsPageScoped = existingNote?.let { it.pageIndex != null } ?: (currentPageIndex != null)
    val resolvedPageIndex = existingNote?.pageIndex ?: currentPageIndex

    var isPageScoped by remember { mutableStateOf(initialIsPageScoped) }
    var selectedType by remember { mutableStateOf(existingNote?.noteType ?: BookNoteType.NOTE) }
    var title by remember {
        mutableStateOf(
            existingNote?.title ?: if (initialIsPageScoped && resolvedPageIndex != null) {
                "Page ${resolvedPageIndex + 1}"
            } else {
                ""
            }
        )
    }
    var content by remember { mutableStateOf(existingNote?.content ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("quick_note_dialog"),
        icon = {
            Icon(
                imageVector = when (selectedType) {
                    BookNoteType.NOTE -> Icons.Default.EditNote
                    BookNoteType.QUOTE -> Icons.Default.FormatQuote
                    BookNoteType.SUMMARY -> Icons.Default.Summarize
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (existingNote != null) "Edit Note" else "Quick Note / Quote",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (resolvedPageIndex != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = isPageScoped,
                            onClick = {
                                isPageScoped = true
                                if (title.isBlank()) {
                                    title = "Page ${resolvedPageIndex + 1}"
                                }
                            },
                            label = { Text("This Page (${resolvedPageIndex + 1})") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Bookmark,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("note_scope_page")
                        )
                        FilterChip(
                            selected = !isPageScoped,
                            onClick = {
                                isPageScoped = false
                                if (title == "Page ${resolvedPageIndex + 1}") {
                                    title = ""
                                }
                            },
                            label = { Text("Whole Book") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("note_scope_book")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BookNoteType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.displayName) },
                            modifier = Modifier.testTag("note_type_${type.name}")
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input")
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = {
                        Text(
                            when (selectedType) {
                                BookNoteType.NOTE -> "Your note..."
                                BookNoteType.QUOTE -> "Paste or type quote..."
                                BookNoteType.SUMMARY -> "Key takeaway or summary..."
                            }
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_content_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetPage = if (isPageScoped) resolvedPageIndex else null
                    onSave(targetPage, selectedType, title, content)
                    onDismiss()
                },
                enabled = content.isNotBlank(),
                modifier = Modifier.testTag("save_quick_note_btn")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_quick_note_btn")
            ) {
                Text("Cancel")
            }
        }
    )
}
