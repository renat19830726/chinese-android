package com.renat.chinese

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class PhraseActivity : AppCompatActivity() {

    private data class Task(val phrase: Phrase, val options: List<Char>)

    private var lessonId = 1
    private lateinit var lessonTitle: String

    private val tasks = ArrayList<Task>()
    private var index = 0
    private var correctCount = 0
    private var answered = false
    private val optionButtons = ArrayList<Button>()

    private lateinit var root: LinearLayout
    private lateinit var progressText: TextView
    private lateinit var progressBar: View
    private lateinit var sentenceView: TextView
    private lateinit var optionsRow: LinearLayout
    private lateinit var feedbackBlock: LinearLayout
    private lateinit var verdictView: TextView
    private lateinit var pinyinView: TextView
    private lateinit var translationView: TextView
    private lateinit var nextButton: Button

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsFailed = false
    private var ttsHintShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProgressStore.init(this)

        window.statusBarColor = Ui.BG_BOTTOM
        window.navigationBarColor = Ui.BG_BOTTOM

        lessonId = intent.getIntExtra(MainActivity.EXTRA_LESSON_ID, 1)
        val lesson = Curriculum.lessonById(lessonId)
        if (lesson == null || lesson.phrases.isEmpty() || !ProgressStore.isUnlocked(lessonId)) {
            finish()
            return
        }
        lessonTitle = "Фразы · Урок $lessonId"

        tasks.addAll(buildTasks(lesson))

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.TL_BR
                colors = intArrayOf(Ui.BG_TOP, Ui.BG_BOTTOM)
            }
            setPadding(dp(16), dp(24), dp(16), dp(16))
        }

        val headerRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val titleView = TextView(this).apply {
            text = lessonTitle
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(Ui.TEXT_MAIN)
            typeface = Typeface.DEFAULT_BOLD
        }
        headerRow.addView(titleView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        progressText = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(Ui.GOLD)
            gravity = Gravity.CENTER_VERTICAL
        }
        headerRow.addView(progressText, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(headerRow)

        progressBar = Ui.progressBar(this, 0)
        root.addView(progressBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)).apply { topMargin = dp(10) })

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = Ui.surfaceCard(this@PhraseActivity)
            setPadding(dp(20), dp(24), dp(20), dp(24))
        }

        sentenceView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
            setTextColor(Ui.TEXT_MAIN)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        card.addView(sentenceView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val hintView = TextView(this).apply {
            text = "Выбери недостающий иероглиф"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Ui.TEXT_DIM)
            gravity = Gravity.CENTER
        }
        card.addView(hintView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })

        optionsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        card.addView(optionsRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(18) })

        feedbackBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            visibility = View.GONE
        }

        verdictView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        feedbackBlock.addView(verdictView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        pinyinView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTextColor(Ui.TEXT_MAIN)
            gravity = Gravity.CENTER
        }
        feedbackBlock.addView(pinyinView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })

        translationView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(Ui.TEXT_DIM)
            gravity = Gravity.CENTER
        }
        feedbackBlock.addView(translationView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) })

        card.addView(feedbackBlock, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) })

        root.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(12) })

        nextButton = Ui.primaryButton(this, "Дальше")
        nextButton.visibility = View.GONE
        nextButton.setOnClickListener {
            index++
            showTask()
        }
        root.addView(nextButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(12) })

        setContentView(root)

        tts = TextToSpeech(this) { status ->
            val engine = tts
            if (status == TextToSpeech.SUCCESS && engine != null) {
                var result = engine.setLanguage(java.util.Locale.CHINA)
                if (result < 0) {
                    result = engine.setLanguage(java.util.Locale.CHINESE)
                }
                if (result >= 0) {
                    ttsReady = true
                } else {
                    ttsFailed = true
                    showTtsHint()
                }
            } else {
                ttsFailed = true
                showTtsHint()
            }
        }

        showTask()
    }

    private fun buildTasks(lesson: Lesson): List<Task> {
        val lessonChars = LinkedHashSet<Char>()
        for (word in lesson.words) {
            for (ch in word.zh) lessonChars.add(ch)
        }
        val allChars = LinkedHashSet<Char>()
        for (word in Curriculum.allWords) {
            for (ch in word.zh) allChars.add(ch)
        }

        return lesson.phrases.map { phrase ->
            val forbidden = HashSet<Char>()
            forbidden.add(phrase.answerChar)
            for (ch in phrase.before) forbidden.add(ch)
            for (ch in phrase.after) forbidden.add(ch)

            val pool = ArrayList<Char>()
            for (ch in lessonChars) {
                if (!forbidden.contains(ch)) pool.add(ch)
            }
            if (pool.size < 3) {
                for (ch in allChars) {
                    if (pool.size >= 3) break
                    if (!forbidden.contains(ch) && !pool.contains(ch)) pool.add(ch)
                }
            }
            java.util.Collections.shuffle(pool)

            val options = ArrayList<Char>()
            options.add(phrase.answerChar)
            for (ch in pool.take(3)) {
                if (!options.contains(ch)) options.add(ch)
            }
            java.util.Collections.shuffle(options)
            Task(phrase, options)
        }
    }

    private fun showTask() {
        answered = false
        val task = tasks.getOrNull(index)
        if (task == null) {
            showResult()
            return
        }

        sentenceView.text = task.phrase.before + "▢" + task.phrase.after
        sentenceView.setTextColor(Ui.TEXT_MAIN)
        progressText.text = "${index + 1} / ${tasks.size}"
        replaceProgressBar(index * 100 / tasks.size)

        feedbackBlock.visibility = View.GONE
        nextButton.visibility = View.GONE

        optionsRow.removeAllViews()
        optionButtons.clear()
        for (option in task.options) {
            val button = Button(this).apply {
                text = option.toString()
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
                isAllCaps = false
                stateListAnimator = null
                setTextColor(Ui.TEXT_MAIN)
                background = android.graphics.drawable.RippleDrawable(
                    android.content.res.ColorStateList.valueOf(0x22FFFFFF),
                    GradientDrawable().apply {
                        colors = intArrayOf(Ui.CARD_SURFACE, Ui.CARD_SURFACE)
                        cornerRadius = dp(12).toFloat()
                        setStroke(dp(1), Ui.CARD_STROKE)
                    },
                    null
                )
                setOnClickListener { onAnswer(option, this) }
            }
            optionButtons.add(button)
            optionsRow.addView(
                button,
                LinearLayout.LayoutParams(0, dp(56), 1f).apply { leftMargin = dp(4); rightMargin = dp(4) }
            )
        }
    }

    private fun onAnswer(chosen: Char, button: Button) {
        if (answered) return
        answered = true
        val task = tasks[index]
        val correct = chosen == task.phrase.answerChar

        for (child in optionButtons) {
            child.isClickable = false
        }

        if (correct) {
            correctCount++
            button.background = tintedButtonBackground(Ui.GREEN)
        } else {
            button.background = tintedButtonBackground(Color.parseColor("#FF6B6B"))
            val correctIndex = task.options.indexOf(task.phrase.answerChar)
            if (correctIndex in optionButtons.indices) {
                optionButtons[correctIndex].background = tintedButtonBackground(Ui.GREEN)
            }
        }

        sentenceView.text = task.phrase.fullZh
        sentenceView.setTextColor(if (correct) Ui.GREEN else Color.parseColor("#FF6B6B"))

        verdictView.text = if (correct) "Верно!" else "Неверно"
        verdictView.setTextColor(if (correct) Ui.GREEN else Color.parseColor("#FF6B6B"))
        pinyinView.text = Ui.toneColored(task.phrase.pinyin)
        translationView.text = task.phrase.translation
        feedbackBlock.visibility = View.VISIBLE

        nextButton.visibility = View.VISIBLE

        speak(task.phrase.fullZh)
    }

    private fun tintedButtonBackground(color: Int): android.graphics.drawable.Drawable {
        return GradientDrawable().apply {
            colors = intArrayOf(Color.parseColor("#2B1C24"), Color.parseColor("#2B1C24"))
            cornerRadius = dp(12).toFloat()
            setStroke(dp(2), color)
        }
    }

    private fun showResult() {
        val total = tasks.size
        val allCorrect = total > 0 && correctCount == total

        root.removeAllViews()
        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val scoreView = TextView(this).apply {
            text = "$correctCount / $total"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 44f)
            setTextColor(if (allCorrect) Ui.GREEN else Ui.GOLD)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        center.addView(scoreView)

        val messageView = TextView(this).apply {
            text = when {
                allCorrect -> "Отлично! Все фразы верно!"
                correctCount * 4 >= total * 3 -> "Хороший результат!"
                else -> "Попробуй ещё раз!"
            }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(Ui.TEXT_DIM)
            gravity = Gravity.CENTER
        }
        center.addView(messageView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })

        val againButton = Ui.primaryButton(this, "Пройти ещё раз")
        againButton.setOnClickListener { recreate() }
        center.addView(againButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(24) })

        val finishButton = Ui.outlineButton(this, "Завершить")
        finishButton.setOnClickListener { finish() }
        center.addView(finishButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(10) })

        root.addView(center, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun replaceProgressBar(percent: Int) {
        val parent = progressBar.parent as? LinearLayout ?: return
        val position = parent.indexOfChild(progressBar)
        parent.removeView(progressBar)
        progressBar = Ui.progressBar(this, percent)
        parent.addView(
            progressBar,
            position,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)).apply { topMargin = dp(10) }
        )
    }

    private fun speak(text: String) {
        if (!ttsReady) {
            if (ttsFailed) showTtsHint()
            return
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "phrase")
    }

    private fun showTtsHint() {
        if (ttsHintShown) return
        ttsHintShown = true
        Toast.makeText(
            this,
            "Китайский голос TTS не найден. Установите китайский язык в настройках синтеза речи",
            Toast.LENGTH_LONG
        ).show()
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    private fun dp(value: Int): Int = Ui.dp(this, value)
}