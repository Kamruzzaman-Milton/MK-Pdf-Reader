package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.settings.AppSettings
import com.example.data.settings.DailyGoalMode
import com.example.data.settings.ReadingStats
import com.example.data.settings.SettingsRepository
import com.example.data.tracker.AchievementsManager
import com.example.data.tracker.BookNote
import com.example.data.tracker.BookNoteType
import com.example.data.tracker.BookTrackerEntry
import com.example.data.tracker.DailyReadingLog
import com.example.data.tracker.ReadingStatus
import com.example.data.tracker.TrackerAchievement
import com.example.data.tracker.TrackerCalculators
import com.example.data.tracker.TrackerRepository
import com.example.data.tracker.TrackerStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrackerEngineTest {

    private lateinit var context: Context
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var trackerRepository: TrackerRepository

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        settingsRepository = SettingsRepository.getInstance(context)
        settingsRepository.updateDailyGoalMode(DailyGoalMode.EITHER)
        settingsRepository.updateDailyPagesTarget(15)
        settingsRepository.updateDailyMinutesTarget(20)
        settingsRepository.updateYearlyBooksTarget(12)
        settingsRepository.updateStreakFreezePerWeek(1)
        settingsRepository.updateWeekStartDay(Calendar.SATURDAY)
        settingsRepository.updateAutoSetCurrentlyReading(true)

        trackerRepository = TrackerRepository.getInstance(context)
        trackerRepository.clearAllTrackerData()
    }

    @Test
    fun `daily goal evaluation handles all four modes correctly`() {
        val log = DailyReadingLog(
            epochDay = 20000L,
            totalMs = 25 * 60_000L,
            pagesReadCount = 10
        )

        val pagesOnly = TrackerCalculators.evaluateDailyGoal(
            log = log,
            pagesTarget = 15,
            minutesTarget = 20,
            mode = DailyGoalMode.PAGES_ONLY
        )
        assertFalse(pagesOnly.isGoalMet)

        val timeOnly = TrackerCalculators.evaluateDailyGoal(
            log = log,
            pagesTarget = 15,
            minutesTarget = 20,
            mode = DailyGoalMode.TIME_ONLY
        )
        assertTrue(timeOnly.isGoalMet)

        val either = TrackerCalculators.evaluateDailyGoal(
            log = log,
            pagesTarget = 15,
            minutesTarget = 20,
            mode = DailyGoalMode.EITHER
        )
        assertTrue(either.isGoalMet)

        val bothNotMet = TrackerCalculators.evaluateDailyGoal(
            log = log,
            pagesTarget = 15,
            minutesTarget = 20,
            mode = DailyGoalMode.BOTH
        )
        assertFalse(bothNotMet.isGoalMet)

        val bothMet = TrackerCalculators.evaluateDailyGoal(
            log = log.copy(pagesReadCount = 15),
            pagesTarget = 15,
            minutesTarget = 20,
            mode = DailyGoalMode.BOTH
        )
        assertTrue(bothMet.isGoalMet)
    }

    @Test
    fun `same day unique page dwell deduplicates revisits and auto-promotes status`() = runBlocking {
        val uri = Uri.parse("file:///storage/emulated/0/Books/CleanCode.pdf")
        trackerRepository.recordUniquePageRead(uri, "CleanCode.pdf", 300, 0)
        trackerRepository.recordUniquePageRead(uri, "CleanCode.pdf", 300, 0) // duplicate same page today
        val afterTwoPages = trackerRepository.recordUniquePageRead(uri, "CleanCode.pdf", 300, 1)

        val today = ReadingStats.currentEpochDay()
        val todayLog = trackerRepository.dailyLogs.value[today]
        assertEquals(2, todayLog?.effectivePagesRead)
        assertEquals(2, afterTwoPages.uniquePagesRead)
        assertEquals(ReadingStatus.CURRENTLY_READING, afterTwoPages.status)
    }

    @Test
    fun `streak preserves across missed yesterday with weekly freeze`() = runBlocking {
        val today = ReadingStats.currentEpochDay()
        // Read 20 pages two days ago and yesterday was missed; read 20 pages today
        trackerRepository.logManualSession(epochDay = today - 2L, pages = 20, minutes = 0)
        trackerRepository.logManualSession(epochDay = today, pages = 20, minutes = 0)

        val summaryWithFreeze = trackerRepository.todaySummary.first { it.currentStreak == 2 }
        assertEquals(2, summaryWithFreeze.currentStreak)
        assertEquals(1, summaryWithFreeze.freezesUsedThisWeek)

        // When freezes per week are disabled, the missed day breaks the streak
        settingsRepository.updateStreakFreezePerWeek(0)
        val summaryNoFreeze = trackerRepository.todaySummary.first { it.freezeLimitPerWeek == 0 }
        assertEquals(1, summaryNoFreeze.currentStreak)
    }

    @Test
    fun `tracker storage round trips books notes daily logs and achievements`() {
        val books = mapOf(
            "doc_abc" to BookTrackerEntry(
                docKey = "doc_abc",
                uriString = "file:///books/sample.pdf",
                fileName = "sample.pdf",
                pageCount = 120,
                status = ReadingStatus.FINISHED,
                rating = 4.5f,
                reviewComment = "Great technical read.",
                startedAt = 1_700_000_000_000L,
                finishedAt = 1_700_100_000_000L,
                uniquePagesRead = 120,
                readPageIndices = setOf(0, 1, 2)
            )
        )
        val notes = listOf(
            BookNote(
                id = "n1",
                docKey = "doc_abc",
                fileName = "sample.pdf",
                pageIndex = 12,
                noteType = BookNoteType.QUOTE,
                title = "Core principle",
                content = "Simplicity is prerequisite for reliability."
            )
        )
        val logs = mapOf(
            20010L to DailyReadingLog(
                epochDay = 20010L,
                totalMs = 1_800_000L,
                pagesReadCount = 18,
                uniquePageKeys = setOf("doc_abc:0", "doc_abc:1"),
                perBookPages = mapOf("doc_abc" to 2),
                perBookMs = mapOf("doc_abc" to 1_800_000L),
                manualPagesAdjustment = 5,
                manualMinutesAdjustment = 10,
                freezeUsed = true
            )
        )
        val achievements = listOf(
            TrackerAchievement(id = "first_step", unlockedAt = 1_700_000_000_000L, progress = 1)
        )

        TrackerStorage.saveBooks(context, books)
        TrackerStorage.saveNotes(context, notes)
        TrackerStorage.saveDailyLogs(context, logs)
        TrackerStorage.saveAchievements(context, achievements)

        assertEquals(books, TrackerStorage.loadBooks(context))
        assertEquals(notes, TrackerStorage.loadNotes(context))
        assertEquals(logs, TrackerStorage.loadDailyLogs(context))
        assertEquals(achievements, TrackerStorage.loadAchievements(context))
    }

    @Test
    fun `achievements manager unlocks milestones cleanly at thresholds`() {
        val now = System.currentTimeMillis()
        val settings = AppSettings(
            dailyPagesTarget = 15,
            dailyMinutesTarget = 20,
            dailyGoalMode = DailyGoalMode.EITHER,
            yearlyBooksTarget = 2
        )
        val logs = mapOf(
            20001L to DailyReadingLog(epochDay = 20001L, pagesReadCount = 120, totalMs = 65 * 60_000L)
        )
        val books = mapOf(
            "b1" to BookTrackerEntry("b1", "file:///b1.pdf", "b1.pdf", 200, ReadingStatus.FINISHED, rating = 5f, finishedAt = now),
            "b2" to BookTrackerEntry("b2", "file:///b2.pdf", "b2.pdf", 180, ReadingStatus.FINISHED, rating = 4f, finishedAt = now)
        )

        val result = AchievementsManager.evaluate(
            logs = logs,
            books = books,
            notes = emptyList(),
            settings = settings,
            bestStreak = 3,
            booksFinishedThisYear = 2,
            existingUnlocked = emptyList(),
            nowMs = now
        )

        val unlockedIds = result.newlyUnlocked.map { it.id }.toSet()
        assertTrue("first_step" in unlockedIds)
        assertTrue("streak_3" in unlockedIds)
        assertTrue("pages_100" in unlockedIds)
        assertTrue("century_day" in unlockedIds)
        assertTrue("marathon_60" in unlockedIds)
        assertTrue("first_finish" in unlockedIds)
        assertTrue("challenge_champ" in unlockedIds)
        assertFalse("shelf_master" in unlockedIds)
    }
}
