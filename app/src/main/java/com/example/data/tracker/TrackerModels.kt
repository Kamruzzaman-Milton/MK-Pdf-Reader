package com.example.data.tracker

import com.example.data.settings.DailyGoalMode
import java.util.UUID
import kotlin.math.roundToInt

enum class ReadingStatus(val displayName: String, val shortLabel: String) {
    NONE("None", "None"),
    WANT_TO_READ("Want to Read", "Plan"),
    CURRENTLY_READING("Currently Reading", "Reading"),
    FINISHED("Finished", "Done"),
    ON_HOLD("On Hold", "Hold")
}

enum class BookNoteType(val displayName: String) {
    NOTE("Note"),
    QUOTE("Quote"),
    SUMMARY("Summary")
}

data class BookTrackerEntry(
    val docKey: String,
    val uriString: String,
    val fileName: String,
    val pageCount: Int = 0,
    val status: ReadingStatus = ReadingStatus.NONE,
    val rating: Float = 0f,
    val reviewComment: String = "",
    val startedAt: Long? = null,
    val finishedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val uniquePagesRead: Int = 0,
    val readPageIndices: Set<Int> = emptySet()
)

data class BookNote(
    val id: String = UUID.randomUUID().toString(),
    val docKey: String,
    val fileName: String,
    val pageIndex: Int? = null,
    val noteType: BookNoteType = BookNoteType.NOTE,
    val title: String = "",
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class DailyReadingLog(
    val epochDay: Long,
    val totalMs: Long = 0L,
    val pagesReadCount: Int = 0,
    val uniquePageKeys: Set<String> = emptySet(),
    val perBookPages: Map<String, Int> = emptyMap(),
    val perBookMs: Map<String, Long> = emptyMap(),
    val manualPagesAdjustment: Int = 0,
    val manualMinutesAdjustment: Int = 0,
    val freezeUsed: Boolean = false
) {
    val effectivePagesRead: Int
        get() = (pagesReadCount.coerceAtLeast(uniquePageKeys.size) + manualPagesAdjustment).coerceAtLeast(0)

    val effectiveTotalMs: Long
        get() = (totalMs + manualMinutesAdjustment * 60_000L).coerceAtLeast(0L)

    val effectiveMinutesRead: Int
        get() = (effectiveTotalMs / 60_000L).toInt().coerceAtLeast(0)
}

data class DailyGoalEvaluation(
    val pagesRead: Int,
    val pagesTarget: Int,
    val minutesRead: Int,
    val minutesTarget: Int,
    val mode: DailyGoalMode,
    val isGoalMet: Boolean,
    val progressFraction: Float
) {
    val pagesFraction: Float
        get() = if (pagesTarget > 0) (pagesRead.toFloat() / pagesTarget.toFloat()).coerceIn(0f, 1f) else 1f

    val minutesFraction: Float
        get() = if (minutesTarget > 0) (minutesRead.toFloat() / minutesTarget.toFloat()).coerceIn(0f, 1f) else 1f
}

data class BookEtaInfo(
    val estimatedMinutesLeft: Int,
    val pagesPerHour: Float
) {
    fun formatCompact(): String {
        if (estimatedMinutesLeft <= 0) return ""
        val hours = estimatedMinutesLeft / 60
        val mins = estimatedMinutesLeft % 60
        return when {
            hours > 0 && mins > 0 -> "~${hours}h ${mins}m left"
            hours > 0 -> "~${hours}h left"
            else -> "~${mins}m left"
        }
    }
}

data class TodayGoalSummary(
    val epochDay: Long = 0L,
    val evaluation: DailyGoalEvaluation = DailyGoalEvaluation(
        pagesRead = 0,
        pagesTarget = 15,
        minutesRead = 0,
        minutesTarget = 20,
        mode = DailyGoalMode.EITHER,
        isGoalMet = false,
        progressFraction = 0f
    ),
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val freezesUsedThisWeek: Int = 0,
    val freezeLimitPerWeek: Int = 1,
    val isFreezeActiveToday: Boolean = false,
    val booksFinishedThisYear: Int = 0,
    val yearlyBooksTarget: Int = 12,
    val pagesPerHour: Float = 20f
)

data class TrackerAchievement(
    val id: String,
    val unlockedAt: Long,
    val progress: Int = 0
)

object TrackerCalculators {
    fun evaluateDailyGoal(
        log: DailyReadingLog?,
        pagesTarget: Int,
        minutesTarget: Int,
        mode: DailyGoalMode,
        extraTodayMs: Long = 0L
    ): DailyGoalEvaluation {
        val safePagesTarget = pagesTarget.coerceAtLeast(1)
        val safeMinutesTarget = minutesTarget.coerceAtLeast(1)
        val pagesRead = log?.effectivePagesRead ?: 0
        val baseMs = log?.effectiveTotalMs ?: 0L
        val effectiveMs = maxOf(baseMs, extraTodayMs)
        val minutesRead = (effectiveMs / 60_000L).toInt().coerceAtLeast(0)

        val pagesFrac = (pagesRead.toFloat() / safePagesTarget.toFloat()).coerceIn(0f, 1f)
        val minsFrac = (minutesRead.toFloat() / safeMinutesTarget.toFloat()).coerceIn(0f, 1f)

        val pagesMet = pagesRead >= safePagesTarget
        val minsMet = minutesRead >= safeMinutesTarget

        val isMet = when (mode) {
            DailyGoalMode.PAGES_ONLY -> pagesMet
            DailyGoalMode.TIME_ONLY -> minsMet
            DailyGoalMode.EITHER -> pagesMet || minsMet
            DailyGoalMode.BOTH -> pagesMet && minsMet
        }

        val progress = when (mode) {
            DailyGoalMode.PAGES_ONLY -> pagesFrac
            DailyGoalMode.TIME_ONLY -> minsFrac
            DailyGoalMode.EITHER -> maxOf(pagesFrac, minsFrac)
            DailyGoalMode.BOTH -> (pagesFrac + minsFrac) / 2f
        }.coerceIn(0f, 1f)

        return DailyGoalEvaluation(
            pagesRead = pagesRead,
            pagesTarget = safePagesTarget,
            minutesRead = minutesRead,
            minutesTarget = safeMinutesTarget,
            mode = mode,
            isGoalMet = isMet,
            progressFraction = progress
        )
    }

    fun computeEta(
        pageCount: Int,
        lastReadPage: Int,
        status: ReadingStatus?,
        pagesPerHour: Float
    ): BookEtaInfo? {
        if (pageCount <= 0) return null
        if (status == ReadingStatus.FINISHED) return null
        if (lastReadPage >= pageCount - 1) return null
        val safeSpeed = pagesPerHour.coerceIn(4f, 120f)
        val current1Indexed = (lastReadPage + 1).coerceIn(1, pageCount)
        val remainingPages = (pageCount - current1Indexed).coerceAtLeast(0)
        if (remainingPages == 0) return null
        val minutesLeft = ((remainingPages / safeSpeed) * 60f).roundToInt().coerceAtLeast(1)
        return BookEtaInfo(
            estimatedMinutesLeft = minutesLeft,
            pagesPerHour = safeSpeed
        )
    }
}
