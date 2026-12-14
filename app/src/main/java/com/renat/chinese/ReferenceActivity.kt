package com.renat.chinese

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class ReferenceActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
            text = "Справочник"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            setTextColor(Ui.GOLD)
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(titleView)

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        buildTonesSection(content)
        buildInitialsSection(content)
        buildFinalsSection(content)
        buildNumbersSection(content)
        buildGrammarSection(content)
        buildTipsSection(content)

        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(12) })

        setContentView(root)
    }

    private fun sectionTitle(parent: LinearLayout, text: String) {
        val view = TextView(this).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(Ui.TEXT_MAIN)
            typeface = Typeface.DEFAULT_BOLD
        }
        parent.addView(view, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(18) })
    }

    private fun cardContainer(parent: LinearLayout): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.surfaceCard(this@ReferenceActivity)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        parent.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
        return card
    }

    private fun wordRow(parent: LinearLayout, zh: String, pinyin: String, translation: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val zhView = TextView(this).apply {
            text = zh
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setTextColor(Ui.TEXT_MAIN)
            typeface = Typeface.DEFAULT_BOLD
        }
        row.addView(zhView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val pinyinView = TextView(this).apply {
            text = Ui.toneColored(pinyin)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        }
        row.addView(pinyinView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(10) })

        val translationView = TextView(this).apply {
            text = translation
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Ui.TEXT_DIM)
            gravity = Gravity.END
        }
        row.addView(translationView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(10) })

        parent.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
    }

    private fun tipRow(parent: LinearLayout, message: String) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val dot = TextView(this).apply {
            this.text = "•"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Ui.GOLD)
        }
        row.addView(dot, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val textView = TextView(this).apply {
            this.text = message
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Ui.TEXT_MAIN)
        }
        row.addView(textView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(8) })

        parent.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
    }

    private fun buildTonesSection(parent: LinearLayout) {
        sectionTitle(parent, "Тоны")
        val card = cardContainer(parent)
        wordRow(card, "妈", "mā", "мама, 1й тон ровно")
        wordRow(card, "麻", "má", "конопля, 2й тон вверх")
        wordRow(card, "马", "mǎ", "лошадь, 3й тон вниз-вверх")
        wordRow(card, "吗", "ma", "частица вопроса, без тона")
    }

    private fun buildInitialsSection(parent: LinearLayout) {
        sectionTitle(parent, "Инициали, которые путают")
        val card = cardContainer(parent)
        tipRow(card, "zh — как «дж» в слове «жук», но с кончиком языка нёба")
        tipRow(card, "ch — как «ч» с придыханием")
        tipRow(card, "sh — как «ш» с придыханием")
        tipRow(card, "x — мягкое «сь»: улыбка и выдох")
        tipRow(card, "q — мягкое «чь»: как «чи» на улыбке")
        tipRow(card, "j — как «джь», среднее между ж и чь")
        tipRow(card, "r — как «ж», но с округлёнными губами")
        tipRow(card, "c — как «ць», без придыхания")
    }

    private fun buildFinalsSection(parent: LinearLayout) {
        sectionTitle(parent, "Финали")
        val card = cardContainer(parent)
        tipRow(card, "-n и -ng: носовые в конце. ан — во рту, аэн — горле")
        tipRow(card, "ü пишется как u после j, q, x, y: ju = чжу́ с ю-губами, qu = цю́")
        tipRow(card, "er — особый финаль «эр», меняет произношение соседних слогов (эрхуа)")
        tipRow(card, "i после z, c, s, zh, ch, sh, r — не «и», а мягкий шипящий звук")
    }

    private fun buildNumbersSection(parent: LinearLayout) {
        sectionTitle(parent, "Числа 0-10")
        val card = cardContainer(parent)
        wordRow(card, "零", "líng", "ноль")
        wordRow(card, "一", "yī", "один")
        wordRow(card, "二", "èr", "два")
        wordRow(card, "三", "sān", "три")
        wordRow(card, "四", "sì", "четыре")
        wordRow(card, "五", "wǔ", "пять")
        wordRow(card, "六", "liù", "шесть")
        wordRow(card, "七", "qī", "семь")
        wordRow(card, "八", "bā", "восемь")
        wordRow(card, "九", "jiǔ", "девять")
        wordRow(card, "十", "shí", "десять")
    }

    private fun buildGrammarSection(parent: LinearLayout) {
        sectionTitle(parent, "Грамматика")
        val card = cardContainer(parent)
        tipRow(card, "Глаголы не спрягаются: я иду = wǒ qù, он идёт = tā qù")
        tipRow(card, "是 — глагол «быть»: wǒ shì xuésheng — я студент")
        tipRow(card, "不 ставится перед глаголом для отрицания: bù qù — не идти")
        tipRow(card, "吗 в конце делает вопрос: nǐ hǎo ma — как дела?")
        tipRow(card, "Порядок слов как в русском: кто + что + где + когда + глагол + объект")
        tipRow(card, "Мерные слова: yí ge rén — один человек, sān ge xuésheng — три студента")
    }

    private fun buildTipsSection(parent: LinearLayout) {
        sectionTitle(parent, "Советы")
        val card = cardContainer(parent)
        tipRow(card, "Занимайся по 10-15 минут каждый день — серия дней мотивирует")
        tipRow(card, "Служай озвучку и повторяй вслух за карточками")
        tipRow(card, "Пройди тест на 75%, чтобы открыть следующий урок")
        tipRow(card, "Не зубри иероглифы изолированно — учи слова в примерах")
    }

    private fun dp(value: Int): Int = Ui.dp(this, value)
}