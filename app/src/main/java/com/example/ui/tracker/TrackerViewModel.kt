package com.example.ui.tracker

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.PdfRecentItem
import com.example.data.pdf.PdfDocumentStorage
import com.example.data.repository.PdfRepository
import com.example.data.settings.AppSettings
import com.example.data.settings.DailyGoalMode
import com.example.data.settings.GoalWidgetStyle
import com.example.data.settings.ReadingStats
import com.example.data.settings.SettingsRepository
import com.example.data.settings.TrackerChartMetric
import com.example.data.tracker.AchievementStatus
import com.example.data.tracker.BookEtaInfo
import com.example.data.tracker.BookNote
import com.example.data.tracker.BookNoteType
import com.example.data.tracker.BookTrackerEntry
import com.example.data.tracker.DailyReadingLog
import com.example.data.tracker.ReadingStatus
import com.example.data.tracker.TodayGoalSummary
import com.example.data.tracker.TrackerCalculators
import com.example.data.tracker.TrackerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class ActivityRange(val days: Int, val label: String) {
    SEVEN_DAYS(7, "7D"),
    THIRTY_DAYS(30, "30D"),
    TWELVE_MONTHS(365, "12M")
}

data class BarChartPoint(
    val id: Long,
    val shortLabel: String,
    val fullDateLabel: String,
    val pages: Int,
    val minutes: Int,
    val booksCount: Int,
    val isGoalMet: Boolean
)

data class HeatmapDayCell(
    val epochDay: Long,
    val level: Int,
    val pages: Int,
    val minutes: Int,
    val booksCount: Int,
    val dateLabel: String,
    val isFuture: Boolean,
    val isToday: Boolean
)

data class TrendPoint(
    val index: Int,
    val label: String,
    val currentValue: Float,
    val previousValue: Float
)

data class TrendSummary(
    val points: List<TrendPoint> = emptyList(),
    val deltaPercent: Int = 0,
    val hasPriorData: Boolean = false,
    val currentAvg: Float = 0f,
    val previousAvg: Float = 0f,
    val unitLabel: String = "pages/day",
    val periodSubtitle: String = "Last 14 days vs prior 14 days"
)

data class TopBookStat(
    val docKey: String,
    val uriString: String,
    val fileName: String,
    val pagesRead: Int,
    val totalMs: Long
)

enum class MotivationKind {
    TODAY_PROGRESS,
    TREND_DELTA,
    YEARLY_PACE,
    STREAK_FREEZE
}

data class MotivationInsight(
    val id: String,
    val title: String,
    val detail: String,
    val kind: MotivationKind,
    val showFreezeAction: Boolean = false
)

data class ShelfBookItem(
    val docKey: String,
    val uriString: String,
    val fileName: String,
    val pageCount: Int,
    val lastReadPage: Int,
    val status: ReadingStatus,
    val rating: Float,
    val reviewComment: String,
    val startedAt: Long?,
    val finishedAt: Long?,
    val updatedAt: Long,
    val notesCount: Int,
    val timeSpentMs: Long,
    val etaInfo: BookEtaInfo?,
    val thumbnailPath: String?
)

data class TrackerAnalyticsSnapshot(
    val lifetimePages: Int = 0,
    val lifetimeHours: Float = 0f,
    val averagePagesPerHour: Float = 20f,
    val averageRating: Float = 0f,
    val ratedBooksCount: Int = 0,
    val yearlyPaceLabel: String = "On track",
    val barPoints: List<BarChartPoint> = emptyList(),
    val heatmapColumns: List<List<HeatmapDayCell>> = emptyList(),
    val weekDayLabels: List<String> = listOf("S", "S", "M", "T", "W", "T", "F"),
    val trendSummary: TrendSummary = TrendSummary(),
    val statusCounts: Map<ReadingStatus, Int> = emptyMap(),
    val ratingDistribution: Map<Int, Int> = emptyMap(),
    val top3Books: List<TopBookStat> = emptyList(),
    val motivationInsights: List<MotivationInsight> = emptyList(),
    val canOfferManualFreeze: Boolean = false,
    val yesterdayEpochDay: Long = 0L
)

class TrackerViewModel(application: Application) : AndroidViewModel(application) {

    private val pdfRepository: PdfRepository = run {
        val db = AppDatabase.getDatabase(application)
        PdfRepository(application, db.pdfRecentDao(), db.pdfBookmarkDao())
    }
    private val settingsRepository: SettingsRepository = SettingsRepository.getInstance(application)
    private val trackerRepository: TrackerRepository = TrackerRepository.getInstance(application)

    val appSettings: StateFlow<AppSettings> = settingsRepository.settings
    val todaySummary: StateFlow<TodayGoalSummary> = trackerRepository.todaySummary
    val trackerBooks: StateFlow<Map<String, BookTrackerEntry>> = trackerRepository.books
    val allBookNotes: StateFlow<List<BookNote>> = trackerRepository.notes
    val dailyLogs: StateFlow<Map<Long, DailyReadingLog>> = trackerRepository.dailyLogs
    val achievementStatuses: StateFlow<List<AchievementStatus>> = trackerRepository.achievementStatuses
    val newlyUnlockedAchievement = trackerRepository.newlyUnlockedAchievement
    val recentPdfs: StateFlow<List<PdfRecentItem>> = pdfRepository.recentPdfs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = pdfRepository.getRecentPDFs()
        )

    private val _selectedRange = MutableStateFlow(
        when (settingsRepository.settings.value.defaultChartRangeDays) {
            30 -> ActivityRange.THIRTY_DAYS
            90, 365 -> ActivityRange.TWELVE_MONTHS
            else -> ActivityRange.SEVEN_DAYS
        }
    )
    val selectedRange: StateFlow<ActivityRange> = _selectedRange

    private val _selectedMetric = MutableStateFlow(
        if (settingsRepository.settings.value.defaultChartMetric == TrackerChartMetric.MINUTES) {
            TrackerChartMetric.MINUTES
        } else {
            TrackerChartMetric.PAGES
        }
    )
    val selectedMetric: StateFlow<TrackerChartMetric> = _selectedMetric

    val analytics: StateFlow<TrackerAnalyticsSnapshot> = combine(
        dailyLogs,
        trackerBooks,
        allBookNotes,
        appSettings,
        todaySummary,
        _selectedRange,
        _selectedMetric
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val logs = values[0] as Map<Long, DailyReadingLog>
        @Suppress("UNCHECKED_CAST")
        val books = values[1] as Map<String, BookTrackerEntry>
        @Suppress("UNCHECKED_CAST")
        val notes = values[2] as List<BookNote>
        val settings = values[3] as AppSettings
        val summary = values[4] as TodayGoalSummary
        val range = values[5] as ActivityRange
        val metric = values[6] as TrackerChartMetric

        buildAnalyticsSnapshot(
            logs = logs,
            books = books,
            notes = notes,
            settings = settings,
            summary = summary,
            range = range,
            metric = metric
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TrackerAnalyticsSnapshot()
    )

    val shelfBooks: StateFlow<List<ShelfBookItem>> = combine(
        trackerBooks,
        recentPdfs,
        allBookNotes,
        dailyLogs,
        todaySummary
    ) { booksMap, recentsList, notesList, logsMap, summary ->
        val recentsByKey = LinkedHashMap<String, PdfRecentItem>(recentsList.size)
        for (item in recentsList) {
            val key = PdfDocumentStorage.getDocumentKey(Uri.parse(item.uriString))
            recentsByKey[key] = item
        }
        val notesCounts = notesList.groupingBy { it.docKey }.eachCount()

        val timePerBook = HashMap<String, Long>()
        for (log in logsMap.values) {
            for ((docKey, ms) in log.perBookMs) {
                timePerBook[docKey] = (timePerBook[docKey] ?: 0L) + ms
            }
        }

        val allKeys = (booksMap.keys + recentsByKey.keys).distinct()
        allKeys.mapNotNull { docKey ->
            val entry = booksMap[docKey]
            val recent = recentsByKey[docKey]
            // Include books explicitly tracked OR present in recents with any reading progress
            val status = entry?.status ?: ReadingStatus.NONE
            if (entry == null && recent == null) return@mapNotNull null

            val uriString = entry?.uriString?.ifBlank { recent?.uriString ?: "" } ?: recent?.uriString ?: return@mapNotNull null
            val fileName = entry?.fileName?.ifBlank { recent?.fileName ?: "Document.pdf" } ?: recent?.fileName ?: "Document.pdf"
            val pageCount = maxOf(entry?.pageCount ?: 0, recent?.pageCount ?: 0)
            val lastReadPage = recent?.lastReadPage ?: ((entry?.uniquePagesRead ?: 0) - 1).coerceAtLeast(0)
            val recordedMs = maxOf(
                timePerBook[docKey] ?: 0L,
                ReadingStats.totalFor(getApplication(), uriString)
            )
            val eta = if (pageCount > 0) {
                TrackerCalculators.computeEta(
                    pageCount = pageCount,
                    lastReadPage = lastReadPage,
                    status = status,
                    pagesPerHour = summary.pagesPerHour
                )
            } else null

            ShelfBookItem(
                docKey = docKey,
                uriString = uriString,
                fileName = fileName,
                pageCount = pageCount,
                lastReadPage = lastReadPage,
                status = status,
                rating = entry?.rating ?: 0f,
                reviewComment = entry?.reviewComment ?: "",
                startedAt = entry?.startedAt,
                finishedAt = entry?.finishedAt,
                updatedAt = maxOf(entry?.updatedAt ?: 0L, recent?.recent_timestamp ?: 0L),
                notesCount = notesCounts[docKey] ?: 0,
                timeSpentMs = recordedMs,
                etaInfo = eta,
                thumbnailPath = recent?.thumbnailPath
            )
        }.sortedByDescending { it.updatedAt }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun setActivityRange(range: ActivityRange) {
        _selectedRange.value = range
    }

    fun setActivityMetric(metric: TrackerChartMetric) {
        _selectedMetric.value = if (metric == TrackerChartMetric.MINUTES) {
            TrackerChartMetric.MINUTES
        } else {
            TrackerChartMetric.PAGES
        }
    }

    suspend fun resolveIdentityUri(uri: Uri): Uri = withContext(Dispatchers.IO) {
        pdfRepository.resolveIdentityUri(uri)
    }

    fun setBookStatusByKey(
        docKey: String,
        uriString: String,
        fileName: String,
        pageCount: Int,
        status: ReadingStatus
    ) {
        viewModelScope.launch {
            trackerRepository.setBookStatusByKey(
                docKey = docKey,
                uriString = uriString,
                fileName = fileName,
                pageCount = pageCount,
                status = status
            )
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
            trackerRepository.setBookRatingAndReview(
                docKey = docKey,
                uriString = uriString,
                fileName = fileName,
                pageCount = pageCount,
                rating = rating,
                reviewComment = reviewComment
            )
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
            trackerRepository.updateBookDates(
                docKey = docKey,
                startedAt = startedAt,
                finishedAt = finishedAt,
                uriString = uriString,
                fileName = fileName,
                pageCount = pageCount
            )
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
        if (content.isBlank()) return
        viewModelScope.launch {
            val existing = noteId?.let { id -> trackerRepository.notes.value.firstOrNull { it.id == id } }
            val note = BookNote(
                id = existing?.id ?: UUID.randomUUID().toString(),
                docKey = docKey,
                fileName = fileName,
                pageIndex = pageIndex,
                noteType = noteType,
                title = title.trim(),
                content = content.trim(),
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            trackerRepository.addOrUpdateNote(note)
        }
    }

    fun deleteBookNote(noteId: String) {
        viewModelScope.launch {
            trackerRepository.deleteNote(noteId)
        }
    }

    fun logManualSession(
        epochDay: Long,
        pages: Int,
        minutes: Int,
        bookDocKey: String?,
        overwriteDayTotals: Boolean
    ) {
        viewModelScope.launch {
            trackerRepository.logManualSession(
                epochDay = epochDay,
                addPages = pages,
                addMinutes = minutes,
                bookDocKey = bookDocKey,
                overwriteDayTotals = overwriteDayTotals
            )
        }
    }

    fun useManualStreakFreeze(epochDay: Long) {
        viewModelScope.launch {
            trackerRepository.useManualStreakFreeze(epochDay)
        }
    }

    // Tracker customization settings updaters
    fun updateDailyGoalMode(mode: DailyGoalMode) = settingsRepository.updateDailyGoalMode(mode)
    fun updateDailyPagesTarget(target: Int) = settingsRepository.updateDailyPagesTarget(target)
    fun updateDailyMinutesTarget(target: Int) = settingsRepository.updateDailyMinutesTarget(target)
    fun updateYearlyBooksTarget(target: Int) = settingsRepository.updateYearlyBooksTarget(target)
    fun updateShowHomeGoalWidget(show: Boolean) = settingsRepository.updateShowHomeGoalWidget(show)
    fun updateHomeGoalWidgetStyle(style: GoalWidgetStyle) = settingsRepository.updateHomeGoalWidgetStyle(style)
    fun updateShowTrackerBadgesOnCards(show: Boolean) = settingsRepository.updateShowTrackerBadgesOnCards(show)
    fun updateShowEtaOnCards(show: Boolean) = settingsRepository.updateShowEtaOnCards(show)
    fun updatePageDwellSeconds(seconds: Int) = settingsRepository.updatePageDwellSeconds(seconds)
    fun updateAutoSetCurrentlyReading(enabled: Boolean) = settingsRepository.updateAutoSetCurrentlyReading(enabled)
    fun updateAutoPromptFinishPercent(percent: Int) = settingsRepository.updateAutoPromptFinishPercent(percent)
    fun updateStreakFreezePerWeek(count: Int) = settingsRepository.updateStreakFreezePerWeek(count)
    fun updateWeekStartDay(day: Int) = settingsRepository.updateWeekStartDay(day)
    fun updateDefaultChartRangeDays(days: Int) {
        settingsRepository.updateDefaultChartRangeDays(days)
        _selectedRange.value = when (days) {
            30 -> ActivityRange.THIRTY_DAYS
            90, 365 -> ActivityRange.TWELVE_MONTHS
            else -> ActivityRange.SEVEN_DAYS
        }
    }

    fun updateDefaultChartMetric(metric: TrackerChartMetric) {
        settingsRepository.updateDefaultChartMetric(metric)
        setActivityMetric(metric)
    }

    fun updateHeatmapWeeks(weeks: Int) = settingsRepository.updateHeatmapWeeks(weeks)
    fun updateShowGoalLineOnCharts(show: Boolean) = settingsRepository.updateShowGoalLineOnCharts(show)

    fun resetAllTrackerHistory() {
        viewModelScope.launch {
            trackerRepository.clearAllTrackerData()
        }
    }

    private fun buildAnalyticsSnapshot(
        logs: Map<Long, DailyReadingLog>,
        books: Map<String, BookTrackerEntry>,
        notes: List<BookNote>,
        settings: AppSettings,
        summary: TodayGoalSummary,
        range: ActivityRange,
        metric: TrackerChartMetric
    ): TrackerAnalyticsSnapshot {
        val today = ReadingStats.currentEpochDay()

        // Lifetime KPIs
        var lifetimePages = 0
        var lifetimeMs = 0L
        val perBookPagesTotal = HashMap<String, Int>()
        val perBookMsTotal = HashMap<String, Long>()
        for (log in logs.values) {
            lifetimePages += log.effectivePagesRead
            lifetimeMs += log.effectiveTotalMs
            for ((k, p) in log.perBookPages) {
                perBookPagesTotal[k] = (perBookPagesTotal[k] ?: 0) + p
            }
            for ((k, ms) in log.perBookMs) {
                perBookMsTotal[k] = (perBookMsTotal[k] ?: 0L) + ms
            }
        }
        val lifetimeHours = lifetimeMs / 3_600_000f

        val ratedEntries = books.values.filter { it.rating > 0f }
        val avgRating = if (ratedEntries.isNotEmpty()) {
            ratedEntries.sumOf { it.rating.toDouble() }.toFloat() / ratedEntries.size
        } else 0f

        // Yearly book challenge pace
        val cal = Calendar.getInstance()
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR).coerceAtLeast(1)
        val daysInYear = cal.getActualMaximum(Calendar.DAY_OF_YEAR).coerceAtLeast(365)
        val expectedByNow = (settings.yearlyBooksTarget.toFloat() * (dayOfYear.toFloat() / daysInYear.toFloat())).toInt()
        val yearlyPaceLabel = when {
            summary.booksFinishedThisYear >= settings.yearlyBooksTarget -> "Challenge complete!"
            summary.booksFinishedThisYear >= expectedByNow -> "On track"
            else -> {
                val behind = (expectedByNow - summary.booksFinishedThisYear).coerceAtLeast(1)
                "$behind ${if (behind == 1) "book" else "books"} behind"
            }
        }

        // Bar Chart Points
        val barPoints = buildBarChartPoints(logs, settings, today, range)

        // Consistency Heatmap
        val heatmapColumns = buildHeatmapColumns(logs, settings, today)
        val weekLabels = weekDayInitials(settings.weekStartDay)

        // Improvement Trend
        val trendSummary = buildTrendSummary(logs, today, range, metric)

        // Library & Rating Breakdown
        val statusCounts = LinkedHashMap<ReadingStatus, Int>()
        for (status in listOf(
            ReadingStatus.FINISHED,
            ReadingStatus.CURRENTLY_READING,
            ReadingStatus.WANT_TO_READ,
            ReadingStatus.ON_HOLD
        )) {
            statusCounts[status] = books.values.count { it.status == status }
        }
        val ratingDist = LinkedHashMap<Int, Int>()
        for (star in 5 downTo 1) {
            ratingDist[star] = books.values.count { entry ->
                val rounded = kotlin.math.ceil(entry.rating.toDouble()).toInt()
                entry.rating > 0f && rounded == star
            }
        }
        val allBookKeys = (books.keys + perBookMsTotal.keys + perBookPagesTotal.keys).distinct()
        val top3Books = allBookKeys.mapNotNull { key ->
            val entry = books[key]
            val ms = perBookMsTotal[key] ?: 0L
            val p = maxOf(perBookPagesTotal[key] ?: 0, entry?.uniquePagesRead ?: 0)
            if (ms <= 0L && p <= 0) return@mapNotNull null
            TopBookStat(
                docKey = key,
                uriString = entry?.uriString ?: key,
                fileName = entry?.fileName ?: "Document",
                pagesRead = p,
                totalMs = ms
            )
        }.sortedWith(compareByDescending<TopBookStat> { it.totalMs }.thenByDescending { it.pagesRead })
            .take(3)

        // Yesterday freeze availability
        val yesterday = today - 1L
        val yesterdayLog = logs[yesterday]
        val yesterdayEval = TrackerCalculators.evaluateDailyGoal(
            log = yesterdayLog,
            pagesTarget = settings.dailyPagesTarget,
            minutesTarget = settings.dailyMinutesTarget,
            mode = settings.dailyGoalMode
        )
        val canOfferFreeze = !yesterdayEval.isGoalMet &&
            yesterdayLog?.freezeUsed != true &&
            summary.freezesUsedThisWeek < settings.streakFreezePerWeek &&
            logs.keys.any { it < yesterday }

        // Motivation Insights
        val insights = buildMotivationInsights(
            summary = summary,
            settings = settings,
            trend = trendSummary,
            dayOfYear = dayOfYear,
            daysInYear = daysInYear,
            canOfferFreeze = canOfferFreeze
        )

        return TrackerAnalyticsSnapshot(
            lifetimePages = lifetimePages,
            lifetimeHours = lifetimeHours,
            averagePagesPerHour = summary.pagesPerHour,
            averageRating = avgRating,
            ratedBooksCount = ratedEntries.size,
            yearlyPaceLabel = yearlyPaceLabel,
            barPoints = barPoints,
            heatmapColumns = heatmapColumns,
            weekDayLabels = weekLabels,
            trendSummary = trendSummary,
            statusCounts = statusCounts,
            ratingDistribution = ratingDist,
            top3Books = top3Books,
            motivationInsights = insights,
            canOfferManualFreeze = canOfferFreeze,
            yesterdayEpochDay = yesterday
        )
    }

    private fun buildBarChartPoints(
        logs: Map<Long, DailyReadingLog>,
        settings: AppSettings,
        today: Long,
        range: ActivityRange
    ): List<BarChartPoint> {
        val shortDayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val shortNumFormat = SimpleDateFormat("d", Locale.getDefault())
        val fullDateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        val monthShortFormat = SimpleDateFormat("MMM", Locale.getDefault())
        val monthFullFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

        return when (range) {
            ActivityRange.SEVEN_DAYS -> {
                val startDay = today - 6L
                (startDay..today).map { day ->
                    val date = Date(epochDayToMillis(day))
                    val log = logs[day]
                    val eval = TrackerCalculators.evaluateDailyGoal(
                        log = log,
                        pagesTarget = settings.dailyPagesTarget,
                        minutesTarget = settings.dailyMinutesTarget,
                        mode = settings.dailyGoalMode
                    )
                    BarChartPoint(
                        id = day,
                        shortLabel = if (day == today) "Today" else shortDayFormat.format(date).take(3),
                        fullDateLabel = fullDateFormat.format(date),
                        pages = eval.pagesRead,
                        minutes = eval.minutesRead,
                        booksCount = maxOf(log?.perBookPages?.size ?: 0, log?.perBookMs?.size ?: 0),
                        isGoalMet = eval.isGoalMet
                    )
                }
            }

            ActivityRange.THIRTY_DAYS -> {
                val startDay = today - 29L
                (startDay..today).mapIndexed { index, day ->
                    val date = Date(epochDayToMillis(day))
                    val log = logs[day]
                    val eval = TrackerCalculators.evaluateDailyGoal(
                        log = log,
                        pagesTarget = settings.dailyPagesTarget,
                        minutesTarget = settings.dailyMinutesTarget,
                        mode = settings.dailyGoalMode
                    )
                    val label = if (index == 0 || index == 7 || index == 14 || index == 21 || index == 29) {
                        if (day == today) "Today" else shortNumFormat.format(date)
                    } else ""
                    BarChartPoint(
                        id = day,
                        shortLabel = label,
                        fullDateLabel = fullDateFormat.format(date),
                        pages = eval.pagesRead,
                        minutes = eval.minutesRead,
                        booksCount = maxOf(log?.perBookPages?.size ?: 0, log?.perBookMs?.size ?: 0),
                        isGoalMet = eval.isGoalMet
                    )
                }
            }

            ActivityRange.TWELVE_MONTHS -> {
                val cal = Calendar.getInstance()
                val monthStart = cal.clone() as Calendar
                monthStart.set(Calendar.DAY_OF_MONTH, 1)
                monthStart.set(Calendar.HOUR_OF_DAY, 12)
                monthStart.set(Calendar.MINUTE, 0)
                monthStart.set(Calendar.SECOND, 0)
                monthStart.set(Calendar.MILLISECOND, 0)
                monthStart.add(Calendar.MONTH, -11)

                val points = ArrayList<BarChartPoint>(12)
                for (m in 0 until 12) {
                    val year = monthStart.get(Calendar.YEAR)
                    val month = monthStart.get(Calendar.MONTH)
                    val daysInMonth = monthStart.getActualMaximum(Calendar.DAY_OF_MONTH)
                    val firstEpoch = millisToEpochDay(monthStart.timeInMillis)
                    val lastEpoch = firstEpoch + daysInMonth - 1

                    var pagesSum = 0
                    var minsSum = 0
                    var metDays = 0
                    val bookKeys = HashSet<String>()
                    for (d in firstEpoch..lastEpoch) {
                        val log = logs[d] ?: continue
                        pagesSum += log.effectivePagesRead
                        minsSum += log.effectiveMinutesRead
                        bookKeys.addAll(log.perBookPages.keys)
                        bookKeys.addAll(log.perBookMs.keys)
                        if (TrackerCalculators.evaluateDailyGoal(
                                log = log,
                                pagesTarget = settings.dailyPagesTarget,
                                minutesTarget = settings.dailyMinutesTarget,
                                mode = settings.dailyGoalMode
                            ).isGoalMet
                        ) {
                            metDays++
                        }
                    }

                    val date = monthStart.time
                    points.add(
                        BarChartPoint(
                            id = (year * 100L + month).toLong(),
                            shortLabel = monthShortFormat.format(date).take(3),
                            fullDateLabel = monthFullFormat.format(date),
                            pages = pagesSum,
                            minutes = minsSum,
                            booksCount = bookKeys.size,
                            isGoalMet = metDays > 0
                        )
                    )
                    monthStart.add(Calendar.MONTH, 1)
                }
                points
            }
        }
    }

    private fun buildHeatmapColumns(
        logs: Map<Long, DailyReadingLog>,
        settings: AppSettings,
        today: Long
    ): List<List<HeatmapDayCell>> {
        val weeks = settings.heatmapWeeks.coerceIn(12, 52)
        val dateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

        // epochDay = 0 is Thursday (Calendar.THURSDAY = 5).
        // Shift so row index 0 matches settings.weekStartDay.
        val todayDow = epochDayToCalendarDow(today)
        val todayRowIndex = ((todayDow - settings.weekStartDay) + 7) % 7
        val currentWeekStartEpoch = today - todayRowIndex
        val firstWeekStartEpoch = currentWeekStartEpoch - (weeks - 1L) * 7L

        val columns = ArrayList<List<HeatmapDayCell>>(weeks)
        for (w in 0 until weeks) {
            val col = ArrayList<HeatmapDayCell>(7)
            for (r in 0 until 7) {
                val day = firstWeekStartEpoch + w * 7L + r
                val isFuture = day > today
                val log = logs[day]
                val pages = log?.effectivePagesRead ?: 0
                val minutes = log?.effectiveMinutesRead ?: 0
                val booksCount = if (log != null) (log.perBookPages.keys + log.perBookMs.keys).size else 0

                val level = if (isFuture) {
                    0
                } else {
                    val eval = TrackerCalculators.evaluateDailyGoal(
                        log = log,
                        pagesTarget = settings.dailyPagesTarget,
                        minutesTarget = settings.dailyMinutesTarget,
                        mode = settings.dailyGoalMode
                    )
                    val pFrac = eval.pagesFraction
                    val mFrac = eval.minutesFraction
                    val score = maxOf(pFrac, mFrac)
                    when {
                        pages <= 0 && minutes <= 0 -> 0
                        score >= 1f -> 4
                        score >= 0.65f -> 3
                        score >= 0.30f -> 2
                        else -> 1
                    }
                }

                col.add(
                    HeatmapDayCell(
                        epochDay = day,
                        level = level,
                        pages = pages,
                        minutes = minutes,
                        booksCount = booksCount,
                        dateLabel = dateFormat.format(Date(epochDayToMillis(day))),
                        isFuture = isFuture,
                        isToday = day == today
                    )
                )
            }
            columns.add(col)
        }
        return columns
    }

    private fun buildTrendSummary(
        logs: Map<Long, DailyReadingLog>,
        today: Long,
        range: ActivityRange,
        metric: TrackerChartMetric
    ): TrendSummary {
        val windowDays = if (range == ActivityRange.TWELVE_MONTHS) 30 else 14
        val unitLabel = if (metric == TrackerChartMetric.MINUTES) "min/day" else "pages/day"
        val labelFormat = SimpleDateFormat("MMM d", Locale.getDefault())
        val points = ArrayList<TrendPoint>(windowDays)

        var currentSum = 0f
        var previousSum = 0f

        for (i in 0 until windowDays) {
            val offsetFromToday = (windowDays - 1 - i).toLong()
            val curDay = today - offsetFromToday
            val prevDay = curDay - windowDays.toLong()
            val curVal = metricValue(logs[curDay], metric)
            val prevVal = metricValue(logs[prevDay], metric)
            currentSum += curVal
            previousSum += prevVal
            val label = if (i == 0 || i == windowDays / 2 || i == windowDays - 1) {
                labelFormat.format(Date(epochDayToMillis(curDay)))
            } else ""
            points.add(TrendPoint(i, label, curVal, prevVal))
        }

        val currentAvg = currentSum / windowDays
        val previousAvg = previousSum / windowDays
        val hasPrior = previousSum > 0f
        val deltaPercent = if (hasPrior) {
            (((currentAvg - previousAvg) / previousAvg) * 100f).toInt()
        } else 0

        return TrendSummary(
            points = points,
            deltaPercent = deltaPercent,
            hasPriorData = hasPrior,
            currentAvg = currentAvg,
            previousAvg = previousAvg,
            unitLabel = unitLabel,
            periodSubtitle = "Last ${windowDays}d vs prior ${windowDays}d"
        )
    }

    private fun metricValue(log: DailyReadingLog?, metric: TrackerChartMetric): Float {
        if (log == null) return 0f
        return if (metric == TrackerChartMetric.MINUTES) {
            log.effectiveMinutesRead.toFloat()
        } else {
            log.effectivePagesRead.toFloat()
        }
    }

    private fun buildMotivationInsights(
        summary: TodayGoalSummary,
        settings: AppSettings,
        trend: TrendSummary,
        dayOfYear: Int,
        daysInYear: Int,
        canOfferFreeze: Boolean
    ): List<MotivationInsight> {
        val list = ArrayList<MotivationInsight>()
        val eval = summary.evaluation

        // 1. Today's goal nudge
        if (eval.isGoalMet) {
            list.add(
                MotivationInsight(
                    id = "today_met",
                    title = "Daily goal achieved!",
                    detail = "You logged ${eval.pagesRead} pages & ${eval.minutesRead} min today — streak at ${summary.currentStreak}d.",
                    kind = MotivationKind.TODAY_PROGRESS
                )
            )
        } else {
            val pagesLeft = (eval.pagesTarget - eval.pagesRead).coerceAtLeast(0)
            val minsLeft = (eval.minutesTarget - eval.minutesRead).coerceAtLeast(0)
            val detail = when (eval.mode) {
                DailyGoalMode.PAGES_ONLY -> "Only $pagesLeft more pages to hit today's ${eval.pagesTarget}-page goal."
                DailyGoalMode.TIME_ONLY -> "Read $minsLeft more minutes to complete today's ${eval.minutesTarget}-min goal."
                DailyGoalMode.EITHER -> "Read $pagesLeft pages or $minsLeft min to keep your streak growing!"
                DailyGoalMode.BOTH -> "$pagesLeft pages and $minsLeft min remaining to complete both targets today."
            }
            list.add(
                MotivationInsight(
                    id = "today_nudge",
                    title = "Keep today's momentum",
                    detail = detail,
                    kind = MotivationKind.TODAY_PROGRESS
                )
            )
        }

        // 2. Weekly streak freeze / recovery banner
        if (canOfferFreeze) {
            list.add(
                MotivationInsight(
                    id = "manual_freeze",
                    title = "Yesterday missed your target",
                    detail = "Apply a weekly Streak Freeze (${summary.freezeLimitPerWeek - summary.freezesUsedThisWeek} left this week) to protect your streak.",
                    kind = MotivationKind.STREAK_FREEZE,
                    showFreezeAction = true
                )
            )
        } else if (summary.isFreezeActiveToday) {
            list.add(
                MotivationInsight(
                    id = "freeze_active",
                    title = "Streak Freeze protected you!",
                    detail = "Your ${summary.currentStreak}-day streak was saved — read today to lock it in.",
                    kind = MotivationKind.STREAK_FREEZE
                )
            )
        }

        // 3. Trend delta insight
        if (trend.hasPriorData && trend.deltaPercent != 0) {
            val verb = if (trend.deltaPercent > 0) "more" else "less"
            val absPct = kotlin.math.abs(trend.deltaPercent)
            list.add(
                MotivationInsight(
                    id = "trend_delta",
                    title = if (trend.deltaPercent > 0) "Upward reading momentum (+$absPct%)" else "Pace dipped slightly (-$absPct%)",
                    detail = "You averaged $absPct% $verb ${trend.unitLabel} over ${trend.periodSubtitle.lowercase(Locale.ROOT)}.",
                    kind = MotivationKind.TREND_DELTA
                )
            )
        }

        // 4. Yearly book projection
        if (summary.booksFinishedThisYear > 0 && dayOfYear > 0) {
            val projected = ((summary.booksFinishedThisYear.toFloat() / dayOfYear.toFloat()) * daysInYear).toInt()
                .coerceAtLeast(summary.booksFinishedThisYear)
            list.add(
                MotivationInsight(
                    id = "yearly_proj",
                    title = "Yearly pace: ~$projected books/year",
                    detail = "${summary.booksFinishedThisYear} of ${settings.yearlyBooksTarget} challenge books completed so far.",
                    kind = MotivationKind.YEARLY_PACE
                )
            )
        }

        return list
    }

    private fun weekDayInitials(weekStartDay: Int): List<String> {
        val names = listOf("S", "M", "T", "W", "T", "F", "S") // index 0=SUN .. 6=SAT
        val startIdx = (weekStartDay - Calendar.SUNDAY).coerceIn(0, 6)
        return (0 until 7).map { offset -> names[(startIdx + offset) % 7] }
    }

    private fun epochDayToCalendarDow(epochDay: Long): Int {
        // epochDay = 0 is Thursday (Calendar.THURSDAY = 5, 0-based index 4 from Sunday)
        val zeroBasedFromSun = Math.floorMod(epochDay + 4L, 7L).toInt()
        return zeroBasedFromSun + 1
    }

    companion object {
        fun epochDayToMillis(epochDay: Long): Long {
            val cal = Calendar.getInstance()
            cal.timeInMillis = 0L
            // Set to UTC epoch day then normalize to local noon for safe date formatting
            val daysOffset = epochDay.toInt()
            val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
            utcCal.set(1970, Calendar.JANUARY, 1, 12, 0, 0)
            utcCal.set(Calendar.MILLISECOND, 0)
            utcCal.add(Calendar.DAY_OF_YEAR, daysOffset)
            cal.set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                12, 0, 0
            )
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }

        fun millisToEpochDay(millis: Long): Long {
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                set(
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH),
                    0, 0, 0
                )
                set(Calendar.MILLISECOND, 0)
            }
            return utcCal.timeInMillis / 86_400_000L
        }
    }
}
