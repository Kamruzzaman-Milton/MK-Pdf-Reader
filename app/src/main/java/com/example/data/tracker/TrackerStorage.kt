package com.example.data.tracker

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets

/**
 * Atomic JSON file persistence for Book & Reading Tracker data under `filesDir/tracker/`.
 * Follows the same AtomicFile + org.json pattern as LibraryStorage and PdfDirectoryStorage
 * so tracker history is immune to Room destructive migrations.
 */
object TrackerStorage {
    private const val TAG = "TrackerStorage"
    private const val TRACKER_DIR_NAME = "tracker"
    private const val BOOKS_FILE = "tracker_books.json"
    private const val NOTES_FILE = "tracker_notes.json"
    private const val DAILY_LOGS_FILE = "tracker_daily_logs.json"
    private const val ACHIEVEMENTS_FILE = "tracker_achievements.json"

    private val lock = Any()

    fun getTrackerDir(context: Context): File {
        val dir = File(context.filesDir, TRACKER_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun booksFile(context: Context): File = File(getTrackerDir(context), BOOKS_FILE)
    private fun notesFile(context: Context): File = File(getTrackerDir(context), NOTES_FILE)
    private fun dailyLogsFile(context: Context): File = File(getTrackerDir(context), DAILY_LOGS_FILE)
    private fun achievementsFile(context: Context): File = File(getTrackerDir(context), ACHIEVEMENTS_FILE)

    fun loadBooks(context: Context): Map<String, BookTrackerEntry> {
        synchronized(lock) {
            val file = booksFile(context)
            val text = readAtomicTextOrNull(file) ?: return emptyMap()
            return parseBooksJson(text)
        }
    }

    fun parseBooksJson(text: String): Map<String, BookTrackerEntry> {
        return try {
            val trimmed = text.trim()
            if (!trimmed.startsWith("[")) return emptyMap()
            val arr = JSONArray(trimmed)
            val map = LinkedHashMap<String, BookTrackerEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val docKey = obj.optString("docKey")
                val uriString = obj.optString("uriString")
                if (docKey.isBlank() || uriString.isBlank()) continue
                val status = parseEnum(obj.optString("status"), ReadingStatus.NONE)
                val readPagesArr = obj.optJSONArray("readPageIndices")
                val readPageIndices = LinkedHashSet<Int>()
                if (readPagesArr != null) {
                    for (j in 0 until readPagesArr.length()) {
                        val idx = readPagesArr.optInt(j, -1)
                        if (idx >= 0) readPageIndices.add(idx)
                    }
                }
                val uniquePagesRead = maxOf(obj.optInt("uniquePagesRead", 0), readPageIndices.size)
                val startedAt = if (obj.has("startedAt") && !obj.isNull("startedAt")) {
                    obj.optLong("startedAt", 0L).takeIf { it > 0L }
                } else null
                val finishedAt = if (obj.has("finishedAt") && !obj.isNull("finishedAt")) {
                    obj.optLong("finishedAt", 0L).takeIf { it > 0L }
                } else null

                map[docKey] = BookTrackerEntry(
                    docKey = docKey,
                    uriString = uriString,
                    fileName = obj.optString("fileName", "Document.pdf").ifBlank { "Document.pdf" },
                    pageCount = obj.optInt("pageCount", 0).coerceAtLeast(0),
                    status = status,
                    rating = obj.optDouble("rating", 0.0).toFloat().coerceIn(0f, 5f),
                    reviewComment = obj.optString("reviewComment", ""),
                    startedAt = startedAt,
                    finishedAt = finishedAt,
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                    uniquePagesRead = uniquePagesRead,
                    readPageIndices = readPageIndices
                )
            }
            map
        } catch (e: Exception) {
            Log.w(TAG, "parseBooksJson failed, returning empty: ${e.message}")
            emptyMap()
        }
    }

    fun saveBooks(context: Context, books: Map<String, BookTrackerEntry>) {
        synchronized(lock) {
            val arr = JSONArray()
            for (entry in books.values) {
                val pagesArr = JSONArray()
                for (p in entry.readPageIndices) {
                    pagesArr.put(p)
                }
                val obj = JSONObject().apply {
                    put("docKey", entry.docKey)
                    put("uriString", entry.uriString)
                    put("fileName", entry.fileName)
                    put("pageCount", entry.pageCount)
                    put("status", entry.status.name)
                    put("rating", entry.rating.toDouble())
                    put("reviewComment", entry.reviewComment)
                    if (entry.startedAt != null) put("startedAt", entry.startedAt) else put("startedAt", JSONObject.NULL)
                    if (entry.finishedAt != null) put("finishedAt", entry.finishedAt) else put("finishedAt", JSONObject.NULL)
                    put("updatedAt", entry.updatedAt)
                    put("uniquePagesRead", maxOf(entry.uniquePagesRead, entry.readPageIndices.size))
                    put("readPageIndices", pagesArr)
                }
                arr.put(obj)
            }
            writeAtomicText(booksFile(context), arr.toString())
        }
    }

    fun loadNotes(context: Context): List<BookNote> {
        synchronized(lock) {
            val file = notesFile(context)
            val text = readAtomicTextOrNull(file) ?: return emptyList()
            return parseNotesJson(text)
        }
    }

    fun parseNotesJson(text: String): List<BookNote> {
        return try {
            val trimmed = text.trim()
            if (!trimmed.startsWith("[")) return emptyList()
            val arr = JSONArray(trimmed)
            val list = ArrayList<BookNote>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val docKey = obj.optString("docKey")
                val content = obj.optString("content")
                if (id.isBlank() || docKey.isBlank()) continue
                val pageIndex = if (obj.has("pageIndex") && !obj.isNull("pageIndex")) {
                    obj.optInt("pageIndex", -1).takeIf { it >= 0 }
                } else null
                list.add(
                    BookNote(
                        id = id,
                        docKey = docKey,
                        fileName = obj.optString("fileName", "Document.pdf").ifBlank { "Document.pdf" },
                        pageIndex = pageIndex,
                        noteType = parseEnum(obj.optString("noteType"), BookNoteType.NOTE),
                        title = obj.optString("title", ""),
                        content = content,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (e: Exception) {
            Log.w(TAG, "parseNotesJson failed, returning empty: ${e.message}")
            emptyList()
        }
    }

    fun saveNotes(context: Context, notes: List<BookNote>) {
        synchronized(lock) {
            val arr = JSONArray()
            for (note in notes) {
                val obj = JSONObject().apply {
                    put("id", note.id)
                    put("docKey", note.docKey)
                    put("fileName", note.fileName)
                    if (note.pageIndex != null) put("pageIndex", note.pageIndex) else put("pageIndex", JSONObject.NULL)
                    put("noteType", note.noteType.name)
                    put("title", note.title)
                    put("content", note.content)
                    put("createdAt", note.createdAt)
                    put("updatedAt", note.updatedAt)
                }
                arr.put(obj)
            }
            writeAtomicText(notesFile(context), arr.toString())
        }
    }

    fun loadDailyLogs(context: Context): Map<Long, DailyReadingLog> {
        synchronized(lock) {
            val file = dailyLogsFile(context)
            val text = readAtomicTextOrNull(file) ?: return emptyMap()
            return parseDailyLogsJson(text)
        }
    }

    fun parseDailyLogsJson(text: String): Map<Long, DailyReadingLog> {
        return try {
            val trimmed = text.trim()
            if (!trimmed.startsWith("[")) return emptyMap()
            val arr = JSONArray(trimmed)
            val map = LinkedHashMap<Long, DailyReadingLog>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (!obj.has("epochDay")) continue
                val epochDay = obj.optLong("epochDay", Long.MIN_VALUE)
                if (epochDay == Long.MIN_VALUE) continue

                val uniqueKeysArr = obj.optJSONArray("uniquePageKeys")
                val uniquePageKeys = LinkedHashSet<String>()
                if (uniqueKeysArr != null) {
                    for (j in 0 until uniqueKeysArr.length()) {
                        val k = uniqueKeysArr.optString(j)
                        if (k.isNotBlank()) uniquePageKeys.add(k)
                    }
                }

                val perBookPagesObj = obj.optJSONObject("perBookPages")
                val perBookPages = LinkedHashMap<String, Int>()
                if (perBookPagesObj != null) {
                    val keys = perBookPagesObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        perBookPages[k] = perBookPagesObj.optInt(k, 0).coerceAtLeast(0)
                    }
                }

                val perBookMsObj = obj.optJSONObject("perBookMs")
                val perBookMs = LinkedHashMap<String, Long>()
                if (perBookMsObj != null) {
                    val keys = perBookMsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        perBookMs[k] = perBookMsObj.optLong(k, 0L).coerceAtLeast(0L)
                    }
                }

                val pagesReadCount = maxOf(obj.optInt("pagesReadCount", 0), uniquePageKeys.size)
                map[epochDay] = DailyReadingLog(
                    epochDay = epochDay,
                    totalMs = obj.optLong("totalMs", 0L).coerceAtLeast(0L),
                    pagesReadCount = pagesReadCount,
                    uniquePageKeys = uniquePageKeys,
                    perBookPages = perBookPages,
                    perBookMs = perBookMs,
                    manualPagesAdjustment = obj.optInt("manualPagesAdjustment", 0),
                    manualMinutesAdjustment = obj.optInt("manualMinutesAdjustment", 0),
                    freezeUsed = obj.optBoolean("freezeUsed", false)
                )
            }
            map
        } catch (e: Exception) {
            Log.w(TAG, "parseDailyLogsJson failed, returning empty: ${e.message}")
            emptyMap()
        }
    }

    fun saveDailyLogs(context: Context, logs: Map<Long, DailyReadingLog>) {
        synchronized(lock) {
            val arr = JSONArray()
            for (log in logs.values.sortedBy { it.epochDay }) {
                val keysArr = JSONArray()
                for (k in log.uniquePageKeys) {
                    keysArr.put(k)
                }
                val perBookPagesObj = JSONObject()
                for ((k, v) in log.perBookPages) {
                    perBookPagesObj.put(k, v)
                }
                val perBookMsObj = JSONObject()
                for ((k, v) in log.perBookMs) {
                    perBookMsObj.put(k, v)
                }
                val obj = JSONObject().apply {
                    put("epochDay", log.epochDay)
                    put("totalMs", log.totalMs)
                    put("pagesReadCount", maxOf(log.pagesReadCount, log.uniquePageKeys.size))
                    put("uniquePageKeys", keysArr)
                    put("perBookPages", perBookPagesObj)
                    put("perBookMs", perBookMsObj)
                    put("manualPagesAdjustment", log.manualPagesAdjustment)
                    put("manualMinutesAdjustment", log.manualMinutesAdjustment)
                    put("freezeUsed", log.freezeUsed)
                }
                arr.put(obj)
            }
            writeAtomicText(dailyLogsFile(context), arr.toString())
        }
    }

    fun loadAchievements(context: Context): List<TrackerAchievement> {
        synchronized(lock) {
            val file = achievementsFile(context)
            val text = readAtomicTextOrNull(file) ?: return emptyList()
            return parseAchievementsJson(text)
        }
    }

    fun parseAchievementsJson(text: String): List<TrackerAchievement> {
        return try {
            val trimmed = text.trim()
            if (!trimmed.startsWith("[")) return emptyList()
            val arr = JSONArray(trimmed)
            val list = ArrayList<TrackerAchievement>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                if (id.isBlank()) continue
                list.add(
                    TrackerAchievement(
                        id = id,
                        unlockedAt = obj.optLong("unlockedAt", 0L),
                        progress = obj.optInt("progress", 0)
                    )
                )
            }
            list
        } catch (e: Exception) {
            Log.w(TAG, "parseAchievementsJson failed, returning empty: ${e.message}")
            emptyList()
        }
    }

    fun saveAchievements(context: Context, achievements: List<TrackerAchievement>) {
        synchronized(lock) {
            val arr = JSONArray()
            for (item in achievements) {
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("unlockedAt", item.unlockedAt)
                    put("progress", item.progress)
                }
                arr.put(obj)
            }
            writeAtomicText(achievementsFile(context), arr.toString())
        }
    }

    fun clearAll(context: Context) {
        synchronized(lock) {
            listOf(
                booksFile(context),
                notesFile(context),
                dailyLogsFile(context),
                achievementsFile(context)
            ).forEach { file ->
                try {
                    if (file.exists()) file.delete()
                } catch (e: Exception) {
                    Log.w(TAG, "Failed deleting ${file.name}: ${e.message}")
                }
            }
        }
    }

    private fun readAtomicTextOrNull(file: File): String? {
        if (!file.exists() || file.length() == 0L) return null
        return try {
            val bytes = AtomicFile(file).readFully()
            String(bytes, StandardCharsets.UTF_8).trim().takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            Log.w(TAG, "readAtomicTextOrNull(${file.name}) failed: ${e.message}")
            null
        }
    }

    private fun writeAtomicText(file: File, content: String) {
        val atomicFile = AtomicFile(file)
        var fos: FileOutputStream? = null
        try {
            fos = atomicFile.startWrite()
            fos.write(content.toByteArray(StandardCharsets.UTF_8))
            fos.flush()
            atomicFile.finishWrite(fos)
        } catch (e: Exception) {
            if (fos != null) {
                atomicFile.failWrite(fos)
            }
            Log.e(TAG, "writeAtomicText(${file.name}) failed: ${e.message}", e)
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(name: String?, default: T): T {
        if (name.isNullOrBlank()) return default
        return try {
            java.lang.Enum.valueOf(T::class.java, name)
        } catch (_: Exception) {
            default
        }
    }
}
