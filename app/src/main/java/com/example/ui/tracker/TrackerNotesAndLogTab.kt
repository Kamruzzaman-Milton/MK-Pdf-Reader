package com.example.ui.tracker

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.settings.AppSettings
import com.example.data.settings.ReadingStats
import com.example.data.tracker.BookNote
import com.example.data.tracker.BookNoteType
import com.example.data.tracker.BookTrackerEntry
import com.example.data.tracker.DailyReadingLog
import com.example.data.tracker.TrackerCalculators
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NotesLogSegment(val label: String) {
    NOTES("All Book Notes"),
    DAILY_LOG("Daily Reading Log")
}

@Composable
fun TrackerNotesAndLogTab(
    notes: List<BookNote>,
    booksMap: Map<String, BookTrackerEntry>,
    shelfBooks: List<ShelfBookItem>,
    dailyLogs: Map<Long, DailyReadingLog>,
    settings: AppSettings,
    onEditNote: (BookNote) -> Unit,
    onDeleteNote: (String) -> Unit,
    onJumpToBookPage: (Uri, Int?) -> Unit,
    onOpenManualLogDialog: (initialEpochDay: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSegment by remember { mutableStateOf(NotesLogSegment.NOTES) }
    var noteSearch by remember { mutableStateOf("") }
    var noteTypeFilter by remember { mutableStateOf<BookNoteType?>(null) }

    val uriByDocKey = remember(booksMap, shelfBooks) {
        val map = HashMap<String, String>()
        shelfBooks.forEach { map[it.docKey] = it.uriString }
        booksMap.forEach { (k, v) -> if (k !in map && v.uriString.isNotBlank()) map[k] = v.uriString }
        map
    }

    val nameByDocKey = remember(booksMap, shelfBooks) {
        val map = HashMap<String, String>()
        shelfBooks.forEach { map[it.docKey] = it.fileName }
        booksMap.forEach { (k, v) -> if (k !in map && v.fileName.isNotBlank()) map[k] = v.fileName }
        map
    }

    val filteredNotes = remember(notes, noteSearch, noteTypeFilter) {
        val q = noteSearch.trim()
        notes.filter { note ->
            val typeOk = noteTypeFilter == null || note.noteType == noteTypeFilter
            val searchOk = q.isEmpty() ||
                note.title.contains(q, ignoreCase = true) ||
                note.content.contains(q, ignoreCase = true) ||
                note.fileName.contains(q, ignoreCase = true)
            typeOk && searchOk
        }.sortedByDescending { it.updatedAt }
    }

    val sortedLogs = remember(dailyLogs) {
        dailyLogs.values
            .filter { it.effectivePagesRead > 0 || it.effectiveMinutesRead > 0 || it.freezeUsed }
            .sortedByDescending { it.epochDay }
    }

    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val fullDayFormat = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()) }
    val today = remember { ReadingStats.currentEpochDay() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("tracker_notes_log_tab")
    ) {
        // Segmented toggle
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            NotesLogSegment.entries.forEachIndexed { index, seg ->
                SegmentedButton(
                    selected = activeSegment == seg,
                    onClick = { activeSegment = seg },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = NotesLogSegment.entries.size
                    ),
                    modifier = Modifier.testTag(
                        if (seg == NotesLogSegment.NOTES) "segment_notes" else "segment_daily_log"
                    )
                ) {
                    Text(seg.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (activeSegment == NotesLogSegment.NOTES) {
            // Notes Filter & Search
            OutlinedTextField(
                value = noteSearch,
                onValueChange = { noteSearch = it },
                placeholder = { Text("Search notes, quotes & books...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (noteSearch.isNotEmpty()) {
                        IconButton(onClick = { noteSearch = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("notes_search_input")
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = noteTypeFilter == null,
                        onClick = { noteTypeFilter = null },
                        label = { Text("All (${notes.size})") }
                    )
                }
                items(BookNoteType.entries) { type ->
                    val count = notes.count { it.noteType == type }
                    FilterChip(
                        selected = noteTypeFilter == type,
                        onClick = { noteTypeFilter = if (noteTypeFilter == type) null else type },
                        label = { Text("${type.displayName} ($count)") }
                    )
                }
            }

            if (filteredNotes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (notes.isEmpty()) "No notes or quotes saved yet" else "No matching notes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Capture highlights, page notes, and book summaries right inside the PDF reader or Book Tracker sheet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = filteredNotes,
                        key = { it.id }
                    ) { note ->
                        val bookUri = uriByDocKey[note.docKey]
                        TimelineNoteCard(
                            note = note,
                            bookUriString = bookUri,
                            dateFormatter = dateFormatter,
                            onJumpToPage = if (bookUri != null) {
                                { onJumpToBookPage(Uri.parse(bookUri), note.pageIndex) }
                            } else null,
                            onEdit = { onEditNote(note) },
                            onDelete = { onDeleteNote(note.id) }
                        )
                    }
                }
            }
        } else {
            // Daily Reading Log mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${sortedLogs.size} Active Reading Days",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = { onOpenManualLogDialog(today) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("log_reading_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Log Reading", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (sortedLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "No daily reading logs yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Start reading a PDF or tap '+ Log Reading' to record an offline/paper session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = sortedLogs,
                        key = { it.epochDay }
                    ) { log ->
                        DailyLogCard(
                            log = log,
                            todayEpochDay = today,
                            settings = settings,
                            fullDayFormat = fullDayFormat,
                            nameByDocKey = nameByDocKey,
                            onEditDay = { onOpenManualLogDialog(log.epochDay) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineNoteCard(
    note: BookNote,
    bookUriString: String?,
    dateFormatter: SimpleDateFormat,
    onJumpToPage: (() -> Unit)?,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isAmoled = MaterialTheme.colorScheme.background == Color.Black
    val containerColor = if (isAmoled) Color(0xFF0F0F0F) else MaterialTheme.colorScheme.surfaceContainerLow
    val stripeColor = when (note.noteType) {
        BookNoteType.QUOTE -> MaterialTheme.colorScheme.tertiary
        BookNoteType.SUMMARY -> MaterialTheme.colorScheme.secondary
        BookNoteType.NOTE -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timeline_note_card_${note.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.5.dp)
                    .fillMaxHeight()
                    .background(stripeColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = when (note.noteType) {
                                        BookNoteType.NOTE -> Icons.Default.EditNote
                                        BookNoteType.QUOTE -> Icons.Default.FormatQuote
                                        BookNoteType.SUMMARY -> Icons.Default.Summarize
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = note.noteType.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = note.pageIndex?.let { "p. ${it + 1}" } ?: "Whole Book",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit note",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete note",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = note.fileName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (note.title.isNotBlank()) {
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = if (note.noteType == BookNoteType.QUOTE) "\"${note.content}\"" else note.content,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = if (note.noteType == BookNoteType.QUOTE) FontStyle.Italic else FontStyle.Normal,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dateFormatter.format(Date(note.updatedAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (onJumpToPage != null && bookUriString != null) {
                        TextButton(
                            onClick = onJumpToPage,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .testTag("note_jump_btn_${note.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (note.pageIndex != null) "Jump to p.${note.pageIndex + 1}" else "Open PDF",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyLogCard(
    log: DailyReadingLog,
    todayEpochDay: Long,
    settings: AppSettings,
    fullDayFormat: SimpleDateFormat,
    nameByDocKey: Map<String, String>,
    onEditDay: () -> Unit
) {
    val isAmoled = MaterialTheme.colorScheme.background == Color.Black
    val containerColor = if (isAmoled) Color(0xFF0F0F0F) else MaterialTheme.colorScheme.surfaceContainerLow

    val eval = TrackerCalculators.evaluateDailyGoal(
        log = log,
        pagesTarget = settings.dailyPagesTarget,
        minutesTarget = settings.dailyMinutesTarget,
        mode = settings.dailyGoalMode
    )

    val dayTitle = when (log.epochDay) {
        todayEpochDay -> "Today"
        todayEpochDay - 1L -> "Yesterday"
        else -> fullDayFormat.format(Date(TrackerViewModel.epochDayToMillis(log.epochDay)))
    }

    val bookKeys = remember(log) {
        (log.perBookPages.keys + log.perBookMs.keys).distinct()
    }
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_log_card_${log.epochDay}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = dayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (eval.isGoalMet) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Goal met",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Goal Met",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    } else if (log.freezeUsed) {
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
                                    contentDescription = "Freeze used",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Frozen",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onEditDay,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("daily_log_edit_${log.epochDay}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit day log",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Text(
                text = "${eval.pagesRead} pages read • ${eval.minutesRead} minutes",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (log.manualPagesAdjustment != 0 || log.manualMinutesAdjustment != 0) {
                Text(
                    text = "Includes manual adjustment (${log.manualPagesAdjustment}p, ${log.manualMinutesAdjustment}m)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (bookKeys.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${bookKeys.size} ${if (bookKeys.size == 1) "book" else "books"} read",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        bookKeys.forEach { key ->
                            val title = nameByDocKey[key] ?: "Document"
                            val pages = log.perBookPages[key] ?: 0
                            val mins = ((log.perBookMs[key] ?: 0L) / 60_000L).toInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Text(
                                    text = "${pages}p • ${mins}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManualReadingLogDialog(
    initialEpochDay: Long,
    books: List<ShelfBookItem>,
    existingLogs: Map<Long, DailyReadingLog>,
    onDismiss: () -> Unit,
    onSave: (epochDay: Long, pages: Int, minutes: Int, bookDocKey: String?, overwriteDayTotals: Boolean) -> Unit
) {
    var selectedEpochDay by remember(initialEpochDay) { mutableLongStateOf(initialEpochDay) }
    var showDatePicker by remember { mutableStateOf(false) }
    var overwriteTotals by remember { mutableStateOf(false) }

    val existingLog = existingLogs[selectedEpochDay]
    var pagesText by remember(selectedEpochDay, overwriteTotals) {
        mutableStateOf(if (overwriteTotals && existingLog != null) existingLog.effectivePagesRead.toString() else "")
    }
    var minutesText by remember(selectedEpochDay, overwriteTotals) {
        mutableStateOf(if (overwriteTotals && existingLog != null) existingLog.effectiveMinutesRead.toString() else "")
    }

    var selectedBookKey by remember { mutableStateOf<String?>(null) }
    var showBookMenu by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()) }
    val selectedBookName = books.firstOrNull { it.docKey == selectedBookKey }?.fileName ?: "General Reading (No specific book)"

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("manual_log_dialog"),
        title = {
            Text(
                text = "Log Reading Session",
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
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("manual_log_date_btn")
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(dateFormatter.format(Date(TrackerViewModel.epochDayToMillis(selectedEpochDay))))
                }

                // Mode toggle
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = !overwriteTotals,
                        onClick = { overwriteTotals = false },
                        label = { Text("Add to Day") },
                        modifier = Modifier.testTag("manual_log_mode_add")
                    )
                    FilterChip(
                        selected = overwriteTotals,
                        onClick = { overwriteTotals = true },
                        label = { Text("Set Day Total") },
                        modifier = Modifier.testTag("manual_log_mode_overwrite")
                    )
                }

                if (existingLog != null && !overwriteTotals) {
                    Text(
                        text = "Already logged on this date: ${existingLog.effectivePagesRead} pages, ${existingLog.effectiveMinutesRead} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Optional book selector
                Box {
                    OutlinedButton(
                        onClick = { showBookMenu = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = selectedBookName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = showBookMenu,
                        onDismissRequest = { showBookMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("General Reading (No specific book)") },
                            onClick = {
                                selectedBookKey = null
                                showBookMenu = false
                            }
                        )
                        books.take(25).forEach { b ->
                            DropdownMenuItem(
                                text = { Text(b.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                onClick = {
                                    selectedBookKey = b.docKey
                                    showBookMenu = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = pagesText,
                        onValueChange = { input -> pagesText = input.filter { it.isDigit() }.take(4) },
                        label = { Text("Pages") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_log_pages_input")
                    )
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { input -> minutesText = input.filter { it.isDigit() }.take(4) },
                        label = { Text("Minutes") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_log_minutes_input")
                    )
                }
            }
        },
        confirmButton = {
            val pagesVal = pagesText.toIntOrNull() ?: 0
            val minsVal = minutesText.toIntOrNull() ?: 0
            Button(
                onClick = {
                    onSave(selectedEpochDay, pagesVal, minsVal, selectedBookKey, overwriteTotals)
                    onDismiss()
                },
                enabled = overwriteTotals || pagesVal > 0 || minsVal > 0,
                modifier = Modifier.testTag("manual_log_save_btn")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedEpochDay * 86_400_000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMs ->
                            selectedEpochDay = utcMs / 86_400_000L
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
