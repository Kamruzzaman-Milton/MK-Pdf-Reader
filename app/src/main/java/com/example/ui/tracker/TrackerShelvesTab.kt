package com.example.ui.tracker

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.settings.AppSettings
import com.example.data.settings.ReadingStats
import com.example.data.tracker.ReadingStatus
import com.example.ui.home.PdfCoverThumbnail
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class ShelfFilter(val displayName: String, val status: ReadingStatus?) {
    ALL("All", null),
    CURRENTLY_READING("Reading", ReadingStatus.CURRENTLY_READING),
    WANT_TO_READ("Want to Read", ReadingStatus.WANT_TO_READ),
    FINISHED("Finished", ReadingStatus.FINISHED),
    ON_HOLD("On Hold", ReadingStatus.ON_HOLD)
}

enum class ShelfSort(val displayName: String) {
    RECENTLY_ACTIVE("Recently Active"),
    HIGHEST_RATED("Highest Rated"),
    MOST_PROGRESS("Most Progress"),
    TITLE_AZ("Title A-Z"),
    FINISHED_DATE("Finished Date")
}

@Composable
fun TrackerShelvesTab(
    books: List<ShelfBookItem>,
    settings: AppSettings,
    onSelectBookDetail: (ShelfBookItem) -> Unit,
    onOpenPdf: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(ShelfFilter.ALL) }
    var selectedSort by remember { mutableStateOf(ShelfSort.RECENTLY_ACTIVE) }
    var searchQuery by remember { mutableStateOf("") }
    var showSortMenu by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    val countsByFilter = remember(books) {
        mapOf(
            ShelfFilter.ALL to books.size,
            ShelfFilter.CURRENTLY_READING to books.count { it.status == ReadingStatus.CURRENTLY_READING },
            ShelfFilter.WANT_TO_READ to books.count { it.status == ReadingStatus.WANT_TO_READ },
            ShelfFilter.FINISHED to books.count { it.status == ReadingStatus.FINISHED },
            ShelfFilter.ON_HOLD to books.count { it.status == ReadingStatus.ON_HOLD }
        )
    }

    val filteredBooks = remember(books, selectedFilter, selectedSort, searchQuery) {
        val byStatus = if (selectedFilter.status == null) {
            books
        } else {
            books.filter { it.status == selectedFilter.status }
        }
        val query = searchQuery.trim()
        val byQuery = if (query.isEmpty()) {
            byStatus
        } else {
            byStatus.filter { it.fileName.contains(query, ignoreCase = true) }
        }
        when (selectedSort) {
            ShelfSort.RECENTLY_ACTIVE -> byQuery.sortedByDescending { it.updatedAt }
            ShelfSort.HIGHEST_RATED -> byQuery.sortedWith(
                compareByDescending<ShelfBookItem> { it.rating }.thenByDescending { it.updatedAt }
            )
            ShelfSort.MOST_PROGRESS -> byQuery.sortedWith(
                compareByDescending<ShelfBookItem> {
                    if (it.pageCount > 0) (it.lastReadPage + 1).toFloat() / it.pageCount.toFloat() else 0f
                }.thenByDescending { it.updatedAt }
            )
            ShelfSort.TITLE_AZ -> byQuery.sortedBy { it.fileName.lowercase(Locale.ROOT) }
            ShelfSort.FINISHED_DATE -> byQuery.sortedWith(
                compareByDescending<ShelfBookItem> { it.finishedAt ?: 0L }.thenByDescending { it.updatedAt }
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("tracker_shelves_tab")
    ) {
        // Filter chips bar
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ShelfFilter.entries) { filter ->
                val count = countsByFilter[filter] ?: 0
                val label = if (filter == ShelfFilter.ALL) "All ($count)" else "${filter.displayName} ($count)"
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(label) },
                    modifier = Modifier.testTag("shelf_filter_${filter.name}")
                )
            }
        }

        // Search + Sort row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search tracked books...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("shelves_search_input")
            )

            Box {
                IconButton(
                    onClick = { showSortMenu = true },
                    modifier = Modifier.testTag("shelves_sort_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = "Sort shelf"
                    )
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    ShelfSort.entries.forEach { sort ->
                        DropdownMenuItem(
                            text = { Text(sort.displayName) },
                            trailingIcon = if (selectedSort == sort) {
                                { Icon(Icons.Default.Check, contentDescription = null) }
                            } else null,
                            onClick = {
                                selectedSort = sort
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredBooks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .testTag("shelves_empty_state"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(52.dp)
                    )
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "No tracked books match \"$searchQuery\""
                        } else if (selectedFilter != ShelfFilter.ALL) {
                            "Nothing on your \"${selectedFilter.displayName}\" shelf yet"
                        } else {
                            "No tracked books yet"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Open any PDF or long-press a book card to organize your shelves, rate books, and track progress.",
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
                    items = filteredBooks,
                    key = { it.docKey }
                ) { book ->
                    ShelfBookCard(
                        book = book,
                        showEta = settings.showEtaOnCards,
                        dateFormatter = dateFormatter,
                        onClickCard = { onSelectBookDetail(book) },
                        onOpenPdf = { onOpenPdf(Uri.parse(book.uriString)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ShelfBookCard(
    book: ShelfBookItem,
    showEta: Boolean,
    dateFormatter: SimpleDateFormat,
    onClickCard: () -> Unit,
    onOpenPdf: () -> Unit
) {
    val isAmoled = MaterialTheme.colorScheme.background == Color.Black
    val containerColor = if (isAmoled) Color(0xFF0F0F0F) else MaterialTheme.colorScheme.surfaceContainerLow

    val progress = if (book.pageCount > 0) {
        ((book.lastReadPage + 1).toFloat() / book.pageCount.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val progressPct = (progress * 100f).roundToInt()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClickCard)
            .testTag("shelf_book_card_${book.docKey}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Cover thumbnail
            Box(
                modifier = Modifier
                    .size(width = 66.dp, height = 92.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF202020))
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            ) {
                PdfCoverThumbnail(
                    thumbnailPath = book.thumbnailPath,
                    fileName = book.fileName,
                    showTitleOnFallback = false,
                    iconSize = 28.dp,
                    spineWidth = 6.dp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = book.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Status pill + rating + notes badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (book.status != ReadingStatus.NONE) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = book.status.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (book.rating > 0f) {
                        Text(
                            text = String.format(Locale.US, "★ %.1f", book.rating),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFB300)
                        )
                    }
                    if (book.notesCount > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = "${book.notesCount} notes",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${book.notesCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Page progress & ETA
                if (book.pageCount > 0) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    val etaText = if (showEta) book.etaInfo?.formatCompact()?.takeIf { it.isNotBlank() } else null
                    val metaLine = buildString {
                        append("p.${book.lastReadPage + 1}/${book.pageCount} ($progressPct%)")
                        if (etaText != null) append(" • $etaText")
                    }
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (etaText != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Dates / time spent + Open button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val subtitle = buildString {
                        if (book.timeSpentMs > 0) append(ReadingStats.formatDuration(book.timeSpentMs))
                        book.finishedAt?.let { fin ->
                            if (isNotEmpty()) append(" • ")
                            append("Done ${dateFormatter.format(Date(fin))}")
                        } ?: book.startedAt?.let { st ->
                            if (isNotEmpty()) append(" • ")
                            append("Started ${dateFormatter.format(Date(st))}")
                        }
                    }
                    Text(
                        text = subtitle.ifEmpty { "Tap for rating & notes" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    FilledTonalButton(
                        onClick = onOpenPdf,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("shelf_open_pdf_${book.docKey}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Open", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
