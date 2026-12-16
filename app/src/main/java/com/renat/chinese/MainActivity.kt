package com.renat.chinese

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_LESSON_ID = "lesson_id"
        const val LESSON_ALL_DUE = -1
    }

    private lateinit var streakText: TextView
    private lateinit var studyButton: Button
    private lateinit var lessonsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProgressStore.init(this)

        window.statusBarColor = Ui.BG_BOTTOM
        window.navigationBarColor = Ui.BG_BOTTOM

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.TL_BR
                colors = intArrayOf(Ui.BG_TOP, Ui.BG_BOTTOM)
            }
            setPadding(dp(16), dp(28), dp(16), dp(16))
        }

        val title = TextView(this).apply {
            text = "Chinese 中文"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
            setTextColor(Ui.GOLD)
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(title)

        val subtitle = TextView(this).apply {
            text = "Китайский язык с нуля"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Ui.TEXT_DIM)
            setPadding(0, dp(2), 0, dp(14))
        }
        root.addView(subtitle)

        streakText = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Ui.TEXT_DIM)
            setPadding(0, 0, 0, dp(12))
        }
        root.addView(streakText)

        studyButton = Ui.primaryButton(this, "Учить")
        studyButton.setOnClickListener { openStudy(LESSON_ALL_DUE) }
        root.addView(
            studyButton,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply {
                bottomMargin = dp(14)
            }
        )

        val scroll = ScrollView(this).apply {
            isFillViewport = true
        }
        lessonsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(
            lessonsContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        val bottomRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val refButton = Ui.outlineButton(this, "Справочник")
        refButton.setOnClickListener { startActivity(Intent(this, ReferenceActivity::class.java)) }
        bottomRow.addView(
            refButton,
            LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(8) }
        )
        val statsButton = Ui.outlineButton(this, "Статистика")
        statsButton.setOnClickListener { startActivity(Intent(this, StatsActivity::class.java)) }
        bottomRow.addView(
            statsButton,
            LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(8) }
        )
        root.addView(bottomRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val due = ProgressStore.dueCount(null)
        studyButton.text = if (due > 0) "Учить · $due" else "Учить всё"
        streakText.text = "Серия: ${ProgressStore.streakDays()} дн · рекорд: ${ProgressStore.bestStreak()}"

        lessonsContainer.removeAllViews()
        for (lesson in Curriculum.lessons) {
            val card = buildLessonCard(lesson)
            lessonsContainer.addView(
                card,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(10)
                }
            )
        }
    }

    private fun buildLessonCard(lesson: Lesson): View {
        val unlocked = ProgressStore.isUnlocked(lesson.id)
        val total = lesson.words.size
        val learned = ProgressStore.lessonLearnedCount(lesson.id)
        val best = ProgressStore.bestScore(lesson.id)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.surfaceCard(this@MainActivity)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            if (!unlocked) alpha = 0.55f
        }

        val topRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val titleView = TextView(this).apply {
            text = "Урок ${lesson.id} · ${lesson.title}"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(Ui.TEXT_MAIN)
            typeface = Typeface.DEFAULT_BOLD
        }
        topRow.addView(titleView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val rightLabel = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.END
            if (unlocked) {
                val quiz = ProgressStore.quizScore(lesson.id)
                text = "$learned/$total" + when {
                    best <= 0 -> ""
                    quiz != null && quiz.size >= 2 -> " · тест ${quiz[0]}/${quiz[1]}"
                    else -> " · тест ${Ui.formatPercent(best)}"
                }
                setTextColor(Ui.GOLD)
            } else {
                text = "Закрыто"
                setTextColor(Ui.TEXT_DIM)
            }
        }
        topRow.addView(rightLabel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(topRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        if (unlocked) {
            val percent = if (total > 0) learned * 100 / total else 0
            val bar = Ui.progressBar(this, percent)
            card.addView(
                bar,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6)).apply {
                    topMargin = dp(8)
                }
            )

            val quiz = ProgressStore.quizScore(lesson.id)
            val testNote = when {
                best <= 0 -> "тест ещё не пройден"
                quiz != null && quiz.size >= 2 -> "лучший результат теста ${quiz[0]}/${quiz[1]}"
                else -> "лучший результат теста ${Ui.formatPercent(best)}"
            }
            val noteView = TextView(this).apply {
                text = "$learned из $total слов выучено повторением · $testNote"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(Ui.TEXT_DIM)
            }
            card.addView(
                noteView,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(6)
                }
            )

            val buttonRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val studyBtn = Ui.primaryButton(this, "Учить")
            setTextSizeSmall(studyBtn)
            studyBtn.setOnClickListener { openStudy(lesson.id) }
            buttonRow.addView(
                studyBtn,
                LinearLayout.LayoutParams(0, dp(44), 1f).apply { rightMargin = dp(8); topMargin = dp(10) }
            )
            val quizBtn = Ui.outlineButton(this, "Тест")
            setTextSizeSmall(quizBtn)
            quizBtn.setOnClickListener { openQuiz(lesson.id) }
            buttonRow.addView(
                quizBtn,
                LinearLayout.LayoutParams(0, dp(44), 1f).apply { leftMargin = dp(8); topMargin = dp(10) }
            )
            if (lesson.phrases.isNotEmpty()) {
                val phrasesBtn = Ui.outlineButton(this, "Фразы")
                setTextSizeSmall(phrasesBtn)
                phrasesBtn.setOnClickListener { openPhrases(lesson.id) }
                buttonRow.addView(
                    phrasesBtn,
                    LinearLayout.LayoutParams(0, dp(44), 1f).apply { leftMargin = dp(8); topMargin = dp(10) }
                )
            }
            if (lesson.drawing) {
                val drawBtn = Ui.outlineButton(this, "Рисование")
                setTextSizeSmall(drawBtn)
                drawBtn.setOnClickListener { openDraw(lesson.id) }
                buttonRow.addView(
                    drawBtn,
                    LinearLayout.LayoutParams(0, dp(44), 1f).apply { leftMargin = dp(8); topMargin = dp(10) }
                )
            }
            card.addView(buttonRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        } else {
            val lockNote = TextView(this).apply {
                text = "Пройди тест предыдущего урока на 75%, чтобы открыть"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(Ui.TEXT_DIM)
            }
            card.addView(
                lockNote,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(8)
                }
            )
        }

        return card
    }

    private fun setTextSizeSmall(button: Button) {
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
    }

    private fun openStudy(lessonId: Int) {
        val intent = Intent(this, StudyActivity::class.java)
        intent.putExtra(EXTRA_LESSON_ID, lessonId)
        startActivity(intent)
    }

    private fun openQuiz(lessonId: Int) {
        val intent = Intent(this, QuizActivity::class.java)
        intent.putExtra(EXTRA_LESSON_ID, lessonId)
        startActivity(intent)
    }

    private fun openPhrases(lessonId: Int) {
        val intent = Intent(this, PhraseActivity::class.java)
        intent.putExtra(EXTRA_LESSON_ID, lessonId)
        startActivity(intent)
    }

    private fun openDraw(lessonId: Int) {
        val intent = Intent(this, DrawActivity::class.java)
        intent.putExtra(EXTRA_LESSON_ID, lessonId)
        startActivity(intent)
    }

    private fun dp(value: Int): Int = Ui.dp(this, value)
}