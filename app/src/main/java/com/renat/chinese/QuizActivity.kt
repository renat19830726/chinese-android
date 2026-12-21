package com.renat.chinese

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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

class QuizActivity : AppCompatActivity() {

    private data class Question(val word: Word, val options: List<Word>)

    private lateinit var lessonTitle: String
    private var lessonId = 1

    private val questions = ArrayList<Question>()
    private var index = 0
    private var correctCount = 0
    private var answered = false
    private val optionButtons = ArrayList<Button>()

    private lateinit var root: LinearLayout
    private lateinit var progressText: TextView
    private lateinit var progressBar: View
    private lateinit var translationView: TextView
    private lateinit var optionsContainer: LinearLayout

    private val handler = Handler(Looper.getMainLooper())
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
        if (lesson == null || !ProgressStore.isUnlocked(lessonId)) {
            finish()
            return
        }
        lessonTitle = "Тест · Урок $lessonId"

        buildQuestions(lesson.words)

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

        val hintButton = Ui.outlineButton(this, "Подсказка")
        hintButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        hintButton.setOnClickListener { questions.getOrNull(index)?.let { speak(it.word.zh) } }
        headerRow.addView(hintButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)).apply { rightMargin = dp(8) })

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
            background = Ui.surfaceCard(this@QuizActivity)
            setPadding(dp(20), dp(24), dp(20), dp(24))
        }

        translationView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            setTextColor(Ui.TEXT_MAIN)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        card.addView(translationView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val hintView = TextView(this).apply {
            text = "Выбери правильный иероглиф"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Ui.TEXT_DIM)
            gravity = Gravity.CENTER
        }
        card.addView(hintView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })

        optionsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        card.addView(optionsContainer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(18) })

        root.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(12) })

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

        showQuestion()
    }

    private fun buildQuestions(words: List<Word>) {
        val shuffledWords = ArrayList(words)
        java.util.Collections.shuffle(shuffledWords)
        for (word in shuffledWords) {
            val pool = ArrayList(Curriculum.allWords.filter { it.key != word.key })
            java.util.Collections.shuffle(pool)
            val options = ArrayList<Word>()
            options.add(word)
            for (candidate in pool) {
                if (options.size >= 4) break
                if (options.none { it.translation == candidate.translation }) options.add(candidate)
            }
            java.util.Collections.shuffle(options)
            questions.add(Question(word, options))
        }
    }

    private fun showQuestion() {
        answered = false
        val question = questions.getOrNull(index)
        if (question == null) {
            showResult()
            return
        }

        translationView.text = question.word.translation
        progressText.text = "${index + 1} / ${questions.size}"
        replaceProgressBar(index * 100 / questions.size)

        optionsContainer.removeAllViews()
        optionButtons.clear()
        for (option in question.options) {
            val button = Button(this).apply {
                text = option.zh
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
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
            optionsContainer.addView(
                button,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(8) }
            )
        }
    }

    private fun onAnswer(chosen: Word, button: Button) {
        if (answered) return
        answered = true
        val question = questions[index]
        val correct = chosen.key == question.word.key

        for (child in optionButtons) {
            child.isClickable = false
        }

        if (correct) {
            correctCount++
            button.background = tintedButtonBackground(Ui.GREEN)
        } else {
            button.background = tintedButtonBackground(Color.parseColor("#FF6B6B"))
            val correctIndex = question.options.indexOfFirst { it.key == question.word.key }
            if (correctIndex in optionButtons.indices) {
                optionButtons[correctIndex].background = tintedButtonBackground(Ui.GREEN)
            }
        }

        handler.postDelayed({
            index++
            showQuestion()
        }, 900)
    }

    private fun tintedButtonBackground(color: Int): android.graphics.drawable.Drawable {
        return GradientDrawable().apply {
            colors = intArrayOf(Color.parseColor("#2B1C24"), Color.parseColor("#2B1C24"))
            cornerRadius = dp(12).toFloat()
            setStroke(dp(2), color)
        }
    }

    private fun showResult() {
        val total = questions.size
        val percent = if (total > 0) correctCount * 100 / total else 0
        ProgressStore.recordBestScore(lessonId, percent, correctCount, total)

        var unlockedNow = false
        if (percent >= 75) {
            unlockedNow = ProgressStore.unlockNext(lessonId)
        }

        root.removeAllViews()
        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val scoreView = TextView(this).apply {
            text = Ui.formatPercent(percent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 44f)
            setTextColor(if (percent >= 75) Ui.GREEN else Color.parseColor("#FF6B6B"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        center.addView(scoreView)

        val messageView = TextView(this).apply {
            text = when {
                percent >= 75 && unlockedNow -> "Отлично! Урок ${lessonId + 1} открыт"
                percent >= 75 -> "Отлично! Результат засчитан"
                else -> "Нужно 75%, чтобы открыть следующий урок. Попробуй ещё раз!"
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
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "quiz")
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
        handler.removeCallbacksAndMessages(null)
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    private fun dp(value: Int): Int = Ui.dp(this, value)
}