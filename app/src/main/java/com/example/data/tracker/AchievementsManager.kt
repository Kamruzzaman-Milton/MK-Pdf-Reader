package com.example.data.tracker

import com.example.data.settings.AppSettings
import java.util.Calendar

enum class AchievementCategory(val displayName: String) {
    CONSISTENCY("Consistency"),
    VOLUME("Reading Volume"),
    COMPLETION("Completion & Notes")
}

data class AchievementDefinition(
    val id: String,
    val title: String,
    val description: String,
    val category: AchievementCategory,
    val targetProgress: Int,
    val unitLabel: String
)

data class AchievementStatus(
    val definition: AchievementDefinition,
    val unlockedAt: Long?,
    val currentProgress: Int
) {
    val isUnlocked: Boolean get() = unlockedAt != null
    val progressFraction: Float
        get() = if (definition.targetProgress > 0) {
            (currentProgress.toFloat() / definition.targetProgress.toFloat()).coerceIn(0f, 1f)
        } else 1f
}

data class AchievementEvaluationResult(
    val statuses: List<AchievementStatus>,
    val persistedAchievements: List<TrackerAchievement>,
    val newlyUnlocked: List<AchievementDefinition>
)

object AchievementsManager {

    fun definitionsFor(yearlyBooksTarget: Int): List<AchievementDefinition> = listOf(
        AchievementDefinition(
            id = "first_step",
            title = "First Step",
            description = "Meet your daily reading goal for the first time.",
            category = AchievementCategory.CONSISTENCY,
            targetProgress = 1,
            unitLabel = "day"
        ),
        AchievementDefinition(
            id = "streak_3",
            title = "3-Day Spark",
            description = "Maintain a 3-day reading streak.",
            category = AchievementCategory.CONSISTENCY,
            targetProgress = 3,
            unitLabel = "days"
        ),
        AchievementDefinition(
            id = "streak_7",
            title = "7-Day Habit Builder",
            description = "Keep your reading streak alive for 7 days.",
            category = AchievementCategory.CONSISTENCY,
            targetProgress = 7,
            unitLabel = "days"
        ),
        AchievementDefinition(
            id = "streak_30",
            title = "Unstoppable Month",
            description = "Reach an impressive 30-day reading streak.",
            category = AchievementCategory.CONSISTENCY,
            targetProgress = 30,
            unitLabel = "days"
        ),
        AchievementDefinition(
            id = "pages_100",
            title = "Page Turner",
            description = "Read 100 cumulative pages across your library.",
            category = AchievementCategory.VOLUME,
            targetProgress = 100,
            unitLabel = "pages"
        ),
        AchievementDefinition(
            id = "pages_1000",
            title = "Bookworm",
            description = "Read 1,000 cumulative pages across all documents.",
            category = AchievementCategory.VOLUME,
            targetProgress = 1000,
            unitLabel = "pages"
        ),
        AchievementDefinition(
            id = "century_day",
            title = "Century Reader",
            description = "Read 100 or more pages in a single day.",
            category = AchievementCategory.VOLUME,
            targetProgress = 100,
            unitLabel = "pages/day"
        ),
        AchievementDefinition(
            id = "marathon_60",
            title = "Marathon Session",
            description = "Log 60 or more minutes of reading in a single day.",
            category = AchievementCategory.VOLUME,
            targetProgress = 60,
            unitLabel = "min/day"
        ),
        AchievementDefinition(
            id = "first_finish",
            title = "First Finish",
            description = "Finish reading your first PDF book.",
            category = AchievementCategory.COMPLETION,
            targetProgress = 1,
            unitLabel = "book"
        ),
        AchievementDefinition(
            id = "shelf_master",
            title = "Shelf Master",
            description = "Complete 5 PDF books.",
            category = AchievementCategory.COMPLETION,
            targetProgress = 5,
            unitLabel = "books"
        ),
        AchievementDefinition(
            id = "challenge_champ",
            title = "Challenge Champion",
            description = "Reach your yearly book challenge target.",
            category = AchievementCategory.COMPLETION,
            targetProgress = yearlyBooksTarget.coerceAtLeast(1),
            unitLabel = "books"
        ),
        AchievementDefinition(
            id = "thoughtful_critic",
            title = "Thoughtful Critic",
            description = "Rate 5 books with your star rating.",
            category = AchievementCategory.COMPLETION,
            targetProgress = 5,
            unitLabel = "ratings"
        ),
        AchievementDefinition(
            id = "scholar_10",
            title = "Scholar",
            description = "Save 10 notes, quotes, or summaries.",
            category = AchievementCategory.COMPLETION,
            targetProgress = 10,
            unitLabel = "notes"
        )
    )

    fun evaluate(
        logs: Map<Long, DailyReadingLog>,
        books: Map<String, BookTrackerEntry>,
        notes: List<BookNote>,
        settings: AppSettings,
        bestStreak: Int,
        booksFinishedThisYear: Int,
        existingUnlocked: List<TrackerAchievement>,
        nowMs: Long = System.currentTimeMillis()
    ): AchievementEvaluationResult {
        val existingById = existingUnlocked.associateBy { it.id }

        var goalMetDays = 0
        var totalPagesAllTime = 0
        var bestSingleDayPages = 0
        var bestSingleDayMinutes = 0

        for (log in logs.values) {
            val pages = log.effectivePagesRead
            val mins = log.effectiveMinutesRead
            totalPagesAllTime += pages
            if (pages > bestSingleDayPages) bestSingleDayPages = pages
            if (mins > bestSingleDayMinutes) bestSingleDayMinutes = mins

            val eval = TrackerCalculators.evaluateDailyGoal(
                log = log,
                pagesTarget = settings.dailyPagesTarget,
                minutesTarget = settings.dailyMinutesTarget,
                mode = settings.dailyGoalMode
            )
            if (eval.isGoalMet) goalMetDays++
        }

        val finishedBooksTotal = books.values.count { it.status == ReadingStatus.FINISHED }
        val ratedBooksCount = books.values.count { it.rating > 0f }
        val notesCount = notes.size

        val defs = definitionsFor(settings.yearlyBooksTarget)
        val statuses = ArrayList<AchievementStatus>(defs.size)
        val persistedMap = LinkedHashMap<String, TrackerAchievement>()
        val newlyUnlocked = ArrayList<AchievementDefinition>()

        // Preserve any existing unlocked records cleanly
        for ((id, ach) in existingById) {
            if (ach.unlockedAt > 0L) {
                persistedMap[id] = ach
            }
        }

        for (def in defs) {
            val rawProgress = when (def.id) {
                "first_step" -> goalMetDays
                "streak_3", "streak_7", "streak_30" -> bestStreak
                "pages_100", "pages_1000" -> totalPagesAllTime
                "century_day" -> bestSingleDayPages
                "marathon_60" -> bestSingleDayMinutes
                "first_finish", "shelf_master" -> finishedBooksTotal
                "challenge_champ" -> booksFinishedThisYear
                "thoughtful_critic" -> ratedBooksCount
                "scholar_10" -> notesCount
                else -> 0
            }.coerceAtLeast(0)

            val prior = existingById[def.id]?.takeIf { it.unlockedAt > 0L }
            val metNow = rawProgress >= def.targetProgress
            val unlockedAt = prior?.unlockedAt ?: if (metNow) nowMs else null

            if (prior == null && metNow) {
                newlyUnlocked.add(def)
                persistedMap[def.id] = TrackerAchievement(
                    id = def.id,
                    unlockedAt = nowMs,
                    progress = rawProgress
                )
            } else if (prior != null && rawProgress > prior.progress) {
                persistedMap[def.id] = prior.copy(progress = rawProgress)
            }

            statuses.add(
                AchievementStatus(
                    definition = def,
                    unlockedAt = unlockedAt,
                    currentProgress = rawProgress.coerceAtMost(def.targetProgress)
                )
            )
        }

        return AchievementEvaluationResult(
            statuses = statuses,
            persistedAchievements = persistedMap.values.sortedBy { it.unlockedAt },
            newlyUnlocked = newlyUnlocked
        )
    }

    fun isCurrentYear(timestampMs: Long): Boolean {
        if (timestampMs <= 0L) return false
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMs }
        return cal.get(Calendar.YEAR) == Calendar.getInstance().get(Calendar.YEAR)
    }
}
