package com.example.ui.home

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupExportSummary
import com.example.data.backup.BackupImportSummary
import com.example.data.backup.BackupManager
import com.example.data.db.AppDatabase
import com.example.data.db.PdfRecentItem
import com.example.data.library.LibraryPdf
import com.example.data.library.LibraryRepository
import com.example.data.library.LibraryThumbnailStore
import com.example.data.pdf.PdfDocumentStorage
import com.example.data.pdf.PdfOutlineParser
import com.example.data.pdf.SamplePdfGenerator
import com.example.data.repository.PdfRepository
import com.example.data.settings.AppAccent
import com.example.data.settings.AppSettings
import com.example.data.settings.AppThemeMode
import com.example.data.settings.DailyGoalMode
import com.example.data.settings.GoalWidgetStyle
import com.example.data.settings.LibraryFilter
import com.example.data.settings.LibrarySort
import com.example.data.settings.RecentViewMode
import com.example.data.settings.SettingsRepository
import com.example.data.tracker.BookEtaInfo
import com.example.data.tracker.BookNote
import com.example.data.tracker.BookNoteType
import com.example.data.tracker.BookTrackerEntry
import com.example.data.tracker.ReadingStatus
import com.example.data.tracker.TodayGoalSummary
import com.example.data.tracker.TrackerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        @Volatile
        private var hasWarmedUpOutlines: Boolean = false
    }

    private val repository: PdfRepository = run {
        val db = AppDatabase.getDatabase(application)
        PdfRepository(application, db.pdfRecentDao(), db.pdfBookmarkDao())
    }

    private val settingsRepository: SettingsRepository = SettingsRepository.getInstance(application)
    private val libraryRepository: LibraryRepository = LibraryRepository.getInstance(application)
    private val trackerRepository: TrackerRepository = TrackerRepository.getInstance(application)
    val appSettings: StateFlow<AppSettings> = settingsRepository.settings
    val todaySummary: StateFlow<TodayGoalSummary> = trackerRepository.todaySummary
    val trackerBooks: StateFlow<Map<String, BookTrackerEntry>> = trackerRepository.books
    val allBookNotes: StateFlow<List<BookNote>> = trackerRepository.notes
    val noteCountsByDocKey: StateFlow<Map<String, Int>> = trackerRepository.notes
        .map { notes -> notes.groupingBy { it.docKey }.eachCount() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = trackerRepository.notes.value.groupingBy { it.docKey }.eachCount()
        )

    private val _homeSearchQuery = MutableStateFlow("")
    private val _storageUsedBytes = MutableStateFlow(0L)
    val storageUsedBytes: StateFlow<Long> = _storageUsedBytes.asStateFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.syncRecentsOnStartup()
            relinkBrokenRecents()
            warmUpOutlines()
        }
    }

    private suspend fun relinkBrokenRecents() {
        try {
            val recents = repository.getRecentPDFs()
            for (item in recents) {
                if (!currentCoroutineContext().isActive) break
                val uriStr = item.uriString
                if (uriStr.isBlank()) continue
                try {
                    repository.tryRelink(Uri.parse(uriStr))
                } catch (_: Throwable) {
                    // Ignore failures silently; never delete recents
                }
            }
        } catch (_: Throwable) {
            // Ignore failures silently
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun warmUpOutlines() {
        synchronized(HomeViewModel) {
            if (hasWarmedUpOutlines) return
            hasWarmedUpOutlines = true
        }
        viewModelScope.launch(Dispatchers.IO.limitedParallelism(1)) {
            try {
                delay(3_000L)
                val appContext = getApplication<Application>()
                val recents = repository.getRecentPDFs()
                for (item in recents) {
                    if (!isActive) break
                    val uriStr = item.uriString
                    if (uriStr.isBlank() || uriStr == PdfOutlineParser.activeDocumentUri) continue
                    try {
                        val uri = Uri.parse(uriStr)
                        if (PdfOutlineParser.hasDiskCache(appContext, uri)) continue
                        PdfOutlineParser.parseOutline(appContext, uri, item.pageCount)
                    } catch (_: Throwable) {
                        // Ignore failures silently
                    }
                }
            } catch (_: Throwable) {
                // Ignore failures silently
            }
        }
    }

    val recentPdfs: StateFlow<List<PdfRecentItem>> = repository.recentPdfs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = repository.getRecentPDFs()
        )

    val visibleRecents: StateFlow<List<PdfRecentItem>> = combine(recentPdfs, appSettings) { items, settings ->
        val filtered = when (settings.libraryFilter) {
            LibraryFilter.ALL -> items
            LibraryFilter.FINISHED -> items.filter { it.pageCount > 0 && it.lastReadPage >= it.pageCount - 1 }
            LibraryFilter.IN_PROGRESS -> items.filter {
                val isFinished = it.pageCount > 0 && it.lastReadPage >= it.pageCount - 1
                it.lastReadPage > 0 && !isFinished
            }
            LibraryFilter.FAVORITES -> items.filter { item ->
                val key = PdfDocumentStorage.getDocumentKey(Uri.parse(item.uriString))
                key in settings.favoriteKeys
            }
        }
        when (settings.librarySort) {
            LibrarySort.RECENT -> filtered.sortedByDescending { it.recent_timestamp }
            LibrarySort.NAME -> filtered.sortedBy { it.fileName.lowercase(Locale.ROOT) }
            LibrarySort.SIZE -> filtered.sortedByDescending { it.fileSize }
            LibrarySort.PROGRESS -> filtered.sortedByDescending {
                if (it.pageCount > 0) it.lastReadPage.toFloat() / it.pageCount.toFloat() else 0f
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val librarySearchResults: StateFlow<List<LibraryPdf>> = combine(
        _homeSearchQuery,
        libraryRepository.tree
    ) { query, _ ->
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            emptyList()
        } else {
            libraryRepository.searchByName(trimmed, limit = 20)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setHomeSearchQuery(query: String) {
        _homeSearchQuery.value = query
    }

    fun refreshStorageUsed() {
        viewModelScope.launch {
            _storageUsedBytes.value = BackupManager.computeStorageUsedBytes(getApplication())
        }
    }

    fun clearLibThumbnailCache() {
        viewModelScope.launch {
            LibraryThumbnailStore.clearLibThumbCache(getApplication())
            _storageUsedBytes.value = BackupManager.computeStorageUsedBytes(getApplication())
        }
    }

    fun clearTocCache() {
        viewModelScope.launch(Dispatchers.IO) {
            PdfOutlineParser.clearAllOutlineCaches(getApplication())
            _storageUsedBytes.value = BackupManager.computeStorageUsedBytes(getApplication())
        }
    }

    fun exportBackup(
        destUri: Uri,
        includeThumbnails: Boolean,
        onResult: (Result<BackupExportSummary>) -> Unit
    ) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                val res = BackupManager.exportBackup(getApplication(), destUri, includeThumbnails)
                withContext(Dispatchers.Main) {
                    onResult(res)
                }
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun importBackup(
        srcUri: Uri,
        onResult: (Result<BackupImportSummary>) -> Unit
    ) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                val res = BackupManager.importBackup(getApplication(), srcUri)
                if (res.isSuccess) {
                    withContext(Dispatchers.IO) {
                        repository.reloadRecentsFromDirectory()
                    }
                    _storageUsedBytes.value = BackupManager.computeStorageUsedBytes(getApplication())
                    launch {
                        libraryRepository.rescan(null)
                    }
                }
                withContext(Dispatchers.Main) {
                    onResult(res)
                }
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun refreshRecents() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.reloadRecentsFromDirectory()
        }
    }

    suspend fun resolveIdentityUri(uri: Uri): Uri {
        return repository.resolveIdentityUri(uri)
    }

    private val _isGeneratingSample = MutableStateFlow(false)
    val isGeneratingSample: StateFlow<Boolean> = _isGeneratingSample.asStateFlow()

    fun setRecentViewMode(viewMode: RecentViewMode) {
        settingsRepository.updateRecentViewMode(viewMode)
    }

    fun toggleRecentViewMode() {
        val current = appSettings.value.recentViewMode
        val next = if (current == RecentViewMode.GRID) RecentViewMode.LIST else RecentViewMode.GRID
        settingsRepository.updateRecentViewMode(next)
    }

    fun setAppThemeMode(themeMode: AppThemeMode) {
        settingsRepository.updateAppThemeMode(themeMode)
    }

    fun setAppAccent(accent: AppAccent) {
        settingsRepository.updateAppAccent(accent)
    }

    fun setLibrarySort(sort: LibrarySort) {
        settingsRepository.updateLibrarySort(sort)
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        settingsRepository.updateLibraryFilter(filter)
    }

    fun toggleFavorite(item: PdfRecentItem) {
        val key = PdfDocumentStorage.getDocumentKey(Uri.parse(item.uriString))
        settingsRepository.toggleFavoriteKey(key)
    }

    fun removeRecent(pathOrUri: String) {
        viewModelScope.launch {
            repository.deleteRecent(pathOrUri)
        }
    }

    fun clearAllRecents() {
        viewModelScope.launch {
            repository.clearAllRecents()
        }
    }

    fun openSamplePdf(onPdfReady: (Uri) -> Unit) {
        viewModelScope.launch {
            _isGeneratingSample.value = true
            try {
                val uri = SamplePdfGenerator.getOrCreateSamplePdf(getApplication())
                onPdfReady(uri)
            } finally {
                _isGeneratingSample.value = false
            }
        }
    }

    fun cycleDailyGoalMode() {
        val modes = DailyGoalMode.entries
        val currentIdx = modes.indexOf(appSettings.value.dailyGoalMode)
        val next = modes[(currentIdx + 1) % modes.size]
        settingsRepository.updateDailyGoalMode(next)
    }

    fun updateGoalConfig(
        mode: DailyGoalMode,
        pagesTarget: Int,
        minutesTarget: Int,
        yearlyBooksTarget: Int,
        widgetStyle: GoalWidgetStyle
    ) {
        settingsRepository.updateDailyGoalMode(mode)
        settingsRepository.updateDailyPagesTarget(pagesTarget)
        settingsRepository.updateDailyMinutesTarget(minutesTarget)
        settingsRepository.updateYearlyBooksTarget(yearlyBooksTarget)
        settingsRepository.updateHomeGoalWidgetStyle(widgetStyle)
    }

    fun setBookStatus(
        docKey: String,
        uriString: String,
        fileName: String,
        pageCount: Int,
        status: ReadingStatus
    ) {
        viewModelScope.launch {
            trackerRepository.setBookStatusByKey(docKey, uriString, fileName, pageCount, status)
        }
    }

    fun setBookRatingAndReview(
        docKey: String,
        uriString: String,
        fileName: String,
        pageCount: Int,
        rating: Float,
        reviewComment: String
    ) {
        viewModelScope.launch {
            trackerRepository.setBookRatingAndReview(docKey, uriString, fileName, pageCount, rating, reviewComment)
        }
    }

    fun updateBookDates(
        docKey: String,
        uriString: String,
        fileName: String,
        pageCount: Int,
        startedAt: Long?,
        finishedAt: Long?
    ) {
        viewModelScope.launch {
            trackerRepository.updateBookDates(docKey, startedAt, finishedAt, uriString, fileName, pageCount)
        }
    }

    fun addOrUpdateBookNote(
        docKey: String,
        fileName: String,
        noteId: String?,
        pageIndex: Int?,
        noteType: BookNoteType,
        title: String,
        content: String
    ) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            trackerRepository.addOrUpdateNote(
                BookNote(
                    id = noteId ?: UUID.randomUUID().toString(),
                    docKey = docKey,
                    fileName = fileName,
                    pageIndex = pageIndex,
                    noteType = noteType,
                    title = title,
                    content = trimmed
                )
            )
        }
    }

    fun deleteBookNote(noteId: String) {
        viewModelScope.launch {
            trackerRepository.deleteNote(noteId)
        }
    }

    fun computeEta(item: PdfRecentItem, entry: BookTrackerEntry?): BookEtaInfo? {
        return trackerRepository.computeEtaFor(item, entry)
    }
}
