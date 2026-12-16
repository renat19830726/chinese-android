package com.renat.chinese

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class StatsActivity : AppCompatActivity() {

    private lateinit var content: LinearLayout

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
            setPadding(dp(16), dp(24), dp(16), dp(16))
        }

        val titleView = TextView(this).apply {
            text = "Статистика"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            setTextColor(Ui.GOLD)
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(titleView)

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(12) })

        val resetButton = Ui.outlineButton(this, "Сбросить прогресс")
        resetButton.setTextColor(android.graphics.Color.parseColor("#FF6B6B"))
        resetButton.setOnClickListener { confirmReset() }
        root.addView(resetButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(12) })

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        content.removeAllViews()

        val streakRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        streakRow.addView(buildStatCard("Серия", "${ProgressStore.streakDays()} дн"), statCardParams(true))
        streakRow.addView(buildStatCard("Рекорд", "${ProgressStore.bestStreak()} дн"), statCardParams(false))
        content.addView(streakRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })

        val learned = ProgressStore.learnedCount()
        val total = ProgressStore.totalCards()
        val percent = if (total > 0) learned * 100 / total else 0

        val progressCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.surfaceCard(this@StatsActivity)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        val learnedLabel = TextView(this).apply {
            text = "Выучено: $learned из $total"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(Ui.TEXT_MAIN)
            typeface = Typeface.DEFAULT_BOLD
        }
        progressCard.addView(learnedLabel)

        val barRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        barRow.addView(Ui.progressBar(this@StatsActivity, percent), android.widget.LinearLayout.LayoutParams(0, dp(8), 1f))
        val percentLabel = TextView(this).apply {
            text = Ui.formatPercent(percent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Ui.GOLD)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        barRow.addView(percentLabel, android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(8)).apply { leftMargin = dp(10) })
        progressCard.addView(barRow, android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })

        content.addView(progressCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })

        val unlockedCount = Curriculum.lessons.count { ProgressStore.isUnlocked(it.id) }
        val lessonsLabel = TextView(this).apply {
            text = "Открыто уроков: $unlockedCount из ${Curriculum.lessons.size}"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(Ui.TEXT_DIM)
        }
        content.addView(lessonsLabel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) })

        for (lesson in Curriculum.lessons) {
            val unlocked = ProgressStore.isUnlocked(lesson.id)
            val learnedInLesson = ProgressStore.lessonLearnedCount(lesson.id)
            val best = ProgressStore.bestScore(lesson.id)

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                background = Ui.surfaceCard(this@StatsActivity)
                setPadding(dp(14), dp(10), dp(14), dp(10))
                if (!unlocked) alpha = 0.55f
            }

            val nameView = TextView(this).apply {
                text = "Урок ${lesson.id} · ${lesson.title}"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(Ui.TEXT_MAIN)
            }
            row.addView(nameView, android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            val valueView = TextView(this).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.END
                if (unlocked) {
                    val quiz = ProgressStore.quizScore(lesson.id)
                    text = "$learnedInLesson/${lesson.words.size}" + when {
                        best <= 0 -> ""
                        quiz != null && quiz.size >= 2 -> " · тест ${quiz[0]}/${quiz[1]}"
                        else -> " · тест ${Ui.formatPercent(best)}"
                    }
                    setTextColor(Ui.GOLD)
                } else {
                    text = "закрыт"
                    setTextColor(Ui.TEXT_DIM)
                }
            }
            row.addView(valueView, android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

            content.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        }
    }

    private fun buildStatCard(label: String, value: String): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = Ui.surfaceCard(this@StatsActivity)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        val valueView = TextView(this).apply {
            text = value
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            setTextColor(Ui.GOLD)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        card.addView(valueView)

        val labelView = TextView(this).apply {
            this.text = label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Ui.TEXT_DIM)
            gravity = Gravity.CENTER
        }
        card.addView(labelView, android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) })
        return card
    }

    private fun statCardParams(left: Boolean): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            if (left) rightMargin = dp(8) else leftMargin = dp(8)
        }
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle("Сбросить прогресс?")
            .setMessage("Все выученные слова, серии и открытые уроки будут удалены. Это действие нельзя отменить.")
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сбросить") { _, _ ->
                ProgressStore.resetAll()
                refresh()
            }
            .show()
    }

    private fun dp(value: Int): Int = Ui.dp(this, value)
}