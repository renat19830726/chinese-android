package com.renat.chinese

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

class DrawActivity : AppCompatActivity() {

    private var lessonId = 1

    private val tasks = ArrayList<Word>()
    private var index = 0
    private var correctCount = 0

    private lateinit var root: LinearLayout
    private lateinit var progressText: TextView
    private lateinit var progressBar: View
    private lateinit var translationView: TextView
    private lateinit var hintView: TextView
    private lateinit var drawingView: DrawingView
    private lateinit var charBlock: LinearLayout
    private lateinit var charView: TextView
    private lateinit var pinyinView: TextView
    private lateinit var actionRow: LinearLayout
    private lateinit var doneButton: Button
    private lateinit var ratingRow: LinearLayout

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
        if (lesson == null || !lesson.drawing || lesson.words.isEmpty() || !ProgressStore.isUnlocked(lessonId)) {
            finish()
            return
        }

        tasks.addAll(lesson.words)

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
            text = "Рисование · Урок $lessonId"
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
            background = Ui.surfaceCard(this@DrawActivity)
            setPadding(dp(20), dp(18), dp(20), dp(18))
        }

        translationView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            setTextColor(Ui.TEXT_MAIN)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        card.addView(translationView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        hintView = TextView(this).apply {
            text = "Нарисуй иероглиф пальцем"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Ui.TEXT_DIM)
            gravity = Gravity.CENTER
        }
        card.addView(hintView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) })

        charBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            visibility = View.GONE
        }
        charView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 64f)
            setTextColor(Ui.TEXT_MAIN)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        charBlock.addView(charView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        pinyinView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTextColor(Ui.TEXT_MAIN)
            gravity = Gravity.CENTER
        }
        charBlock.addView(pinyinView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) })
        card.addView(charBlock, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        drawingView = DrawingView(this)
        card.addView(drawingView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(8) })

        root.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(12) })

        actionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val speakButton = Ui.outlineButton(this, "Озвучить")
        speakButton.setOnClickListener { speak(tasks.getOrNull(index)?.zh ?: "") }
        actionRow.addView(speakButton, LinearLayout.LayoutParams(0, dp(48), 1f))
        val clearButton = Ui.outlineButton(this, "Очистить")
        clearButton.setOnClickListener { drawingView.clear() }
        actionRow.addView(clearButton, LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(8) })
        root.addView(actionRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })

        doneButton = Ui.primaryButton(this, "Готово")
        doneButton.setOnClickListener { onDone() }
        root.addView(doneButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(10) })

        ratingRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            visibility = View.GONE
        }
        val yesButton = Ui.primaryButton(this, "Получилось")
        yesButton.setOnClickListener { onRating(true) }
        ratingRow.addView(yesButton, LinearLayout.LayoutParams(0, dp(52), 1f))
        val noButton = Ui.outlineButton(this, "Не получилось")
        noButton.setOnClickListener { onRating(false) }
        ratingRow.addView(noButton, LinearLayout.LayoutParams(0, dp(52), 1f).apply { leftMargin = dp(8) })
        root.addView(ratingRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })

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

    private fun showTask() {
        val word = tasks.getOrNull(index) ?: return

        translationView.text = word.translation
        hintView.text = "Нарисуй иероглиф пальцем"
        progressText.text = "${index + 1} / ${tasks.size}"
        replaceProgressBar(index * 100 / tasks.size)

        charBlock.visibility = View.GONE
        ratingRow.visibility = View.GONE
        actionRow.visibility = View.VISIBLE
        doneButton.visibility = View.VISIBLE

        drawingView.clear()

        speak(word.zh)
    }

    private fun onDone() {
        val word = tasks.getOrNull(index) ?: return

        charView.text = word.zh
        pinyinView.text = Ui.toneColored(word.pinyin)
        hintView.text = "Сравни свой рисунок с иероглифом"
        charBlock.visibility = View.VISIBLE

        actionRow.visibility = View.GONE
        doneButton.visibility = View.GONE
        ratingRow.visibility = View.VISIBLE

        speak(word.zh)
    }

    private fun onRating(success: Boolean) {
        if (success) correctCount++
        index++
        if (index < tasks.size) {
            showTask()
        } else {
            showResult()
        }
    }

    private fun showResult() {
        val total = tasks.size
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
            text = "$correctCount / $total"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 44f)
            setTextColor(if (percent >= 75) Ui.GREEN else Ui.GOLD)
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
        if (text.isEmpty()) return
        if (!ttsReady) {
            if (ttsFailed) showTtsHint()
            return
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "draw")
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