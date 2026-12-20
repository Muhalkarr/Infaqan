package com.example.core.grounding

import android.content.Context
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Immutable
data class QuizAttemptRecord(
    val id: String,
    val timestampMillis: Long,
    val correct: Int,
    val total: Int,
    val dateKey: String
) {
    val percent: Int get() = if (total > 0) (correct * 100) / total else 0
}

@Immutable
data class CategoryMasteryItem(
    val categoryLabel: String,
    val correct: Int,
    val total: Int
) {
    val ratio: Float get() = if (total > 0) (correct.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    val percent: Int get() = if (total > 0) (correct * 100) / total else 0
}

@Immutable
data class FiqhQuizProgressState(
    val attempts: List<QuizAttemptRecord> = emptyList(),
    val bestPercent: Int = 0,
    val totalAnswered: Int = 0,
    val totalCorrect: Int = 0,
    val dailyStreakDays: Int = 0,
    val lastStudyDateKey: String = "",
    val categoryCorrect: Map<String, Int> = emptyMap(),
    val categoryTotal: Map<String, Int> = emptyMap(),
    val missedQuestionIds: List<String> = emptyList()
) {
    val averagePercent: Int
        get() = if (totalAnswered > 0) (totalCorrect * 100) / totalAnswered else 0

    fun categoryMasteryList(): List<CategoryMasteryItem> {
        return categoryTotal.entries
            .filter { it.value > 0 }
            .map { (category, total) ->
                CategoryMasteryItem(
                    categoryLabel = category,
                    correct = categoryCorrect[category] ?: 0,
                    total = total
                )
            }
            .sortedByDescending { it.total }
    }
}

/**
 * Penyimpanan progres kuis Fiqih & Muamalah:
 * - Riwayat sesi kuis terbaru
 * - Skor terbaik & akurasi kumulatif
 * - Streak belajar harian (hari beruntun)
 * - Tingkat penguasaan per kategori dalil
 */
object FiqhQuizProgressStore {
    private const val PREFS_NAME = "amanah_fiqh_quiz_progress"
    private const val KEY_PROGRESS = "quiz_progress_json"
    private const val MAX_ATTEMPTS = 25

    fun formatDateKey(timestampMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(timestampMillis))
    }

    fun computeDailyStreak(
        previousStreak: Int,
        lastStudyDateKey: String,
        currentDateKey: String
    ): Int {
        if (lastStudyDateKey.isBlank()) return 1
        if (lastStudyDateKey == currentDateKey) return previousStreak.coerceAtLeast(1)

        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val prevDate = sdf.parse(lastStudyDateKey) ?: return 1
            val currDate = sdf.parse(currentDateKey) ?: return 1
            val calPrev = Calendar.getInstance().apply {
                time = prevDate
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val expectedNextKey = sdf.format(calPrev.time)
            if (expectedNextKey == formatDateKey(currDate.time)) {
                previousStreak.coerceAtLeast(1) + 1
            } else {
                1
            }
        } catch (_: Exception) {
            1
        }
    }

    fun applyQuizResult(
        current: FiqhQuizProgressState,
        questions: List<FiqhQuizQuestion>,
        selectedAnswers: Map<String, Int>,
        nowMillis: Long = System.currentTimeMillis()
    ): FiqhQuizProgressState {
        if (questions.isEmpty()) return current
        val (correctCount, totalCount) = FiqhQuizEngine.evaluateScore(selectedAnswers, questions)
        val dateKey = formatDateKey(nowMillis)
        val pct = if (totalCount > 0) (correctCount * 100) / totalCount else 0

        val updatedCorrectMap = current.categoryCorrect.toMutableMap()
        val updatedTotalMap = current.categoryTotal.toMutableMap()
        val updatedMissed = current.missedQuestionIds.toMutableList()
        questions.forEach { q ->
            val cat = q.categoryLabel.trim().ifBlank { "Umum" }
            updatedTotalMap[cat] = (updatedTotalMap[cat] ?: 0) + 1
            if (selectedAnswers[q.id] == q.correctIndex) {
                updatedCorrectMap[cat] = (updatedCorrectMap[cat] ?: 0) + 1
                updatedMissed.removeAll { it == q.id }
            } else if (q.id !in updatedMissed) {
                updatedMissed.add(q.id)
            }
        }

        val attempt = QuizAttemptRecord(
            id = "quiz_${nowMillis}",
            timestampMillis = nowMillis,
            correct = correctCount,
            total = totalCount,
            dateKey = dateKey
        )
        val nextAttempts = (listOf(attempt) + current.attempts).take(MAX_ATTEMPTS)
        val nextStreak = computeDailyStreak(current.dailyStreakDays, current.lastStudyDateKey, dateKey)

        return FiqhQuizProgressState(
            attempts = nextAttempts,
            bestPercent = maxOf(current.bestPercent, pct),
            totalAnswered = current.totalAnswered + totalCount,
            totalCorrect = current.totalCorrect + correctCount,
            dailyStreakDays = nextStreak,
            lastStudyDateKey = dateKey,
            categoryCorrect = updatedCorrectMap,
            categoryTotal = updatedTotalMap,
            missedQuestionIds = updatedMissed.takeLast(50)
        )
    }

    fun toJson(state: FiqhQuizProgressState): String {
        val attemptsArr = JSONArray()
        state.attempts.forEach { a ->
            attemptsArr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("timestampMillis", a.timestampMillis)
                    put("correct", a.correct)
                    put("total", a.total)
                    put("dateKey", a.dateKey)
                }
            )
        }
        val catCorrectObj = JSONObject()
        state.categoryCorrect.forEach { (k, v) -> catCorrectObj.put(k, v) }
        val catTotalObj = JSONObject()
        state.categoryTotal.forEach { (k, v) -> catTotalObj.put(k, v) }

        val missedArr = JSONArray().apply {
            state.missedQuestionIds.forEach { put(it) }
        }

        return JSONObject().apply {
            put("attempts", attemptsArr)
            put("bestPercent", state.bestPercent)
            put("totalAnswered", state.totalAnswered)
            put("totalCorrect", state.totalCorrect)
            put("dailyStreakDays", state.dailyStreakDays)
            put("lastStudyDateKey", state.lastStudyDateKey)
            put("categoryCorrect", catCorrectObj)
            put("categoryTotal", catTotalObj)
            put("missedQuestionIds", missedArr)
        }.toString()
    }

    fun fromJson(raw: String?): FiqhQuizProgressState {
        if (raw.isNullOrBlank()) return FiqhQuizProgressState()
        return try {
            val obj = JSONObject(raw)
            val attemptsArr = obj.optJSONArray("attempts") ?: JSONArray()
            val attempts = buildList {
                for (i in 0 until attemptsArr.length()) {
                    val item = attemptsArr.optJSONObject(i) ?: continue
                    add(
                        QuizAttemptRecord(
                            id = item.optString("id", "quiz_$i"),
                            timestampMillis = item.optLong("timestampMillis", 0L),
                            correct = item.optInt("correct", 0),
                            total = item.optInt("total", 0),
                            dateKey = item.optString("dateKey", "")
                        )
                    )
                }
            }
            val catCorrectObj = obj.optJSONObject("categoryCorrect") ?: JSONObject()
            val catCorrect = buildMap {
                val keys = catCorrectObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, catCorrectObj.optInt(k, 0))
                }
            }
            val catTotalObj = obj.optJSONObject("categoryTotal") ?: JSONObject()
            val catTotal = buildMap {
                val keys = catTotalObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, catTotalObj.optInt(k, 0))
                }
            }
            val missedArr = obj.optJSONArray("missedQuestionIds") ?: JSONArray()
            val missedIds = buildList {
                for (i in 0 until missedArr.length()) {
                    val qid = missedArr.optString(i, "")
                    if (qid.isNotBlank()) add(qid)
                }
            }
            FiqhQuizProgressState(
                attempts = attempts,
                bestPercent = obj.optInt("bestPercent", 0),
                totalAnswered = obj.optInt("totalAnswered", 0),
                totalCorrect = obj.optInt("totalCorrect", 0),
                dailyStreakDays = obj.optInt("dailyStreakDays", 0),
                lastStudyDateKey = obj.optString("lastStudyDateKey", ""),
                categoryCorrect = catCorrect,
                categoryTotal = catTotal,
                missedQuestionIds = missedIds
            )
        } catch (_: Exception) {
            FiqhQuizProgressState()
        }
    }

    fun getReviewQuestions(state: FiqhQuizProgressState): List<FiqhQuizQuestion> {
        return FiqhQuizEngine.getQuestionsByIds(state.missedQuestionIds)
    }

    fun loadProgress(context: Context): FiqhQuizProgressState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return fromJson(prefs.getString(KEY_PROGRESS, null))
    }

    fun recordQuizResult(
        context: Context,
        questions: List<FiqhQuizQuestion>,
        selectedAnswers: Map<String, Int>,
        nowMillis: Long = System.currentTimeMillis()
    ): FiqhQuizProgressState {
        val next = applyQuizResult(loadProgress(context), questions, selectedAnswers, nowMillis)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PROGRESS, toJson(next))
            .apply()
        return next
    }
}
