package com.example.data.tracker

import android.content.Context
import android.net.Uri
import com.example.data.db.PdfRecentItem
import com.example.data.pdf.PdfDocumentStorage
import com.example.data.settings.AppSettings
import com.example.data.settings.DailyGoalMode
import com.example.data.settings.ReadingStats
import com.example.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import java.util.UUID
import kotlin.math.roundToInt

class TrackerRepository private constructor(context: Context) {

    private val appContext: Context = context.applicationContext
    private val settingsRepository: SettingsRepository = SettingsRepository.getInstance(appContext)
    private val writeMutex = Mutex()
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _books = MutableStateFlow<Map<String, BookTrackerEntry>>(emptyMap())
    val books: StateFlow<Map<String, BookTrackerEntry>> = _books.asStateFlow()

    private val _notes = MutableStateFlow<List<BookNote>>(emptyList())
    val notes: StateFlow<List<BookNote>> = _notes.asStateFlow()

    private val _dailyLogs = MutableStateFlow<Map<Long, DailyReadingLog>>(emptyMap())
    val dailyLogs: StateFlow<Map<Long, DailyReadingLog>> = _dailyLogs.asStateFlow()

    private val _achievements = MutableStateFlow<List<TrackerAchievement>>(emptyList())
    val achievements: StateFlow<List<TrackerAchievement>> = _achievements.asStateFlow()

    private val _newlyUnlockedAchievement = MutableSharedFlow<AchievementDefinition>(extraBufferCapacity = 16)
    val newlyUnlockedAchievement: SharedFlow<AchievementDefinition> = _newlyUnlockedAchievement.asSharedFlow()

    init {
        val loadedBooks = TrackerStorage.loadBooks(appContext)
        val loadedNotes = TrackerStorage.loadNotes(appContext)
            .sortedByDescending { it.updatedAt }
        val loadedLogs = TrackerStorage.loadDailyLogs(appContext).toMutableMap()
        val loadedAchievements = TrackerStorage.loadAchievements(appContext)
        val today = ReadingStats.currentEpochDay()
        val existingReadingStatsTodayMs = ReadingStats.todayMs(appContext)
        if (today !in loadedLogs && existingReadingStatsTodayMs > 0L) {
            loadedLogs[today] = DailyReadingLog(
                epochDay = today,
                totalMs = existingReadingStatsTodayMs
            )
            TrackerStorage.saveDailyLogs(appContext, loadedLogs)
        }
        _books.value = loadedBooks
        _notes.value = loadedNotes
        _dailyLogs.value = loadedLogs
        _achievements.value = loadedAchievements
    }

    val todaySummary: StateFlow<TodayGoalSummary> = combine(
        _dailyLogs,
        _books,
        settingsRepository.settings
    ) { logs, booksMap, settings ->
        computeTodaySummary(logs, booksMap, settings)
    }.stateIn(
        scope = repoScope,
        started = SharingStarted.Eagerly,
        initialValue = computeTodaySummary(_dailyLogs.value, _books.value, settingsRepository.settings.value)
    )

    val achievementStatuses: StateFlow<List<AchievementStatus>> = combine(
        _dailyLogs,
        _books,
        _notes,
        settingsRepository.settings,
        _achievements
    ) { logs, booksMap, notesList, settings, unlocked ->
        val summary = computeTodaySummary(logs, booksMap, settings)
        AchievementsManager.evaluate(
            logs = logs,
            books = booksMap,
            notes = notesList,
            settings = settings,
            bestStreak = summary.bestStreak,
            booksFinishedThisYear = summary.booksFinishedThisYear,
            existingUnlocked = unlocked
        ).statuses
    }.stateIn(
        scope = repoScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    suspend fun setBookStatus(
        uri: Uri,
        fileName: String,
        pageCount: Int,
        status: ReadingStatus
    ): BookTrackerEntry {
        val docKey = PdfDocumentStorage.getDocumentKey(uri)
        return setBookStatusByKey(
            docKey = docKey,
            uriString = uri.toString(),
            fileName = fileName,
            pageCount = pageCount,
            status = status
        )
    }

    suspend fun setBookStatusByKey(
        docKey: String,
        uriString: String,
        fileName: String,
        pageCount: Int,
        status: ReadingStatus
    ): BookTrackerEntry = writeMutex.withLock {
        val now = System.currentTimeMillis()
        val currentMap = _books.value.toMutableMap()
        val existing = currentMap[docKey]

        val resolvedStartedAt = when (status) {
            ReadingStatus.CURRENTLY_READING -> existing?.startedAt ?: now
            ReadingStatus.FINISHED -> existing?.startedAt ?: now
            ReadingStatus.NONE -> null
            ReadingStatus.WANT_TO_READ, ReadingStatus.ON_HOLD -> existing?.startedAt
        }
        val resolvedFinishedAt = when (status) {
            ReadingStatus.FINISHED -> existing?.finishedAt ?: now
            ReadingStatus.NONE -> null
            else -> null
        }

        val updated = if (existing != null) {
            existing.copy(
                uriString = uriString.ifBlank { existing.uriString },
                fileName = fileName.ifBlank { existing.fileName },
                pageCount = if (pageCount > 0) pageCount else existing.pageCount,
                status = status,
                startedAt = resolvedStartedAt,
                finishedAt = resolvedFinishedAt,
                updatedAt = now
            )
        } else {
            BookTrackerEntry(
                docKey = docKey,
                uriString = uriString,
                fileName = fileName.ifBlank { "Document.pdf" },
                pageCount = pageCount.coerceAtLeast(0),
                status = status,
                startedAt = resolvedStartedAt,
                finishedAt = resolvedFinishedAt,
                updatedAt = now
            )
        }

        currentMap[docKey] = updated
        val immutable = currentMap.toMap()
        TrackerStorage.saveBooks(appContext, immutable)
        _books.value = immutable
        evaluateAchievementsLocked(emitNew = true)
        updated
    }

    suspend fun updateBookDates(
        docKey: String,
        startedAt: Long?,
        finishedAt: Long?,
        uriString: String = "",
        fileName: String = "Document.pdf",
        pageCount: Int = 0
    ): BookTrackerEntry = writeMutex.withLock {
        val now = System.currentTimeMillis()
        val currentMap = _books.value.toMutableMap()
        val existing = currentMap[docKey]
        val updated = if (existing != null) {
            existing.copy(
                startedAt = startedAt,
                finishedAt = finishedAt,
                updatedAt = now
            )
        } else {
            BookTrackerEntry(
                docKey = docKey,
                uriString = uriString.ifBlank { docKey },
                fileName = fileName.ifBlank { "Document.pdf" },
                pageCount = pageCount.coerceAtLeast(0),
                status = if (finishedAt != null) ReadingStatus.FINISHED else if (startedAt != null) ReadingStatus.CURRENTLY_READING else ReadingStatus.NONE,
                startedAt = startedAt,
                finishedAt = finishedAt,
                updatedAt = now
            )
        }
        currentMap[docKey] = updated
        val immutable = currentMap.toMap()
        TrackerStorage.saveBooks(appContext, immutable)
        _books.value = immutable
        evaluateAchievementsLocked(emitNew = true)
        updated
    }

    suspend fun setBookRatingAndReview(
        docKey: String,
        uriString: String,
        fileName: String,
        pageCount: Int,
        rating: Float,
        reviewComment: String
    ): BookTrackerEntry = writeMutex.withLock {
        val now = System.currentTimeMillis()
        val clampedRating = ((rating.coerceIn(0f, 5f) * 2f).roundToInt() / 2f)
        val currentMap = _books.value.toMutableMap()
        val existing = currentMap[docKey]
        val updated = if (existing != null) {
            existing.copy(
                uriString = uriString.ifBlank { existing.uriString },
                fileName = fileName.ifBlank { existing.fileName },
                pageCount = if (pageCount > 0) pageCount else existing.pageCount,
                rating = clampedRating,
                reviewComment = reviewComment,
                updatedAt = now
            )
        } else {
            BookTrackerEntry(
                docKey = docKey,
                uriString = uriString,
                fileName = fileName.ifBlank { "Document.pdf" },
                pageCount = pageCount.coerceAtLeast(0),
                rating = clampedRating,
                reviewComment = reviewComment,
                updatedAt = now
            )
        }
        currentMap[docKey] = updated
        val immutable = currentMap.toMap()
        TrackerStorage.saveBooks(appContext, immutable)
        _books.value = immutable
        evaluateAchievementsLocked(emitNew = true)
        updated
    }

    suspend fun addOrUpdateNote(note: BookNote): BookNote = writeMutex.withLock {
        val now = System.currentTimeMillis()
        val normalized = note.copy(
            id = note.id.ifBlank { UUID.randomUUID().toString() },
            title = note.title.trim(),
            content = note.content.trim(),
            createdAt = if (note.createdAt > 0L) note.createdAt else now,
            updatedAt = now
        )
        val updatedList = _notes.value.filterNot { it.id == normalized.id }.toMutableList()
        updatedList.add(0, normalized)
        val sorted = updatedList.sortedByDescending { it.updatedAt }
        TrackerStorage.saveNotes(appContext, sorted)
        _notes.value = sorted
        evaluateAchievementsLocked(emitNew = true)
        normalized
    }

    suspend fun deleteNote(noteId: String) = writeMutex.withLock {
        val updatedList = _notes.value.filterNot { it.id == noteId }
        TrackerStorage.saveNotes(appContext, updatedList)
        _notes.value = updatedList
    }

    suspend fun recordUniquePageRead(
        uri: Uri,
        fileName: String,
        pageCount: Int,
        pageIndex: Int
    ): BookTrackerEntry = writeMutex.withLock {
        val now = System.currentTimeMillis()
        val today = ReadingStats.currentEpochDay()
        val docKey = PdfDocumentStorage.getDocumentKey(uri)
        val safePageIndex = pageIndex.coerceAtLeast(0)

        // 1. Update book entry distinct pages
        val booksMap = _books.value.toMutableMap()
        val existingBook = booksMap[docKey]
        val updatedReadIndices = (existingBook?.readPageIndices ?: emptySet()) + safePageIndex
        val updatedUniqueCount = maxOf(existingBook?.uniquePagesRead ?: 0, updatedReadIndices.size)

        val autoPromote = settingsRepository.settings.value.autoSetCurrentlyReading &&
            updatedUniqueCount >= 2 &&
            (existingBook == null || existingBook.status == ReadingStatus.NONE || existingBook.status == ReadingStatus.WANT_TO_READ)

        val newStatus = if (autoPromote) ReadingStatus.CURRENTLY_READING else (existingBook?.status ?: ReadingStatus.NONE)
        val newStartedAt = if (newStatus == ReadingStatus.CURRENTLY_READING) {
            existingBook?.startedAt ?: now
        } else {
            existingBook?.startedAt
        }

        val updatedBook = if (existingBook != null) {
            existingBook.copy(
                uriString = uri.toString(),
                fileName = fileName.ifBlank { existingBook.fileName },
                pageCount = if (pageCount > 0) pageCount else existingBook.pageCount,
                status = newStatus,
                startedAt = newStartedAt,
                updatedAt = now,
                uniquePagesRead = updatedUniqueCount,
                readPageIndices = updatedReadIndices
            )
        } else {
            BookTrackerEntry(
                docKey = docKey,
                uriString = uri.toString(),
                fileName = fileName.ifBlank { "Document.pdf" },
                pageCount = pageCount.coerceAtLeast(0),
                status = newStatus,
                startedAt = newStartedAt,
                updatedAt = now,
                uniquePagesRead = updatedUniqueCount,
                readPageIndices = updatedReadIndices
            )
        }
        booksMap[docKey] = updatedBook
        val immutableBooks = booksMap.toMap()
        TrackerStorage.saveBooks(appContext, immutableBooks)
        _books.value = immutableBooks

        // 2. Update daily log (deduplicated per day by "$docKey:$pageIndex")
        val pageDayKey = "$docKey:$safePageIndex"
        val logsMap = _dailyLogs.value.toMutableMap()
        val existingLog = logsMap[today] ?: DailyReadingLog(epochDay = today)
        if (pageDayKey !in existingLog.uniquePageKeys) {
            val nextUniqueKeys = existingLog.uniquePageKeys + pageDayKey
            val nextPerBookPages = existingLog.perBookPages.toMutableMap().apply {
                this[docKey] = (this[docKey] ?: 0) + 1
            }
            val updatedLog = existingLog.copy(
                pagesReadCount = nextUniqueKeys.size,
                uniquePageKeys = nextUniqueKeys,
                perBookPages = nextPerBookPages.toMap()
            )
            logsMap[today] = updatedLog
            val immutableLogs = logsMap.toMap()
            TrackerStorage.saveDailyLogs(appContext, immutableLogs)
            _dailyLogs.value = immutableLogs
            evaluateAchievementsLocked(emitNew = true)
        } else if (autoPromote) {
            evaluateAchievementsLocked(emitNew = true)
        }

        updatedBook
    }

    suspend fun recordReadingTime(
        uri: Uri,
        fileName: String,
        pageCount: Int,
        deltaMs: Long
    ) = writeMutex.withLock {
        if (deltaMs <= 0L) return@withLock
        val now = System.currentTimeMillis()
        val today = ReadingStats.currentEpochDay()
        val docKey = PdfDocumentStorage.getDocumentKey(uri)

        // Ensure book entry exists with latest metadata
        val booksMap = _books.value.toMutableMap()
        val existingBook = booksMap[docKey]
        if (existingBook == null) {
            booksMap[docKey] = BookTrackerEntry(
                docKey = docKey,
                uriString = uri.toString(),
                fileName = fileName.ifBlank { "Document.pdf" },
                pageCount = pageCount.coerceAtLeast(0),
                updatedAt = now
            )
            val immutableBooks = booksMap.toMap()
            TrackerStorage.saveBooks(appContext, immutableBooks)
            _books.value = immutableBooks
        } else if (pageCount > 0 && existingBook.pageCount != pageCount) {
            booksMap[docKey] = existingBook.copy(pageCount = pageCount, updatedAt = now)
            val immutableBooks = booksMap.toMap()
            TrackerStorage.saveBooks(appContext, immutableBooks)
            _books.value = immutableBooks
        }

        val logsMap = _dailyLogs.value.toMutableMap()
        val existingLog = logsMap[today] ?: DailyReadingLog(epochDay = today)
        val nextPerBookMs = existingLog.perBookMs.toMutableMap().apply {
            this[docKey] = (this[docKey] ?: 0L) + deltaMs
        }
        val updatedLog = existingLog.copy(
            totalMs = existingLog.totalMs + deltaMs,
            perBookMs = nextPerBookMs.toMap()
        )
        logsMap[today] = updatedLog
        val immutableLogs = logsMap.toMap()
        TrackerStorage.saveDailyLogs(appContext, immutableLogs)
        _dailyLogs.value = immutableLogs
        evaluateAchievementsLocked(emitNew = true)
    }

    suspend fun updateManualDailyAdjustment(
        epochDay: Long,
        addPages: Int = 0,
        addMinutes: Int = 0,
        overwritePages: Int? = null,
        overwriteMinutes: Int? = null
    ): DailyReadingLog = writeMutex.withLock {
        val logsMap = _dailyLogs.value.toMutableMap()
        val existing = logsMap[epochDay] ?: DailyReadingLog(epochDay = epochDay)
        val trackedPages = existing.pagesReadCount.coerceAtLeast(existing.uniquePageKeys.size)
        val trackedMinutes = (existing.totalMs / 60_000L).toInt()

        val newManualPages = if (overwritePages != null) {
            overwritePages.coerceAtLeast(0) - trackedPages
        } else {
            existing.manualPagesAdjustment + addPages
        }
        val newManualMinutes = if (overwriteMinutes != null) {
            overwriteMinutes.coerceAtLeast(0) - trackedMinutes
        } else {
            existing.manualMinutesAdjustment + addMinutes
        }

        val updated = existing.copy(
            manualPagesAdjustment = newManualPages,
            manualMinutesAdjustment = newManualMinutes
        )
        logsMap[epochDay] = updated
        val immutableLogs = logsMap.toMap()
        TrackerStorage.saveDailyLogs(appContext, immutableLogs)
        _dailyLogs.value = immutableLogs
        evaluateAchievementsLocked(emitNew = true)
        updated
    }

    suspend fun logManualSession(
        epochDay: Long,
        addPages: Int,
        addMinutes: Int,
        bookDocKey: String? = null,
        overwriteDayTotals: Boolean = false
    ): DailyReadingLog = writeMutex.withLock {
        val logsMap = _dailyLogs.value.toMutableMap()
        val existing = logsMap[epochDay] ?: DailyReadingLog(epochDay = epochDay)
        val trackedPages = existing.pagesReadCount.coerceAtLeast(existing.uniquePageKeys.size)
        val trackedMinutes = (existing.totalMs / 60_000L).toInt()

        val newManualPages = if (overwriteDayTotals) {
            addPages.coerceAtLeast(0) - trackedPages
        } else {
            existing.manualPagesAdjustment + addPages
        }
        val newManualMinutes = if (overwriteDayTotals) {
            addMinutes.coerceAtLeast(0) - trackedMinutes
        } else {
            existing.manualMinutesAdjustment + addMinutes
        }

        val nextPerBookPages = existing.perBookPages.toMutableMap()
        val nextPerBookMs = existing.perBookMs.toMutableMap()
        if (!bookDocKey.isNullOrBlank() && !overwriteDayTotals) {
            if (addPages > 0) {
                nextPerBookPages[bookDocKey] = (nextPerBookPages[bookDocKey] ?: 0) + addPages
            }
            if (addMinutes > 0) {
                nextPerBookMs[bookDocKey] = (nextPerBookMs[bookDocKey] ?: 0L) + addMinutes * 60_000L
            }
        }

        val updated = existing.copy(
            manualPagesAdjustment = newManualPages,
            manualMinutesAdjustment = newManualMinutes,
            perBookPages = nextPerBookPages.toMap(),
            perBookMs = nextPerBookMs.toMap()
        )
        logsMap[epochDay] = updated
        val immutableLogs = logsMap.toMap()
        TrackerStorage.saveDailyLogs(appContext, immutableLogs)
        _dailyLogs.value = immutableLogs
        evaluateAchievementsLocked(emitNew = true)
        updated
    }

    suspend fun useManualStreakFreeze(
        epochDay: Long = ReadingStats.currentEpochDay() - 1L
    ): Boolean = writeMutex.withLock {
        val settings = settingsRepository.settings.value
        if (settings.streakFreezePerWeek <= 0) return@withLock false
        val logsMap = _dailyLogs.value.toMutableMap()
        val existing = logsMap[epochDay] ?: DailyReadingLog(epochDay = epochDay)
        if (existing.freezeUsed) return@withLock false

        // Check how many freezes are already consumed in the target day's week
        val weekBucket = weekBucketForEpochDay(epochDay, settings.weekStartDay)
        var usedInWeek = 0
        for ((day, log) in logsMap) {
            if (weekBucketForEpochDay(day, settings.weekStartDay) == weekBucket && log.freezeUsed) {
                usedInWeek++
            }
        }
        if (usedInWeek >= settings.streakFreezePerWeek) return@withLock false

        logsMap[epochDay] = existing.copy(freezeUsed = true)
        val immutableLogs = logsMap.toMap()
        TrackerStorage.saveDailyLogs(appContext, immutableLogs)
        _dailyLogs.value = immutableLogs
        evaluateAchievementsLocked(emitNew = false)
        true
    }

    suspend fun reloadFromStorage() = writeMutex.withLock {
        val loadedBooks = TrackerStorage.loadBooks(appContext)
        val loadedNotes = TrackerStorage.loadNotes(appContext).sortedByDescending { it.updatedAt }
        val loadedLogs = TrackerStorage.loadDailyLogs(appContext)
        val loadedAchievements = TrackerStorage.loadAchievements(appContext)
        _books.value = loadedBooks
        _notes.value = loadedNotes
        _dailyLogs.value = loadedLogs
        _achievements.value = loadedAchievements
        evaluateAchievementsLocked(emitNew = false)
    }

    suspend fun clearAllTrackerData() = writeMutex.withLock {
        TrackerStorage.clearAll(appContext)
        _books.value = emptyMap()
        _notes.value = emptyList()
        _dailyLogs.value = emptyMap()
        _achievements.value = emptyList()
    }

    private fun evaluateAchievementsLocked(emitNew: Boolean) {
        val settings = settingsRepository.settings.value
        val logs = _dailyLogs.value
        val books = _books.value
        val notes = _notes.value
        val summary = computeTodaySummary(logs, books, settings)
        val result = AchievementsManager.evaluate(
            logs = logs,
            books = books,
            notes = notes,
            settings = settings,
            bestStreak = summary.bestStreak,
            booksFinishedThisYear = summary.booksFinishedThisYear,
            existingUnlocked = _achievements.value
        )
        if (result.persistedAchievements != _achievements.value) {
            TrackerStorage.saveAchievements(appContext, result.persistedAchievements)
            _achievements.value = result.persistedAchievements
        }
        if (emitNew) {
            for (def in result.newlyUnlocked) {
                _newlyUnlockedAchievement.tryEmit(def)
            }
        }
    }

    fun computeEtaFor(item: PdfRecentItem, entry: BookTrackerEntry?): BookEtaInfo? {
        return TrackerCalculators.computeEta(
            pageCount = item.pageCount.takeIf { it > 0 } ?: (entry?.pageCount ?: 0),
            lastReadPage = item.lastReadPage,
            status = entry?.status,
            pagesPerHour = todaySummary.value.pagesPerHour
        )
    }

    fun computePagesPerHour(logs: Map<Long, DailyReadingLog>): Float {
        if (logs.isEmpty()) return DEFAULT_PAGES_PER_HOUR
        val today = ReadingStats.currentEpochDay()
        val cutoff = today - 30L
        var totalPages = 0
        var totalMs = 0L
        for (log in logs.values) {
            if (log.epochDay >= cutoff && log.effectivePagesRead > 0 && log.effectiveTotalMs >= 60_000L) {
                totalPages += log.effectivePagesRead
                totalMs += log.effectiveTotalMs
            }
        }
        if (totalPages < 2 || totalMs < 2 * 60_000L) {
            // Fallback across all-time logs if recent 30d had too few samples
            totalPages = 0
            totalMs = 0L
            for (log in logs.values) {
                if (log.effectivePagesRead > 0 && log.effectiveTotalMs >= 60_000L) {
                    totalPages += log.effectivePagesRead
                    totalMs += log.effectiveTotalMs
                }
            }
        }
        if (totalPages < 2 || totalMs < 2 * 60_000L) return DEFAULT_PAGES_PER_HOUR
        val hours = totalMs / 3_600_000f
        return (totalPages / hours).coerceIn(4f, 120f)
    }

    private fun computeTodaySummary(
        logs: Map<Long, DailyReadingLog>,
        booksMap: Map<String, BookTrackerEntry>,
        settings: AppSettings
    ): TodayGoalSummary {
        val today = ReadingStats.currentEpochDay()
        val todayLog = logs[today]
        val evaluation = TrackerCalculators.evaluateDailyGoal(
            log = todayLog,
            pagesTarget = settings.dailyPagesTarget,
            minutesTarget = settings.dailyMinutesTarget,
            mode = settings.dailyGoalMode
        )

        val streakResult = computeStreaks(logs, settings, today)
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val booksFinishedThisYear = booksMap.values.count { entry ->
            entry.status == ReadingStatus.FINISHED &&
                isTimestampInYear(entry.finishedAt ?: entry.updatedAt, currentYear)
        }

        return TodayGoalSummary(
            epochDay = today,
            evaluation = evaluation,
            currentStreak = streakResult.currentStreak,
            bestStreak = streakResult.bestStreak,
            freezesUsedThisWeek = streakResult.freezesUsedThisWeek,
            freezeLimitPerWeek = settings.streakFreezePerWeek,
            isFreezeActiveToday = streakResult.isFreezeActiveToday,
            booksFinishedThisYear = booksFinishedThisYear,
            yearlyBooksTarget = settings.yearlyBooksTarget,
            pagesPerHour = computePagesPerHour(logs)
        )
    }

    private data class StreakResult(
        val currentStreak: Int,
        val bestStreak: Int,
        val freezesUsedThisWeek: Int,
        val isFreezeActiveToday: Boolean
    )

    private fun computeStreaks(
        logs: Map<Long, DailyReadingLog>,
        settings: AppSettings,
        today: Long
    ): StreakResult {
        if (logs.isEmpty()) {
            return StreakResult(0, 0, 0, false)
        }
        val minDay = logs.keys.minOrNull()?.coerceAtMost(today) ?: today
        var runningStreak = 0
        var bestStreak = 0
        var currentWeekKey = weekBucketForEpochDay(minDay, settings.weekStartDay)
        var weekFreezesUsed = 0
        var isFreezeActiveToday = false

        for (day in minDay..today) {
            val wk = weekBucketForEpochDay(day, settings.weekStartDay)
            if (wk != currentWeekKey) {
                currentWeekKey = wk
                weekFreezesUsed = 0
            }

            val log = logs[day]
            val eval = TrackerCalculators.evaluateDailyGoal(
                log = log,
                pagesTarget = settings.dailyPagesTarget,
                minutesTarget = settings.dailyMinutesTarget,
                mode = settings.dailyGoalMode
            )

            if (eval.isGoalMet) {
                runningStreak++
                if (runningStreak > bestStreak) {
                    bestStreak = runningStreak
                }
            } else if (log?.freezeUsed == true) {
                if (runningStreak > 0 && weekFreezesUsed < settings.streakFreezePerWeek) {
                    weekFreezesUsed++
                    if (day == today || day == today - 1L) {
                        isFreezeActiveToday = true
                    }
                }
            } else if (day < today) {
                if (runningStreak > 0 && weekFreezesUsed < settings.streakFreezePerWeek) {
                    weekFreezesUsed++
                    if (day == today - 1L) {
                        isFreezeActiveToday = true
                    }
                } else {
                    runningStreak = 0
                }
            }
        }

        val todayWeekKey = weekBucketForEpochDay(today, settings.weekStartDay)
        val freezesThisWeek = if (currentWeekKey == todayWeekKey) weekFreezesUsed else 0

        return StreakResult(
            currentStreak = runningStreak,
            bestStreak = bestStreak,
            freezesUsedThisWeek = freezesThisWeek,
            isFreezeActiveToday = isFreezeActiveToday && runningStreak > 0
        )
    }

    /**
     * Maps an epochDay (1970-01-01 = 0, which was a Thursday) to a monotonically increasing week index
     * aligned with the user's chosen weekStartDay (Calendar.SATURDAY / SUNDAY / MONDAY).
     */
    private fun weekBucketForEpochDay(epochDay: Long, weekStartDay: Int): Long {
        // epochDay = 0 is Thursday (Calendar.THURSDAY = 5).
        // Shift so day-of-week index 0 aligns with weekStartDay.
        // In Calendar: SUNDAY=1, MONDAY=2, ..., FRIDAY=6, SATURDAY=7.
        val thursdayDow = 5 // Calendar.THURSDAY
        val offsetFromStart = ((thursdayDow - weekStartDay) + 7) % 7
        return Math.floorDiv(epochDay + offsetFromStart, 7L)
    }

    private fun isTimestampInYear(timestampMs: Long, targetYear: Int): Boolean {
        if (timestampMs <= 0L) return false
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMs }
        return cal.get(Calendar.YEAR) == targetYear
    }

    companion object {
        const val DEFAULT_PAGES_PER_HOUR = 20f

        @Volatile
        private var instance: TrackerRepository? = null

        fun getInstance(context: Context): TrackerRepository {
            return instance ?: synchronized(this) {
                instance ?: TrackerRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
