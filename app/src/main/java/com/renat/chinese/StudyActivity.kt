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

class StudyActivity : AppCompatActivity() {

    private val queue = ArrayList<Word>()
    private var index = 0
    private val againCounts = HashMap<String, Int>()

    private lateinit var root: LinearLayout
    private lateinit var titleView: TextView
    private lateinit var progressText: TextView
    private lateinit var progressBar: View
    private lateinit var card: LinearLayout
    private lateinit var hanziView: TextView
    private lateinit var pinyinView: TextView
    private lateinit var hintView: TextView
    private lateinit var answerSection: LinearLayout
    private lateinit var translationView: TextView
    private lateinit var exampleZhView: TextView
    private lateinit var examplePinyinView: TextView
    private lateinit var exampleTranslationView: TextView
    private lateinit var revealButton: Button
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

        val lessonId = intent.getIntExtra(MainActivity.EXTRA_LESSON_ID, MainActivity.LESSON_ALL_DUE)
            .takeIf { it != MainActivity.LESSON_ALL_DUE }

        buildQueue(lessonId)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.TL_BR
                colors = intArrayOf(Ui.BG_TOP, Ui.BG_BOTTOM)
            }
            setPadding(dp(16), dp(24), dp(16), dp(16))
        }

        val headerRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        titleView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(Ui.TEXT_MAIN)
            typeface = Typeface.DEFAULT_BOLD
            text = if (lessonId != null) "Урок $lessonId" else "Повторение всего"
        }
        headerRow.addView(titleView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val speakButton = Ui.outlineButton(this, "Озвучить")
        setTextSizeSmall(speakButton)
        speakButton.setOnClickListener { speakCurrent() }
        val speakParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)).apply { rightMargin = dp(8) }
        headerRow.addView(speakButton, speakParams)

        progressText = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(Ui.GOLD)
            gravity = Gravity.CENTER_VERTICAL
        }
        headerRow.addView(progressText, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)))
        root.addView(headerRow)

        if (lessonId != null) {
            val lesson = Curriculum.lessonById(lessonId)
            if (lesson != null && lesson.grammarNote.isNotEmpty()) {
                val grammarView = TextView(this).apply {
                    text = lesson.grammarNote
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    setTextColor(Ui.TEXT_DIM)
                }
                root.addView(
                    grammarView,
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) }
                )
            }
        }

        progressBar = Ui.progressBar(this, 0)
        root.addView(progressBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)).apply { topMargin = dp(10) })

        card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = Ui.surfaceCard(this@StudyActivity)
            setPadding(dp(20), dp(28), dp(20), dp(24))
            isClickable = true
            setOnClickListener { reveal() }
        }

        hanziView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 52f)
            setTextColor(Ui.TEXT_MAIN)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        card.addView(hanziView)

        pinyinView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            gravity = Gravity.CENTER
        }
        card.addView(pinyinView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })

        hintView = TextView(this).apply {
            text = "Нажми на карточку, чтобы увидеть перевод"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Ui.TEXT_DIM)
            gravity = Gravity.CENTER
        }
        card.addView(hintView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(18) })

        answerSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
        }
        val divider = View(this).apply { setBackgroundColor(Ui.CARD_STROKE) }
        answerSection.addView(divider, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply { topMargin = dp(16); bottomMargin = dp(14) })

        translationView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTextColor(Ui.TEXT_MAIN)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        answerSection.addView(translationView)

        exampleZhView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(Ui.GOLD)
            gravity = Gravity.CENTER
        }
        answerSection.addView(exampleZhView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })

        examplePinyinView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(Ui.TEXT_DIM)
            gravity = Gravity.CENTER
        }
        answerSection.addView(examplePinyinView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) })

        exampleTranslationView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Ui.TEXT_DIM)
            gravity = Gravity.CENTER
        }
        answerSection.addView(exampleTranslationView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) })

        card.addView(answerSection, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        root.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(12) })

        revealButton = Ui.primaryButton(this, "Показать ответ")
        revealButton.setOnClickListener { reveal() }
        root.addView(revealButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(12) })

        ratingRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            visibility = View.GONE
        }
        addRatingCell(ratingRow, "Снова", ProgressStore.RATING_AGAIN, Color.parseColor("#FF6B6B"))
        addRatingCell(ratingRow, "Трудно", ProgressStore.RATING_HARD, Color.parseColor("#FFD93D"))
        addRatingCell(ratingRow, "Хорошо", ProgressStore.RATING_GOOD, Ui.GREEN)
        addRatingCell(ratingRow, "Легко", ProgressStore.RATING_EASY, Ui.BLUE)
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
                    speakCurrent()
                } else {
                    ttsFailed = true
                    showTtsHint()
                }
            } else {
                ttsFailed = true
                showTtsHint()
            }
        }

        showCurrent()
    }

    private fun buildQueue(lessonId: Int?) {
        val due = ProgressStore.dueWords(lessonId, 50)
        if (due.isNotEmpty()) {
            queue.addAll(due)
            return
        }
        val fallback = if (lessonId != null) Curriculum.wordsOfLesson(lessonId) else Curriculum.allWords
        queue.addAll(fallback.take(50))
    }

    private fun addRatingCell(parent: LinearLayout, label: String, rating: Int, color: Int) {
        val button = Button(this).apply {
            text = "$label\nсегодня"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            isAllCaps = false
            stateListAnimator = null
            setTextColor(color)
            background = android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x22FFFFFF),
                GradientDrawable().apply {
                    colors = intArrayOf(Ui.CARD_SURFACE, Ui.CARD_SURFACE)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), color)
                },
                null
            )
            isClickable = true
            setOnClickListener { onRating(rating) }
        }
        parent.addView(
            button,
            LinearLayout.LayoutParams(0, dp(56), 1f).apply {
                if (parent.childCount > 0) leftMargin = dp(8)
            }
        )
    }

    override fun onResume() {
        super.onResume()
        refreshRatings()
    }

    private fun currentWord(): Word? = queue.getOrNull(index)

    private fun showCurrent() {
        val word = currentWord()
        if (word == null) {
            showCompletion()
            return
        }
        hanziView.text = Ui.toneColored(word.zh)
        pinyinView.text = Ui.toneColored(word.pinyin)
        translationView.text = word.translation
        exampleZhView.text = word.exampleZh
        examplePinyinView.text = word.examplePinyin
        exampleTranslationView.text = word.exampleTranslation

        hintView.visibility = View.VISIBLE
        answerSection.visibility = View.GONE
        revealButton.visibility = View.VISIBLE
        ratingRow.visibility = View.GONE

        progressText.text = "${index + 1} / ${queue.size}"
        val percent = if (queue.isEmpty()) 0 else index * 100 / queue.size
        replaceProgressBar(percent)

        speakCurrent()
    }

    private fun reveal() {
        hintView.visibility = View.GONE
        answerSection.visibility = View.VISIBLE
        revealButton.visibility = View.GONE
        ratingRow.visibility = View.VISIBLE
        refreshRatings()
    }

    private fun refreshRatings() {
        val word = currentWord() ?: return
        val labels = listOf("Снова", "Трудно", "Хорошо", "Легко")
        val ratings = listOf(ProgressStore.RATING_AGAIN, ProgressStore.RATING_HARD, ProgressStore.RATING_GOOD, ProgressStore.RATING_EASY)
        for (i in ratings.indices) {
            val preview = ProgressStore.nextIntervalPreview(word.key, ratings[i])
            val child = ratingRow.getChildAt(i) as? Button ?: continue
            child.text = labels[i] + "\n" + Ui.formatInterval(preview)
        }
    }

    private fun onRating(rating: Int) {
        val word = currentWord() ?: return
        ProgressStore.review(word.key, rating)
        if (rating == ProgressStore.RATING_AGAIN) {
            val count = againCounts[word.key] ?: 0
            if (count < 3) {
                queue.add(word)
                againCounts[word.key] = count + 1
            }
        }
        index++
        showCurrent()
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

    private fun speakCurrent() {
        val word = currentWord() ?: return
        if (!ttsReady) {
            if (ttsFailed) showTtsHint()
            return
        }
        tts?.speak(word.zh, TextToSpeech.QUEUE_FLUSH, null, "chinese")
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

    private fun showCompletion() {
        root.removeAllViews()
        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        val doneText = TextView(this).apply {
            text = "Сессия завершена!"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            setTextColor(Ui.GOLD)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        center.addView(doneText)

        val subText = TextView(this).apply {
            text = "Серия: ${ProgressStore.streakDays()} дн · выучено всего: ${ProgressStore.learnedCount()}"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(Ui.TEXT_DIM)
            gravity = Gravity.CENTER
        }
        center.addView(subText, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })

        val doneButton = Ui.primaryButton(this, "Вернуться")
        doneButton.setOnClickListener { finish() }
        center.addView(doneButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(20) })

        root.addView(center, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun setTextSizeSmall(button: Button) {
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    private fun dp(value: Int): Int = Ui.dp(this, value)
}