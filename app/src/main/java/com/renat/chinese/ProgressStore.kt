package com.renat.chinese

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CardState(
    val ease: Double = 2.5,
    val intervalDays: Double = 0.0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val dueAt: Long = 0L
)

object ProgressStore {

    const val RATING_AGAIN = 0
    const val RATING_HARD = 1
    const val RATING_GOOD = 2
    const val RATING_EASY = 3

    private const val FILE_NAME = "progress.json"
    private const val LEARNED_INTERVAL_DAYS = 7.0

    private lateinit var file: File
    private val cards = HashMap<String, CardState>()
    private val unlockedLessons = sortedSetOf(1)
    private val bestScores = HashMap<Int, Int>()
    private val quizResults = HashMap<Int, IntArray>()
    private var streakCurrent = 0
    private var streakBest = 0
    private var lastStudyDay: String? = null

    fun init(context: Context) {
        if (::file.isInitialized) return
        file = File(context.filesDir, FILE_NAME)
        load()
    }

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun yesterday(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun load() {
        try {
            if (!file.exists()) return
            val root = JSONObject(file.readText())
            val cardsObj = root.optJSONObject("cards") ?: JSONObject()
            for (key in cardsObj.keys()) {
                val o = cardsObj.getJSONObject(key)
                cards[key] = CardState(
                    ease = o.optDouble("ease", 2.5),
                    intervalDays = o.optDouble("intervalDays", 0.0),
                    reps = o.optInt("reps", 0),
                    lapses = o.optInt("lapses", 0),
                    dueAt = o.optLong("dueAt", 0L)
                )
            }
            val unlockedArr = root.optJSONArray("unlockedLessons")
            if (unlockedArr != null) {
                for (i in 0 until unlockedArr.length()) {
                    unlockedLessons.add(unlockedArr.getInt(i))
                }
            } else {
                unlockedLessons.clear()
                unlockedLessons.add(1)
            }
            val scoresObj = root.optJSONObject("bestScores") ?: JSONObject()
            for (key in scoresObj.keys()) {
                bestScores[key.toInt()] = scoresObj.getInt(key)
            }
            val quizObj = root.optJSONObject("quizResults") ?: JSONObject()
            for (key in quizObj.keys()) {
                val arr = quizObj.optJSONArray(key)
                if (arr != null && arr.length() >= 2) {
                    quizResults[key.toInt()] = intArrayOf(arr.getInt(0), arr.getInt(1))
                }
            }
            streakCurrent = root.optInt("streakCurrent", 0)
            streakBest = root.optInt("streakBest", 0)
            lastStudyDay = if (root.isNull("lastStudyDay")) null else root.optString("lastStudyDay", null)
        } catch (_: Exception) {
        }
    }

    fun save() {
        try {
            val root = JSONObject()
            val cardsObj = JSONObject()
            for ((key, s) in cards) {
                cardsObj.put(
                    key,
                    JSONObject()
                        .put("ease", s.ease)
                        .put("intervalDays", s.intervalDays)
                        .put("reps", s.reps)
                        .put("lapses", s.lapses)
                        .put("dueAt", s.dueAt)
                )
            }
            root.put("cards", cardsObj)
            val unlockedArr = org.json.JSONArray()
            for (id in unlockedLessons) unlockedArr.put(id)
            root.put("unlockedLessons", unlockedArr)
            val scoresObj = JSONObject()
            for ((id, score) in bestScores) scoresObj.put(id.toString(), score)
            root.put("bestScores", scoresObj)
            val quizObj = JSONObject()
            for ((id, res) in quizResults) {
                quizObj.put(
                    id.toString(),
                    org.json.JSONArray().apply { put(res[0]); put(res[1]) }
                )
            }
            root.put("quizResults", quizObj)
            root.put("streakCurrent", streakCurrent)
            root.put("streakBest", streakBest)
            root.put("lastStudyDay", lastStudyDay ?: JSONObject.NULL)
            val tmp = File(file.parentFile, FILE_NAME + ".tmp")
            tmp.writeText(root.toString())
            if (file.exists()) file.delete()
            tmp.renameTo(file)
        } catch (_: Exception) {
        }
    }

    fun cardState(key: String): CardState? = cards[key]

    fun isLearned(key: String): Boolean {
        val s = cards[key] ?: return false
        return s.intervalDays >= LEARNED_INTERVAL_DAYS
    }

    fun learnedCount(): Int = cards.values.count { it.intervalDays >= LEARNED_INTERVAL_DAYS }

    fun dueCount(lessonId: Int?): Int {
        val now = System.currentTimeMillis()
        var count = 0
        for (word in Curriculum.allWords) {
            if (lessonId != null && word.key !in wordsOfLessonKeys(lessonId)) continue
            if (!unlockedLessons.contains(lessonIdOf(word))) continue
            val s = cards[word.key]
            if (s == null || s.dueAt <= now) count++
        }
        return count
    }

    private fun wordsOfLessonKeys(lessonId: Int): Set<String> =
        Curriculum.wordsOfLesson(lessonId).map { it.key }.toSet()

    private val wordToLesson: Map<String, Int> by lazy {
        val map = HashMap<String, Int>()
        for (lesson in Curriculum.lessons) {
            for (word in lesson.words) map[word.key] = lesson.id
        }
        map
    }

    private fun lessonIdOf(word: Word): Int? = wordToLesson[word.key]

    fun dueWords(lessonId: Int?, limit: Int): List<Word> {
        val now = System.currentTimeMillis()
        val result = ArrayList<Word>()
        for (word in Curriculum.allWords) {
            if (result.size >= limit) break
            val lid = lessonIdOf(word) ?: continue
            if (!unlockedLessons.contains(lid)) continue
            if (lessonId != null && lid != lessonId) continue
            val s = cards[word.key]
            if (s == null || s.dueAt <= now) result.add(word)
        }
        return result
    }

    fun nextIntervalPreview(key: String, rating: Int): Double {
        val s = cards[key] ?: CardState()
        return when (rating) {
            RATING_AGAIN -> 0.0
            RATING_HARD -> if (s.reps == 0) 1.0 else maxOf(1.0, s.intervalDays * 1.2)
            RATING_GOOD -> when {
                s.reps == 0 -> 1.0
                s.reps == 1 -> 3.0
                else -> Math.round(s.intervalDays * s.ease).toDouble()
            }
            RATING_EASY -> when {
                s.reps == 0 -> 2.0
                s.reps == 1 -> 4.0
                else -> Math.round(s.intervalDays * s.ease * 1.25).toDouble()
            }
            else -> 0.0
        }
    }

    fun review(key: String, rating: Int) {
        val now = System.currentTimeMillis()
        val s = cards[key] ?: CardState()
        val updated = when (rating) {
            RATING_AGAIN -> s.copy(
                ease = maxOf(1.3, s.ease - 0.2),
                reps = 0,
                lapses = s.lapses + 1,
                intervalDays = 0.0,
                dueAt = now
            )
            else -> {
                val iv = nextIntervalPreview(key, rating)
                val easeDelta = when (rating) {
                    RATING_HARD -> -0.15
                    RATING_EASY -> 0.15
                    else -> 0.0
                }
                s.copy(
                    ease = minOf(3.0, maxOf(1.3, s.ease + easeDelta)),
                    reps = s.reps + 1,
                    intervalDays = iv,
                    dueAt = now + (iv * 86400000.0).toLong()
                )
            }
        }
        cards[key] = updated
        touchStreak()
        save()
    }

    private fun touchStreak() {
        val today = today()
        when (lastStudyDay) {
            null -> streakCurrent = 1
            today -> {}
            yesterday() -> streakCurrent += 1
            else -> streakCurrent = 1
        }
        lastStudyDay = today
        if (streakCurrent > streakBest) streakBest = streakCurrent
    }

    fun streakDays(): Int {
        val day = lastStudyDay ?: return 0
        if (day == today() || day == yesterday()) return streakCurrent
        return 0
    }

    fun bestStreak(): Int = streakBest

    fun isUnlocked(lessonId: Int): Boolean = unlockedLessons.contains(lessonId)

    fun unlockNext(lessonId: Int): Boolean {
        val next = lessonId + 1
        if (next > Curriculum.lessons.size) return false
        if (unlockedLessons.add(next)) {
            save()
            return true
        }
        return false
    }

    fun bestScore(lessonId: Int): Int = bestScores[lessonId] ?: 0

    fun quizScore(lessonId: Int): IntArray? = quizResults[lessonId]

    fun recordBestScore(lessonId: Int, percent: Int, correct: Int = 0, total: Int = 0) {
        val current = bestScores[lessonId] ?: 0
        if (percent > current) {
            bestScores[lessonId] = percent
            if (total > 0) quizResults[lessonId] = intArrayOf(correct, total)
            save()
        }
    }

    fun lessonLearnedCount(lessonId: Int): Int =
        Curriculum.wordsOfLesson(lessonId).count { isLearned(it.key) }

    fun totalCards(): Int = Curriculum.allWords.size

    fun resetAll() {
        cards.clear()
        unlockedLessons.clear()
        unlockedLessons.add(1)
        bestScores.clear()
        quizResults.clear()
        streakCurrent = 0
        streakBest = 0
        lastStudyDay = null
        save()
    }
}