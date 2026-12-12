package com.example.ui.tracker

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.settings.ReadingStats
import com.example.data.tracker.BookNote
import com.example.data.tracker.ReadingStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingTrackerScreen(
    viewModel: TrackerViewModel,
    onNavigateBack: () -> Unit,
    onOpenBookAtPage: (Uri, Int?) -> Unit,
    onOpenBackupSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val todaySummary by viewModel.todaySummary.collectAsStateWithLifecycle()
    val analytics by viewModel.analytics.collectAsStateWithLifecycle()
    val shelfBooks by viewModel.shelfBooks.collectAsStateWithLifecycle()
    val trackerBooks by viewModel.trackerBooks.collectAsStateWithLifecycle()
    val allBookNotes by viewModel.allBookNotes.collectAsStateWithLifecycle()
    val dailyLogs by viewModel.dailyLogs.collectAsStateWithLifecycle()
    val achievementStatuses by viewModel.achievementStatuses.collectAsStateWithLifecycle()
    val selectedRange by viewModel.selectedRange.collectAsStateWithLifecycle()
    val selectedMetric by viewModel.selectedMetric.collectAsStateWithLifecycle()

    val tabTitles = remember { listOf("Insights & Charts", "Shelves", "Notes & Log") }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabTitles.size })
    val scope = rememberCoroutineScope()

    var selectedDetailBookDocKey by remember { mutableStateOf<String?>(null) }
    var editingNote by remember { mutableStateOf<BookNote?>(null) }
    var showManualLogDialog by remember { mutableStateOf(false) }
    var manualLogInitialEpochDay by remember { mutableLongStateOf(ReadingStats.currentEpochDay()) }
    var showTrackerSettingsSheet by remember { mutableStateOf(false) }
    var unlockedBannerTitle by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.newlyUnlockedAchievement.collect { def ->
            unlockedBannerTitle = def.title
        }
    }

    LaunchedEffect(unlockedBannerTitle) {
        if (unlockedBannerTitle != null) {
            delay(3200)
            unlockedBannerTitle = null
        }
    }

    val totalFinishedCount = remember(trackerBooks) {
        trackerBooks.values.count { it.status == ReadingStatus.FINISHED }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("reading_tracker_screen"),
        topBar = {
            Column {
                TopAppBar(
                    modifier = Modifier.statusBarsPadding(),
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("tracker_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = "Reading Tracker",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${todaySummary.currentStreak}-day streak • $totalFinishedCount ${if (totalFinishedCount == 1) "book" else "books"} finished",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                manualLogInitialEpochDay = ReadingStats.currentEpochDay()
                                showManualLogDialog = true
                            },
                            modifier = Modifier.testTag("tracker_log_session_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Log Manual Reading Session"
                            )
                        }
                        IconButton(
                            onClick = { showTrackerSettingsSheet = true },
                            modifier = Modifier.testTag("tracker_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Tracker Settings"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                PrimaryTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        Tab(
                            selected = pagerState.currentPage == index,
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            },
                            text = {
                                Text(
                                    text = title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (pagerState.currentPage == index) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag("tracker_tab_$index")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> TrackerAnalyticsTab(
                        summary = todaySummary,
                        analytics = analytics,
                        settings = appSettings,
                        selectedRange = selectedRange,
                        selectedMetric = selectedMetric,
                        achievementStatuses = achievementStatuses,
                        onSelectRange = { viewModel.setActivityRange(it) },
                        onSelectMetric = { viewModel.setActivityMetric(it) },
                        onUseFreeze = { epochDay -> viewModel.useManualStreakFreeze(epochDay) },
                        onOpenBook = { uri -> onOpenBookAtPage(uri, null) }
                    )
                    1 -> TrackerShelvesTab(
                        books = shelfBooks,
                        settings = appSettings,
                        onSelectBookDetail = { book -> selectedDetailBookDocKey = book.docKey },
                        onOpenPdf = { uri -> onOpenBookAtPage(uri, null) }
                    )
                    else -> TrackerNotesAndLogTab(
                        notes = allBookNotes,
                        booksMap = trackerBooks,
                        shelfBooks = shelfBooks,
                        dailyLogs = dailyLogs,
                        settings = appSettings,
                        onEditNote = { note -> editingNote = note },
                        onDeleteNote = { noteId -> viewModel.deleteBookNote(noteId) },
                        onJumpToBookPage = { uri, pageIdx -> onOpenBookAtPage(uri, pageIdx) },
                        onOpenManualLogDialog = { epochDay ->
                            manualLogInitialEpochDay = epochDay
                            showManualLogDialog = true
                        }
                    )
                }
            }

            // Celebratory achievement unlocked toast banner
            AnimatedVisibility(
                visible = unlockedBannerTitle != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp, start = 16.dp, end = 16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier.testTag("tracker_achievement_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Achievement Unlocked: ${unlockedBannerTitle.orEmpty()}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }

    val detailDocKey = selectedDetailBookDocKey
    val detailBook = remember(detailDocKey, shelfBooks) {
        if (detailDocKey == null) null else shelfBooks.firstOrNull { it.docKey == detailDocKey }
    }
    if (detailBook != null) {
        val entry = trackerBooks[detailBook.docKey]
        val bookNotes = remember(allBookNotes, detailBook.docKey) {
            allBookNotes.filter { it.docKey == detailBook.docKey }
        }
        BookTrackerDetailSheet(
            docKey = detailBook.docKey,
            uriString = detailBook.uriString,
            fileName = detailBook.fileName,
            pageCount = detailBook.pageCount,
            lastReadPage = detailBook.lastReadPage,
            thumbnailPath = detailBook.thumbnailPath,
            trackerEntry = entry,
            notes = bookNotes,
            etaInfo = detailBook.etaInfo,
            currentReaderPageIndex = detailBook.lastReadPage,
            onSetStatus = { status ->
                viewModel.setBookStatusByKey(
                    docKey = detailBook.docKey,
                    uriString = detailBook.uriString,
                    fileName = detailBook.fileName,
                    pageCount = detailBook.pageCount,
                    status = status
                )
            },
            onSaveRatingAndReview = { rating, review ->
                viewModel.setBookRatingAndReview(
                    docKey = detailBook.docKey,
                    uriString = detailBook.uriString,
                    fileName = detailBook.fileName,
                    pageCount = detailBook.pageCount,
                    rating = rating,
                    reviewComment = review
                )
            },
            onUpdateDates = { started, finished ->
                viewModel.updateBookDates(
                    docKey = detailBook.docKey,
                    uriString = detailBook.uriString,
                    fileName = detailBook.fileName,
                    pageCount = detailBook.pageCount,
                    startedAt = started,
                    finishedAt = finished
                )
            },
            onAddOrUpdateNote = { noteId, pageIdx, type, title, content ->
                viewModel.addOrUpdateBookNote(
                    docKey = detailBook.docKey,
                    fileName = detailBook.fileName,
                    noteId = noteId,
                    pageIndex = pageIdx,
                    noteType = type,
                    title = title,
                    content = content
                )
            },
            onDeleteNote = { noteId -> viewModel.deleteBookNote(noteId) },
            onJumpToPage = { oneIndexedPage ->
                onOpenBookAtPage(Uri.parse(detailBook.uriString), (oneIndexedPage - 1).coerceAtLeast(0))
            },
            onDismiss = { selectedDetailBookDocKey = null }
        )
    }

    val noteToEdit = editingNote
    if (noteToEdit != null) {
        QuickNoteDialog(
            currentPageIndex = noteToEdit.pageIndex,
            existingNote = noteToEdit,
            onDismiss = { editingNote = null },
            onSave = { pageIdx, type, title, content ->
                viewModel.addOrUpdateBookNote(
                    docKey = noteToEdit.docKey,
                    fileName = noteToEdit.fileName,
                    noteId = noteToEdit.id,
                    pageIndex = pageIdx,
                    noteType = type,
                    title = title,
                    content = content
                )
            }
        )
    }

    if (showManualLogDialog) {
        ManualReadingLogDialog(
            initialEpochDay = manualLogInitialEpochDay,
            books = shelfBooks,
            existingLogs = dailyLogs,
            onDismiss = { showManualLogDialog = false },
            onSave = { epochDay, pages, minutes, bookDocKey, overwrite ->
                viewModel.logManualSession(
                    epochDay = epochDay,
                    pages = pages,
                    minutes = minutes,
                    bookDocKey = bookDocKey,
                    overwriteDayTotals = overwrite
                )
            }
        )
    }

    if (showTrackerSettingsSheet) {
        TrackerSettingsSheet(
            settings = appSettings,
            onUpdateDailyGoalMode = { viewModel.updateDailyGoalMode(it) },
            onUpdateDailyPagesTarget = { viewModel.updateDailyPagesTarget(it) },
            onUpdateDailyMinutesTarget = { viewModel.updateDailyMinutesTarget(it) },
            onUpdateYearlyBooksTarget = { viewModel.updateYearlyBooksTarget(it) },
            onUpdateShowHomeGoalWidget = { viewModel.updateShowHomeGoalWidget(it) },
            onUpdateHomeGoalWidgetStyle = { viewModel.updateHomeGoalWidgetStyle(it) },
            onUpdateShowEtaOnCards = { viewModel.updateShowEtaOnCards(it) },
            onUpdateShowTrackerBadgesOnCards = { viewModel.updateShowTrackerBadgesOnCards(it) },
            onUpdateAutoSetCurrentlyReading = { viewModel.updateAutoSetCurrentlyReading(it) },
            onUpdateAutoPromptFinishPercent = { viewModel.updateAutoPromptFinishPercent(it) },
            onUpdatePageDwellSeconds = { viewModel.updatePageDwellSeconds(it) },
            onUpdateStreakFreezePerWeek = { viewModel.updateStreakFreezePerWeek(it) },
            onUpdateWeekStartDay = { viewModel.updateWeekStartDay(it) },
            onUpdateDefaultChartRangeDays = { viewModel.updateDefaultChartRangeDays(it) },
            onUpdateDefaultChartMetric = { viewModel.updateDefaultChartMetric(it) },
            onUpdateHeatmapWeeks = { viewModel.updateHeatmapWeeks(it) },
            onUpdateShowGoalLineOnCharts = { viewModel.updateShowGoalLineOnCharts(it) },
            onOpenBackupSettings = onOpenBackupSettings,
            onResetAllTrackerHistory = { viewModel.resetAllTrackerHistory() },
            onDismiss = { showTrackerSettingsSheet = false }
        )
    }
}
