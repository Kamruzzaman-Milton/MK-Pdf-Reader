package com.example.ui.home

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.backup.BackupManager
import com.example.data.db.PdfRecentItem
import com.example.data.library.LibraryPdf
import com.example.data.library.LibraryRoot
import com.example.data.library.LibraryRootStatus
import com.example.data.library.LibraryThumbnailStore
import com.example.data.library.ScanState
import com.example.data.pdf.PdfDocumentStorage
import com.example.data.settings.AppAccent
import com.example.data.settings.AppSettings
import com.example.data.settings.AppThemeMode
import com.example.data.settings.DailyGoalMode
import com.example.data.settings.LibraryFilter
import com.example.data.settings.LibrarySort
import com.example.data.settings.ReadingStats
import com.example.data.settings.RecentViewMode
import com.example.data.tracker.BookEtaInfo
import com.example.data.tracker.BookTrackerEntry
import com.example.data.tracker.ReadingStatus
import com.example.data.tracker.TodayGoalSummary
import com.example.ui.tracker.BookTrackerDetailSheet
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenPdfUri: (Uri) -> Unit,
    onLaunchFilePicker: () -> Unit,
    libraryRoots: List<LibraryRoot> = emptyList(),
    libraryScanState: ScanState = ScanState.Idle,
    onOpenLibraryFolder: (String) -> Unit = {},
    onOpenLibrarySettings: () -> Unit = {},
    onOpenTracker: () -> Unit = {},
    onOpenTrackerSettings: () -> Unit = {},
    requestOpenSettingsSheet: Boolean = false,
    onOpenSettingsSheetHandled: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val recentPdfs by viewModel.recentPdfs.collectAsStateWithLifecycle()
    val visibleRecents by viewModel.visibleRecents.collectAsStateWithLifecycle()
    val librarySearchResults by viewModel.librarySearchResults.collectAsStateWithLifecycle()
    val storageUsedBytes by viewModel.storageUsedBytes.collectAsStateWithLifecycle()
    val isBackupBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val isGeneratingSample by viewModel.isGeneratingSample.collectAsStateWithLifecycle()
    val todaySummary by viewModel.todaySummary.collectAsStateWithLifecycle()
    val trackerBooks by viewModel.trackerBooks.collectAsStateWithLifecycle()
    val allBookNotes by viewModel.allBookNotes.collectAsStateWithLifecycle()
    val noteCountsByDocKey by viewModel.noteCountsByDocKey.collectAsStateWithLifecycle()

    var showMoreMenu by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showClearConfirmation by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var includeThumbnailsInBackup by remember { mutableStateOf(true) }
    var backupResultTitle by remember { mutableStateOf<String?>(null) }
    var backupResultMessage by remember { mutableStateOf<String?>(null) }
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showGoalEditDialog by remember { mutableStateOf(false) }
    var selectedTrackerItem by remember { mutableStateOf<PdfRecentItem?>(null) }
    val searchFocusRequester = remember { FocusRequester() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var todayMs by remember { mutableStateOf(ReadingStats.todayMs(context)) }
    var streakDays by remember { mutableStateOf(ReadingStats.streakDays(context)) }
    var hasFullStorageAccess by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Environment.isExternalStorageManager()
            } else {
                true
            }
        )
    }
    var showStorageBanner by remember { mutableStateOf(!hasFullStorageAccess) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshRecents()
                todayMs = ReadingStats.todayMs(context)
                streakDays = ReadingStats.streakDays(context)
                val hasAccess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Environment.isExternalStorageManager()
                } else {
                    true
                }
                hasFullStorageAccess = hasAccess
                if (hasAccess) showStorageBanner = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val requestStorageAccess: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                try {
                    val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    context.startActivity(intent)
                } catch (ignored: Exception) {}
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { destUri: Uri? ->
        if (destUri != null) {
            viewModel.exportBackup(destUri, includeThumbnailsInBackup) { res ->
                res.onSuccess { summary ->
                    backupResultTitle = "Backup Exported"
                    val thumbsPart = if (summary.thumbnailsCount > 0) {
                        ", ${summary.thumbnailsCount} thumbnails"
                    } else ""
                    backupResultMessage = "Saved ${summary.recentsCount} recents, ${summary.bookmarksCount} bookmarks, ${summary.libraryRootsCount} folders$thumbsPart."
                }.onFailure { err ->
                    backupResultTitle = "Backup Export Failed"
                    backupResultMessage = err.message ?: "Unable to write backup archive."
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { srcUri: Uri? ->
        if (srcUri != null) {
            viewModel.importBackup(srcUri) { res ->
                res.onSuccess { summary ->
                    backupResultTitle = "Backup Imported"
                    val thumbsPart = if (summary.thumbnailsRestored > 0) {
                        " (${summary.thumbnailsRestored} thumbnails)"
                    } else ""
                    backupResultMessage = "Restored ${summary.recentsRestored} recents, ${summary.bookmarksRestored} bookmarks, ${summary.rootsRestored} folders$thumbsPart."
                }.onFailure { err ->
                    backupResultTitle = "Invalid Backup File"
                    backupResultMessage = err.message ?: "The selected file is not a valid MK PDF Reader backup."
                }
            }
        }
    }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            searchFocusRequester.requestFocus()
        }
    }

    LaunchedEffect(isSearchActive, searchQuery) {
        viewModel.setHomeSearchQuery(if (isSearchActive) searchQuery else "")
    }

    LaunchedEffect(requestOpenSettingsSheet) {
        if (requestOpenSettingsSheet) {
            showSettingsSheet = true
            onOpenSettingsSheetHandled()
        }
    }

    BackHandler(enabled = isSearchActive) {
        isSearchActive = false
        searchQuery = ""
    }

    val filteredPdfs = remember(visibleRecents, searchQuery) {
        if (searchQuery.isBlank()) {
            visibleRecents
        } else {
            visibleRecents.filter { it.fileName.contains(searchQuery.trim(), ignoreCase = true) }
        }
    }

    val latestPdf = remember(recentPdfs) {
        recentPdfs.maxByOrNull { it.recent_timestamp }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (isSearchActive) {
                TopAppBar(
                    modifier = Modifier.statusBarsPadding(),
                    title = {
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search recent PDFs...", fontSize = 15.sp) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Clear",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                                .testTag("recent_search_input")
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            isSearchActive = false
                            searchQuery = ""
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Search")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            } else {
                TopAppBar(
                    modifier = Modifier.statusBarsPadding(),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.app_tagline),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        // Reading Tracker Hub button
                        IconButton(
                            onClick = onOpenTracker,
                            modifier = Modifier.testTag("home_tracker_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Insights,
                                contentDescription = "Reading Tracker",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Quick Toggle between Grid and List view
                        IconButton(
                            onClick = { viewModel.toggleRecentViewMode() },
                            modifier = Modifier.testTag("home_view_mode_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (appSettings.recentViewMode == RecentViewMode.GRID) {
                                    Icons.Default.ViewList
                                } else {
                                    Icons.Default.GridView
                                },
                                contentDescription = if (appSettings.recentViewMode == RecentViewMode.GRID) {
                                    "Switch to List View"
                                } else {
                                    "Switch to Grid View"
                                },
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Settings Button: Contains view change & theme options (including AMOLED dark)
                        IconButton(
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier.testTag("home_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings & Appearance",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Overflow Options Menu
                        Box {
                            IconButton(
                                onClick = { showMoreMenu = true },
                                modifier = Modifier.testTag("home_more_menu_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.open_sample_pdf)) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        viewModel.openSamplePdf { sampleUri ->
                                            onOpenPdfUri(sampleUri)
                                        }
                                    }
                                )
                                if (recentPdfs.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.clear_recents)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.ClearAll, contentDescription = null)
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            showClearConfirmation = true
                                        }
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val onOpenItem: (PdfRecentItem) -> Unit = { item ->
                val targetUri = when {
                    item.uriString.startsWith("content://") || item.uriString.startsWith("file://") -> {
                        Uri.parse(item.uriString)
                    }
                    !item.localFilePath.isNullOrBlank() && item.localFilePath.startsWith("/") -> {
                        Uri.fromFile(File(item.localFilePath))
                    }
                    item.pdf_path.startsWith("/") -> {
                        Uri.fromFile(File(item.pdf_path))
                    }
                    else -> Uri.parse(item.uriString)
                }
                onOpenPdfUri(targetUri)
            }

            if (appSettings.recentViewMode == RecentViewMode.GRID) {
                // ==================== GRID VIEW (2 Columns with Larger Book Covers) ====================
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 100.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (!isSearchActive) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            LibraryFolderStrip(
                                roots = libraryRoots,
                                scanState = libraryScanState,
                                onOpenRoot = { root -> onOpenLibraryFolder("${root.id}|") },
                                onOpenSettings = onOpenLibrarySettings
                            )
                        }
                    }

                    if (!hasFullStorageAccess && showStorageBanner) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            StorageAccessBanner(
                                onGrant = requestStorageAccess,
                                onDismiss = { showStorageBanner = false }
                            )
                        }
                    }

                    if (latestPdf != null && !isSearchActive) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ContinueReadingSection(
                                item = latestPdf,
                                onResume = { onOpenItem(latestPdf) }
                            )
                        }
                    }

                    if (!isSearchActive && appSettings.showHomeGoalWidget) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            val motivationLine = remember(todaySummary, appSettings) {
                                buildHomeMotivationLine(todaySummary)
                            }
                            HomeGoalWidget(
                                summary = todaySummary,
                                settings = appSettings,
                                onClickWidget = onOpenTracker,
                                onCycleGoalMode = { viewModel.cycleDailyGoalMode() },
                                onEditGoals = { showGoalEditDialog = true },
                                motivationSubtitle = motivationLine
                            )
                        }
                    }

                    // Header Section
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        RecentHeaderRow(
                            isSearchActive = isSearchActive,
                            searchQuery = searchQuery,
                            recentCount = visibleRecents.size,
                            filteredCount = filteredPdfs.size
                        )
                    }

                    // Filter & Sort Row
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LibraryFilterSortRow(
                            currentFilter = appSettings.libraryFilter,
                            currentSort = appSettings.librarySort,
                            onSelectFilter = { viewModel.setLibraryFilter(it) },
                            onSelectSort = { viewModel.setLibrarySort(it) }
                        )
                    }

                    val hasLibraryMatches = isSearchActive && searchQuery.trim().length >= 2 && librarySearchResults.isNotEmpty()

                    if (recentPdfs.isEmpty() && !hasLibraryMatches && (!isSearchActive || searchQuery.isBlank())) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyRecentsView(
                                onOpenSample = {
                                    viewModel.openSamplePdf { sampleUri -> onOpenPdfUri(sampleUri) }
                                },
                                isGeneratingSample = isGeneratingSample
                            )
                        }
                    } else if (filteredPdfs.isEmpty() && !hasLibraryMatches) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            if (searchQuery.isNotBlank()) {
                                NoSearchResultsView(searchQuery = searchQuery)
                            } else {
                                NoFilterResultsView(
                                    filter = appSettings.libraryFilter,
                                    onShowAll = { viewModel.setLibraryFilter(LibraryFilter.ALL) }
                                )
                            }
                        }
                    } else if (filteredPdfs.isNotEmpty()) {
                        items(
                            items = filteredPdfs,
                            key = { it.uriString }
                        ) { item ->
                            val docKey = remember(item.uriString) {
                                PdfDocumentStorage.getDocumentKey(Uri.parse(item.uriString))
                            }
                            val isFav = remember(docKey, appSettings.favoriteKeys) {
                                docKey in appSettings.favoriteKeys
                            }
                            val entry = trackerBooks[docKey]
                            val noteCount = noteCountsByDocKey[docKey] ?: 0
                            val etaInfo = remember(item, entry, todaySummary.pagesPerHour) {
                                viewModel.computeEta(item, entry)
                            }
                            RecentPdfGridCard(
                                item = item,
                                isFavorite = isFav,
                                trackerEntry = entry,
                                noteCount = noteCount,
                                etaInfo = etaInfo,
                                showBadges = appSettings.showTrackerBadgesOnCards,
                                showEta = appSettings.showEtaOnCards,
                                onClick = { onOpenItem(item) },
                                onLongClick = { selectedTrackerItem = item },
                                onToggleFavorite = { viewModel.toggleFavorite(item) },
                                onDelete = { viewModel.removeRecent(item.pdf_path) }
                            )
                        }
                    }

                    if (hasLibraryMatches) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            InLibrarySearchHeader(count = librarySearchResults.size)
                        }
                        items(
                            items = librarySearchResults,
                            key = { "lib_search_${it.path ?: it.uri}" },
                            span = { GridItemSpan(maxLineSpan) }
                        ) { pdf ->
                            val targetUri = remember(pdf.path, pdf.uri) {
                                resolveLibrarySearchUri(pdf)
                            }
                            val recentThumb = remember(pdf.path, pdf.uri, recentPdfs) {
                                findRecentThumbnailPath(pdf, recentPdfs)
                            }
                            HomeLibrarySearchRow(
                                pdf = pdf,
                                targetUri = targetUri,
                                recentThumbnailPath = recentThumb,
                                onClick = { onOpenPdfUri(targetUri) }
                            )
                        }
                    }
                }
            } else {
                // ==================== LIST VIEW (with Enlarged Book Covers) ====================
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 100.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!isSearchActive) {
                        item {
                            LibraryFolderStrip(
                                roots = libraryRoots,
                                scanState = libraryScanState,
                                onOpenRoot = { root -> onOpenLibraryFolder("${root.id}|") },
                                onOpenSettings = onOpenLibrarySettings
                            )
                        }
                    }

                    if (!hasFullStorageAccess && showStorageBanner) {
                        item {
                            StorageAccessBanner(
                                onGrant = requestStorageAccess,
                                onDismiss = { showStorageBanner = false }
                            )
                        }
                    }

                    if (latestPdf != null && !isSearchActive) {
                        item {
                            ContinueReadingSection(
                                item = latestPdf,
                                onResume = { onOpenItem(latestPdf) }
                            )
                        }
                    }

                    if (!isSearchActive && appSettings.showHomeGoalWidget) {
                        item {
                            val motivationLine = remember(todaySummary, appSettings) {
                                buildHomeMotivationLine(todaySummary)
                            }
                            HomeGoalWidget(
                                summary = todaySummary,
                                settings = appSettings,
                                onClickWidget = onOpenTracker,
                                onCycleGoalMode = { viewModel.cycleDailyGoalMode() },
                                onEditGoals = { showGoalEditDialog = true },
                                motivationSubtitle = motivationLine
                            )
                        }
                    }

                    // Header Section
                    item {
                        RecentHeaderRow(
                            isSearchActive = isSearchActive,
                            searchQuery = searchQuery,
                            recentCount = visibleRecents.size,
                            filteredCount = filteredPdfs.size
                        )
                    }

                    // Filter & Sort Row
                    item {
                        LibraryFilterSortRow(
                            currentFilter = appSettings.libraryFilter,
                            currentSort = appSettings.librarySort,
                            onSelectFilter = { viewModel.setLibraryFilter(it) },
                            onSelectSort = { viewModel.setLibrarySort(it) }
                        )
                    }

                    val hasLibraryMatches = isSearchActive && searchQuery.trim().length >= 2 && librarySearchResults.isNotEmpty()

                    if (recentPdfs.isEmpty() && !hasLibraryMatches && (!isSearchActive || searchQuery.isBlank())) {
                        item {
                            EmptyRecentsView(
                                onOpenSample = {
                                    viewModel.openSamplePdf { sampleUri -> onOpenPdfUri(sampleUri) }
                                },
                                isGeneratingSample = isGeneratingSample
                            )
                        }
                    } else if (filteredPdfs.isEmpty() && !hasLibraryMatches) {
                        item {
                            if (searchQuery.isNotBlank()) {
                                NoSearchResultsView(searchQuery = searchQuery)
                            } else {
                                NoFilterResultsView(
                                    filter = appSettings.libraryFilter,
                                    onShowAll = { viewModel.setLibraryFilter(LibraryFilter.ALL) }
                                )
                            }
                        }
                    } else if (filteredPdfs.isNotEmpty()) {
                        items(
                            items = filteredPdfs,
                            key = { it.uriString }
                        ) { item ->
                            val docKey = remember(item.uriString) {
                                PdfDocumentStorage.getDocumentKey(Uri.parse(item.uriString))
                            }
                            val isFav = remember(docKey, appSettings.favoriteKeys) {
                                docKey in appSettings.favoriteKeys
                            }
                            val entry = trackerBooks[docKey]
                            val noteCount = noteCountsByDocKey[docKey] ?: 0
                            val etaInfo = remember(item, entry, todaySummary.pagesPerHour) {
                                viewModel.computeEta(item, entry)
                            }
                            RecentPdfCard(
                                item = item,
                                isFavorite = isFav,
                                trackerEntry = entry,
                                noteCount = noteCount,
                                etaInfo = etaInfo,
                                showBadges = appSettings.showTrackerBadgesOnCards,
                                showEta = appSettings.showEtaOnCards,
                                onClick = { onOpenItem(item) },
                                onLongClick = { selectedTrackerItem = item },
                                onToggleFavorite = { viewModel.toggleFavorite(item) },
                                onDelete = { viewModel.removeRecent(item.pdf_path) }
                            )
                        }
                    }

                    if (hasLibraryMatches) {
                        item {
                            InLibrarySearchHeader(count = librarySearchResults.size)
                        }
                        items(
                            items = librarySearchResults,
                            key = { "lib_search_${it.path ?: it.uri}" }
                        ) { pdf ->
                            val targetUri = remember(pdf.path, pdf.uri) {
                                resolveLibrarySearchUri(pdf)
                            }
                            val recentThumb = remember(pdf.path, pdf.uri, recentPdfs) {
                                findRecentThumbnailPath(pdf, recentPdfs)
                            }
                            HomeLibrarySearchRow(
                                pdf = pdf,
                                targetUri = targetUri,
                                recentThumbnailPath = recentThumb,
                                onClick = { onOpenPdfUri(targetUri) }
                            )
                        }
                    }
                }
            }

            // Bottom Floating Action Buttons: Search (Bottom-Left) & Open PDF (Bottom-Right)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                // Floating Search Button at Left Bottom
                FloatingActionButton(
                    onClick = {
                        isSearchActive = !isSearchActive
                        if (!isSearchActive) searchQuery = ""
                    },
                    containerColor = if (isSearchActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (isSearchActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .testTag("home_search_pdf_fab")
                        .size(56.dp)
                        .shadow(elevation = 6.dp, shape = CircleShape)
                ) {
                    Icon(
                        imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = if (isSearchActive) "Close Search" else "Search Recent PDFs",
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Floating Add PDF Button at Right Bottom
                FloatingActionButton(
                    onClick = onLaunchFilePicker,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .testTag("home_add_pdf_fab")
                        .size(60.dp)
                        .shadow(elevation = 6.dp, shape = CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.open_pdf),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }

    // Settings Bottom Sheet (Contains View Mode, AMOLED Dark and Themes, Accent Color, Library Folders, Backup & Data, Guide, Clear)
    if (showSettingsSheet) {
        HomeSettingsSheet(
            currentSettings = appSettings,
            storageUsedBytes = storageUsedBytes,
            isBackupBusy = isBackupBusy,
            onRefreshStorageUsed = { viewModel.refreshStorageUsed() },
            onSelectViewMode = { mode ->
                viewModel.setRecentViewMode(mode)
            },
            onSelectTheme = { theme ->
                viewModel.setAppThemeMode(theme)
            },
            onSelectAccent = { accent ->
                viewModel.setAppAccent(accent)
            },
            onOpenLibraryFolders = {
                showSettingsSheet = false
                onOpenLibrarySettings()
            },
            onOpenTrackerSettings = {
                showSettingsSheet = false
                onOpenTrackerSettings()
            },
            onExportBackup = {
                showSettingsSheet = false
                includeThumbnailsInBackup = true
                showExportDialog = true
            },
            onImportBackup = {
                showSettingsSheet = false
                importBackupLauncher.launch(
                    arrayOf(
                        "application/zip",
                        "application/x-zip-compressed",
                        "application/octet-stream",
                        "*/*"
                    )
                )
            },
            onClearLibThumbnailCache = {
                viewModel.clearLibThumbnailCache()
            },
            onClearTocCache = {
                viewModel.clearTocCache()
            },
            onOpenSample = {
                showSettingsSheet = false
                viewModel.openSamplePdf { sampleUri -> onOpenPdfUri(sampleUri) }
            },
            onClearRecents = {
                showSettingsSheet = false
                showClearConfirmation = true
            },
            hasRecents = recentPdfs.isNotEmpty(),
            onDismiss = { showSettingsSheet = false }
        )
    }

    // Export Backup Confirmation Dialog
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Export Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Save your recent documents, reading progress, bookmarks, settings, reading stats, and library folders to a portable ZIP archive.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { includeThumbnailsInBackup = !includeThumbnailsInBackup }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = includeThumbnailsInBackup,
                            onCheckedChange = { includeThumbnailsInBackup = it }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Include thumbnails",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExportDialog = false
                        exportBackupLauncher.launch(BackupManager.defaultBackupFileName())
                    },
                    modifier = Modifier.testTag("backup_export_confirm_btn")
                ) {
                    Text("Export")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Backup Progress Dialog
    if (isBackupBusy) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Backup in Progress") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Text("Please wait…", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {}
        )
    }

    // Backup Result / Error Dialog
    if (backupResultTitle != null && backupResultMessage != null) {
        AlertDialog(
            onDismissRequest = {
                backupResultTitle = null
                backupResultMessage = null
            },
            title = { Text(backupResultTitle ?: "") },
            text = { Text(backupResultMessage ?: "") },
            confirmButton = {
                TextButton(
                    onClick = {
                        backupResultTitle = null
                        backupResultMessage = null
                    },
                    modifier = Modifier.testTag("backup_result_ok_btn")
                ) {
                    Text("OK")
                }
            }
        )
    }

    // Clear Recents Confirmation Dialog
    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Clear All Recent PDFs?") },
            text = { Text("This will remove all documents from your recent reading history. Your original files will not be deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirmation = false
                        viewModel.clearAllRecents()
                    }
                ) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showGoalEditDialog) {
        QuickGoalEditDialog(
            settings = appSettings,
            onDismiss = { showGoalEditDialog = false },
            onSave = { mode, pagesTarget, minutesTarget, yearlyTarget, widgetStyle ->
                viewModel.updateGoalConfig(mode, pagesTarget, minutesTarget, yearlyTarget, widgetStyle)
            }
        )
    }

    val trackerTarget = selectedTrackerItem
    if (trackerTarget != null) {
        val docKey = remember(trackerTarget.uriString) {
            PdfDocumentStorage.getDocumentKey(Uri.parse(trackerTarget.uriString))
        }
        val entry = trackerBooks[docKey]
        val bookNotes = remember(allBookNotes, docKey) {
            allBookNotes.filter { it.docKey == docKey }
        }
        val etaInfo = remember(trackerTarget, entry, todaySummary.pagesPerHour) {
            viewModel.computeEta(trackerTarget, entry)
        }
        BookTrackerDetailSheet(
            docKey = docKey,
            uriString = trackerTarget.uriString,
            fileName = trackerTarget.fileName,
            pageCount = trackerTarget.pageCount,
            lastReadPage = trackerTarget.lastReadPage,
            thumbnailPath = trackerTarget.thumbnailPath,
            trackerEntry = entry,
            notes = bookNotes,
            etaInfo = etaInfo,
            onSetStatus = { status ->
                viewModel.setBookStatus(
                    docKey = docKey,
                    uriString = trackerTarget.uriString,
                    fileName = trackerTarget.fileName,
                    pageCount = trackerTarget.pageCount,
                    status = status
                )
            },
            onSaveRatingAndReview = { rating, review ->
                viewModel.setBookRatingAndReview(
                    docKey = docKey,
                    uriString = trackerTarget.uriString,
                    fileName = trackerTarget.fileName,
                    pageCount = trackerTarget.pageCount,
                    rating = rating,
                    reviewComment = review
                )
            },
            onUpdateDates = { startedAt, finishedAt ->
                viewModel.updateBookDates(
                    docKey = docKey,
                    uriString = trackerTarget.uriString,
                    fileName = trackerTarget.fileName,
                    pageCount = trackerTarget.pageCount,
                    startedAt = startedAt,
                    finishedAt = finishedAt
                )
            },
            onAddOrUpdateNote = { noteId, pageIdx, type, title, content ->
                viewModel.addOrUpdateBookNote(
                    docKey = docKey,
                    fileName = trackerTarget.fileName,
                    noteId = noteId,
                    pageIndex = pageIdx,
                    noteType = type,
                    title = title,
                    content = content
                )
            },
            onDeleteNote = { noteId -> viewModel.deleteBookNote(noteId) },
            onDismiss = { selectedTrackerItem = null }
        )
    }
}

@Composable
private fun StorageAccessBanner(
    onGrant: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.FolderOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Storage Access Recommended",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Grant storage access to prevent Android from dropping file permissions across app restarts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onGrant,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Enable", fontSize = 12.sp)
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun RecentHeaderRow(
    isSearchActive: Boolean,
    searchQuery: String,
    recentCount: Int,
    filteredCount: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isSearchActive && searchQuery.isNotBlank()) "Search Results" else stringResource(R.string.recent_documents),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (recentCount > 0) {
            Text(
                text = if (isSearchActive && searchQuery.isNotBlank()) "$filteredCount found" else "$recentCount items",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ContinueReadingSection(
    item: PdfRecentItem,
    onResume: () -> Unit
) {
    val total = item.pageCount
    val currentPage = if (total > 0) (item.lastReadPage + 1).coerceIn(1, total) else (item.lastReadPage + 1).coerceAtLeast(1)
    val progress = if (total > 0) (currentPage.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    val percent = (progress * 100f).roundToInt()
    val pagesLeft = if (total > 0) (total - currentPage).coerceAtLeast(0) else 0

    Column(modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(3.dp, RoundedCornerShape(18.dp))
                .clickable(onClick = onResume)
                .testTag("continue_reading_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 68.dp, height = 94.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF222222))
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                ) {
                    PdfCoverThumbnail(
                        item = item,
                        showTitleOnFallback = false,
                        iconSize = 30.dp
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CONTINUE READING",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (total > 0) {
                            "Page $currentPage of $total • $percent% • $pagesLeft pages left"
                        } else {
                            "Page $currentPage"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onResume,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Resume",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryFilterSortRow(
    currentFilter: LibraryFilter,
    currentSort: LibrarySort,
    onSelectFilter: (LibraryFilter) -> Unit,
    onSelectSort: (LibrarySort) -> Unit
) {
    var showSortMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LibraryFilter.entries) { filter ->
                FilterChip(
                    selected = currentFilter == filter,
                    onClick = { onSelectFilter(filter) },
                    label = { Text(filter.displayName) },
                    modifier = Modifier.testTag("library_filter_${filter.name}")
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box {
            IconButton(
                onClick = { showSortMenu = true },
                modifier = Modifier.testTag("library_sort_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Sort,
                    contentDescription = "Sort library",
                    tint = if (currentSort != LibrarySort.RECENT) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            DropdownMenu(
                expanded = showSortMenu,
                onDismissRequest = { showSortMenu = false }
            ) {
                LibrarySort.entries.forEach { sort ->
                    DropdownMenuItem(
                        text = { Text(sort.displayName) },
                        trailingIcon = if (currentSort == sort) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else null,
                        onClick = {
                            showSortMenu = false
                            onSelectSort(sort)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PdfCoverThumbnail(
    item: PdfRecentItem,
    showTitleOnFallback: Boolean,
    iconSize: androidx.compose.ui.unit.Dp,
    spineWidth: androidx.compose.ui.unit.Dp = 6.dp
) {
    PdfCoverThumbnail(
        thumbnailPath = item.thumbnailPath,
        fileName = item.fileName,
        showTitleOnFallback = showTitleOnFallback,
        iconSize = iconSize,
        spineWidth = spineWidth
    )
}

@Composable
fun PdfCoverThumbnail(
    thumbnailPath: String?,
    fileName: String,
    showTitleOnFallback: Boolean,
    iconSize: androidx.compose.ui.unit.Dp,
    spineWidth: androidx.compose.ui.unit.Dp = 6.dp
) {
    val thumbnailBitmap = remember(thumbnailPath) {
        thumbnailPath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                try {
                    BitmapFactory.decodeFile(path)
                } catch (e: Exception) {
                    null
                }
            } else null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (thumbnailBitmap != null) {
            Image(
                bitmap = thumbnailBitmap.asImageBitmap(),
                contentDescription = "Cover of $fileName",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (showTitleOnFallback) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(iconSize)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = fileName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }

        // Realistic Book Spine Shadow on left edge
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(spineWidth)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0x55000000),
                            Color(0x15000000),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

/**
 * Large Book Cover Card for GRID VIEW (Book shelf / Cover gallery layout)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentPdfGridCard(
    item: PdfRecentItem,
    isFavorite: Boolean,
    trackerEntry: BookTrackerEntry? = null,
    noteCount: Int = 0,
    etaInfo: BookEtaInfo? = null,
    showBadges: Boolean = true,
    showEta: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    val progress = if (item.pageCount > 0) {
        ((item.lastReadPage + 1).toFloat() / item.pageCount.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("recent_pdf_grid_card_${item.uriString.hashCode()}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Large Book Cover (190dp height for prominent book cover appearance)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(Color(0xFF202020))
            ) {
                PdfCoverThumbnail(
                    item = item,
                    showTitleOnFallback = true,
                    iconSize = 48.dp,
                    spineWidth = 10.dp
                )

                // Page count badge overlay at bottom right of cover
                if (item.pageCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xCC000000))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "p. ${item.lastReadPage + 1}/${item.pageCount}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Tracker status / rating / note badge overlay at top-left of cover
                val hasStatusBadge = showBadges && trackerEntry != null && trackerEntry.status != ReadingStatus.NONE
                val hasRatingBadge = showBadges && trackerEntry != null && trackerEntry.rating > 0f
                val hasNoteBadge = showBadges && noteCount > 0
                if (hasStatusBadge || hasRatingBadge || hasNoteBadge) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasStatusBadge) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xCC000000))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = trackerEntry!!.status.shortLabel,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (hasRatingBadge) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xCC000000))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "★%.1f", trackerEntry!!.rating),
                                    color = Color(0xFFFFD54F),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (hasNoteBadge) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xCC000000))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.EditNote,
                                        contentDescription = "$noteCount notes",
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "$noteCount",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Reading Progress Bar at the base of the cover
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.5.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color(0x33000000),
                )
            }

            // Info section below cover
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatTimeAgo(item.lastOpenedTimestamp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val etaText = if (showEta) etaInfo?.formatCompact()?.takeIf { it.isNotBlank() } else null
                        if (etaText != null) {
                            Text(
                                text = etaText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (item.fileSize > 0) {
                            Text(
                                text = formatFileSize(item.fileSize),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("favorite_grid_${item.uriString.hashCode()}")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("delete_grid_recent_btn_${item.uriString.hashCode()}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.remove),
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

/**
 * Large Book Cover Card for LIST VIEW (Clean row layout with enlarged cover)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentPdfCard(
    item: PdfRecentItem,
    isFavorite: Boolean,
    trackerEntry: BookTrackerEntry? = null,
    noteCount: Int = 0,
    etaInfo: BookEtaInfo? = null,
    showBadges: Boolean = true,
    showEta: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    val progress = if (item.pageCount > 0) {
        ((item.lastReadPage + 1).toFloat() / item.pageCount.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("recent_pdf_card_${item.uriString.hashCode()}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Enlarged Book Cover (68dp x 94dp) with page badge and spine shadow
            Box(
                modifier = Modifier
                    .size(width = 68.dp, height = 94.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF222222))
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            ) {
                PdfCoverThumbnail(
                    item = item,
                    showTitleOnFallback = false,
                    iconSize = 32.dp,
                    spineWidth = 6.dp
                )

                // Page badge at bottom-right of cover
                if (item.pageCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xCC000000))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "p.${item.lastReadPage + 1}",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Book Details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Page ${item.lastReadPage + 1} of ${item.pageCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = " • ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatTimeAgo(item.lastOpenedTimestamp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val etaText = if (showEta) etaInfo?.formatCompact()?.takeIf { it.isNotBlank() } else null
                val metaParts = buildList {
                    if (item.fileSize > 0) add(formatFileSize(item.fileSize))
                    if (etaText != null) add(etaText)
                }
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (etaText != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val hasStatusBadge = showBadges && trackerEntry != null && trackerEntry.status != ReadingStatus.NONE
                val hasRatingBadge = showBadges && trackerEntry != null && trackerEntry.rating > 0f
                val hasNoteBadge = showBadges && noteCount > 0
                if (hasStatusBadge || hasRatingBadge || hasNoteBadge) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasStatusBadge) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = trackerEntry!!.status.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (hasRatingBadge) {
                            Text(
                                text = String.format(Locale.US, "★ %.1f", trackerEntry!!.rating),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFB300)
                            )
                        }
                        if (hasNoteBadge) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = "$noteCount notes",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "$noteCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("favorite_${item.uriString.hashCode()}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_recent_btn_${item.uriString.hashCode()}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = stringResource(R.string.remove),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Settings & Appearance Bottom Sheet
 * Contains:
 * 1. View Change Options (Grid View vs List View)
 * 2. Theme Changing Options (AMOLED Dark, Dark, Light, System Default)
 * 3. Quick Demo and Clear Recents
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeSettingsSheet(
    currentSettings: AppSettings,
    storageUsedBytes: Long,
    isBackupBusy: Boolean,
    onRefreshStorageUsed: () -> Unit,
    onSelectViewMode: (RecentViewMode) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectAccent: (AppAccent) -> Unit,
    onOpenLibraryFolders: () -> Unit = {},
    onOpenTrackerSettings: () -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onClearLibThumbnailCache: () -> Unit = {},
    onClearTocCache: () -> Unit = {},
    onOpenSample: () -> Unit,
    onClearRecents: () -> Unit,
    hasRecents: Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        onRefreshStorageUsed()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Display & Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ==================== SECTION 1: VIEW CHANGE OPTIONS ====================
            Text(
                text = "RECENT VIEW LAYOUT",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Grid View Option
                ViewModeSelectorCard(
                    title = "Grid View",
                    subtitle = "Large book covers",
                    icon = Icons.Default.GridView,
                    isSelected = currentSettings.recentViewMode == RecentViewMode.GRID,
                    onClick = { onSelectViewMode(RecentViewMode.GRID) },
                    modifier = Modifier.weight(1f)
                )

                // List View Option
                ViewModeSelectorCard(
                    title = "List View",
                    subtitle = "Detailed reading list",
                    icon = Icons.Default.ViewList,
                    isSelected = currentSettings.recentViewMode == RecentViewMode.LIST,
                    onClick = { onSelectViewMode(RecentViewMode.LIST) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // ==================== SECTION 2: THEME CHANGING OPTIONS ====================
            Text(
                text = "APP THEME",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            // AMOLED Dark Theme Option (Highlighted as requested)
            ThemeOptionCard(
                title = "AMOLED Dark",
                description = "Pure pitch black (#000000) for OLED displays & battery saving",
                icon = Icons.Default.DarkMode,
                badgeText = "OLED Black",
                badgeColor = MaterialTheme.colorScheme.primary,
                isSelected = currentSettings.appThemeMode == AppThemeMode.AMOLED,
                onClick = { onSelectTheme(AppThemeMode.AMOLED) }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Dark Theme Option
            ThemeOptionCard(
                title = "Dark Theme",
                description = "Modern dark surfaces with comfortable reading contrast",
                icon = Icons.Default.DarkMode,
                isSelected = currentSettings.appThemeMode == AppThemeMode.DARK,
                onClick = { onSelectTheme(AppThemeMode.DARK) }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Light Theme Option
            ThemeOptionCard(
                title = "Light Theme",
                description = "Clean, bright layout for daylight environments",
                icon = Icons.Default.LightMode,
                isSelected = currentSettings.appThemeMode == AppThemeMode.LIGHT,
                onClick = { onSelectTheme(AppThemeMode.LIGHT) }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // System Default Option
            ThemeOptionCard(
                title = "System Default",
                description = "Automatically adapts to your Android device theme",
                icon = Icons.Default.BrightnessAuto,
                isSelected = currentSettings.appThemeMode == AppThemeMode.SYSTEM,
                onClick = { onSelectTheme(AppThemeMode.SYSTEM) }
            )

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // ==================== SECTION 3: ACCENT COLOR ====================
            Text(
                text = "ACCENT COLOR",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))

            AccentColorRow(
                selectedAccent = currentSettings.appAccent,
                onSelectAccent = onSelectAccent
            )

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // ==================== READING TRACKER & GOALS ====================
            Text(
                text = "READING TRACKER & GOALS",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenTrackerSettings)
                    .testTag("home_settings_tracker_row"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Insights,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reading Tracker & Goals",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Daily targets, streak freezes, widget & chart options",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // ==================== LIBRARY FOLDERS ====================
            Text(
                text = "LIBRARY FOLDERS",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenLibraryFolders),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Manage Library Folders",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Add, rescan, or remove local PDF folders",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // ==================== BACKUP & DATA ====================
            Text(
                text = "BACKUP & DATA",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onExportBackup,
                    enabled = !isBackupBusy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("backup_export_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export Backup", fontSize = 13.sp)
                }

                FilledTonalButton(
                    onClick = onImportBackup,
                    enabled = !isBackupBusy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("backup_import_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import Backup", fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Storage used",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = formatFileSize(storageUsedBytes),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("backup_storage_used_text")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onClearLibThumbnailCache,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("clear_lib_thumbs_btn"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text("Clear thumbnail cache", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = onClearTocCache,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("clear_toc_cache_btn"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text("Clear TOC cache", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // ==================== SECTION 4: QUICK TOOLS ====================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenSample,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Demo Guide", fontSize = 13.sp)
                }

                if (hasRecents) {
                    FilledTonalButton(
                        onClick = onClearRecents,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.ClearAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear Recents", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccentColorRow(
    selectedAccent: AppAccent,
    onSelectAccent: (AppAccent) -> Unit
) {
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()
    val accents = remember {
        AppAccent.entries.filter {
            it != AppAccent.DYNAMIC || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        accents.forEach { accent ->
            val isSelected = selectedAccent == accent
            val swatchColor = when (accent) {
                AppAccent.SCARLET -> Color(0xFFD32F2F)
                AppAccent.OCEAN -> Color(0xFF1E88E5)
                AppAccent.EMERALD -> Color(0xFF2E7D32)
                AppAccent.VIOLET -> Color(0xFF7B1FA2)
                AppAccent.AMBER -> Color(0xFFEF6C00)
                AppAccent.DYNAMIC -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        if (isSystemDark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                }
            }
            val iconTint = if (accent == AppAccent.DYNAMIC && isSystemDark) Color.Black else Color.White

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .then(
                        if (isSelected) {
                            Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        } else {
                            Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        }
                    )
                    .clickable { onSelectAccent(accent) }
                    .testTag("accent_${accent.name}"),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "${accent.displayName} selected",
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                } else if (accent == AppAccent.DYNAMIC) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = accent.displayName,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewModeSelectorCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun ThemeOptionCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeText: String? = null,
    badgeColor: Color = MaterialTheme.colorScheme.primary,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    if (badgeText != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(badgeColor)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeText,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp
                )
            }

            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
private fun NoSearchResultsView(searchQuery: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No PDFs match \"$searchQuery\"",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NoFilterResultsView(
    filter: LibraryFilter,
    onShowAll: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = if (filter == LibraryFilter.FAVORITES) Icons.Default.StarBorder else Icons.Default.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No ${filter.displayName.lowercase(Locale.ROOT)} documents",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            FilledTonalButton(
                onClick = onShowAll,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Show All")
            }
        }
    }
}

@Composable
private fun EmptyRecentsView(
    onOpenSample: () -> Unit,
    isGeneratingSample: Boolean
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                    modifier = Modifier.size(44.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.no_recent_files),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.no_recent_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            FilledTonalButton(
                onClick = onOpenSample,
                enabled = !isGeneratingSample,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("empty_open_demo_btn")
            ) {
                Icon(Icons.Default.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.open_sample_pdf))
            }
        }
    }
}

private fun formatTimeAgo(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> "Earlier"
    }
}

private fun formatFileSize(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.1f MB", mb)
    } else {
        String.format(Locale.US, "%.0f KB", kb)
    }
}

@Composable
private fun LibraryFolderStrip(
    roots: List<LibraryRoot>,
    scanState: ScanState,
    onOpenRoot: (LibraryRoot) -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Library",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            TextButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("library_manage_btn")
            ) {
                Text("Manage")
            }
        }

        if (roots.isEmpty()) {
            val outlineColor = MaterialTheme.colorScheme.outline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .drawBehind {
                        drawRoundRect(
                            color = outlineColor.copy(alpha = 0.7f),
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            ),
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                        )
                    }
                    .clickable(onClick = onOpenSettings)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("library_strip"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CreateNewFolder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Add a folder to build your library",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_strip"),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = roots,
                    key = { it.id }
                ) { root ->
                    val isScanning = scanState is ScanState.Scanning && scanState.rootName == root.name
                    val needsAccess = root.status == LibraryRootStatus.NEEDS_ACCESS

                    Card(
                        modifier = Modifier
                            .size(width = 150.dp, height = 88.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenRoot(root) }
                            .testTag("library_root_${root.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                if (isScanning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else if (needsAccess) {
                                    Icon(
                                        imageVector = Icons.Default.WarningAmber,
                                        contentDescription = "Needs access",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = root.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${root.pdfCount} PDFs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item(key = "__add_folder__") {
                    val outlineColor = MaterialTheme.colorScheme.outline
                    Box(
                        modifier = Modifier
                            .size(width = 150.dp, height = 88.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .drawBehind {
                                drawRoundRect(
                                    color = outlineColor.copy(alpha = 0.6f),
                                    style = Stroke(
                                        width = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                    ),
                                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                                )
                            }
                            .clickable(onClick = onOpenSettings)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.CreateNewFolder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "+ Add folder",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun resolveLibrarySearchUri(pdf: LibraryPdf): Uri {
    val file = pdf.path?.let { File(it) }
    return if (file != null && file.exists() && file.canRead()) {
        Uri.fromFile(file)
    } else {
        Uri.parse(pdf.uri)
    }
}

private fun findRecentThumbnailPath(pdf: LibraryPdf, recentPdfs: List<PdfRecentItem>): String? {
    val absPath = pdf.path
    val match = recentPdfs.firstOrNull { item ->
        (!absPath.isNullOrBlank() && item.localFilePath?.equals(absPath, ignoreCase = true) == true) ||
            item.uriString.equals(pdf.uri, ignoreCase = true)
    }
    return match?.thumbnailPath
}

@Composable
private fun InLibrarySearchHeader(count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp)
            .testTag("in_library_search_header"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "In your library",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "$count found",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HomeLibrarySearchRow(
    pdf: LibraryPdf,
    targetUri: Uri,
    recentThumbnailPath: String?,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val docKey = remember(targetUri) { PdfDocumentStorage.getDocumentKey(targetUri) }
    var thumbBitmap by remember(docKey, recentThumbnailPath) {
        mutableStateOf<ImageBitmap?>(LibraryThumbnailStore.getCachedSync(docKey))
    }

    LaunchedEffect(docKey, recentThumbnailPath) {
        if (thumbBitmap == null) {
            thumbBitmap = LibraryThumbnailStore.loadOrGenerateThumbnail(
                context = context,
                uri = targetUri,
                docKey = docKey,
                recentThumbnailPath = recentThumbnailPath
            )
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("home_library_search_item_${(pdf.path ?: pdf.uri).hashCode()}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 60.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Cover of ${pdf.name}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pdf.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val folderLabel = pdf.relDir.ifBlank { "Library root" }
                Text(
                    text = if (pdf.size > 0L) "$folderLabel • ${formatFileSize(pdf.size)}" else folderLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun buildHomeMotivationLine(summary: TodayGoalSummary): String {
    val eval = summary.evaluation
    if (eval.isGoalMet) {
        return "Daily goal met — ${summary.currentStreak}-day streak strong!"
    }
    val pagesLeft = (eval.pagesTarget - eval.pagesRead).coerceAtLeast(0)
    val minsLeft = (eval.minutesTarget - eval.minutesRead).coerceAtLeast(0)
    return when (eval.mode) {
        DailyGoalMode.PAGES_ONLY -> "$pagesLeft more pages to hit today's goal"
        DailyGoalMode.TIME_ONLY -> "$minsLeft more min to hit today's goal"
        DailyGoalMode.EITHER -> "$pagesLeft pages or $minsLeft min left for today's goal"
        DailyGoalMode.BOTH -> "$pagesLeft pages & $minsLeft min left for both targets"
    }
}

