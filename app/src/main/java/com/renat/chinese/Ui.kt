package com.renat.chinese

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.widget.Button

object Ui {

    val BG_TOP = Color.parseColor("#241318")
    val BG_BOTTOM = Color.parseColor("#120A0E")
    val CARD_SURFACE = Color.parseColor("#2B1C24")
    val CARD_STROKE = Color.parseColor("#4A3038")
    val GOLD = Color.parseColor("#FFD9A0")
    val TEXT_MAIN = Color.WHITE
    val TEXT_DIM = Color.parseColor("#B9A6AE")
    val RED_TOP = Color.parseColor("#E63946")
    val RED_BOTTOM = Color.parseColor("#A61B12")
    val GREEN = Color.parseColor("#6BCB77")
    val BLUE = Color.parseColor("#4D96FF")
    val AMBER = Color.parseColor("#FFB020")

    private val TONE_COLORS = intArrayOf(
        Color.parseColor("#FF6B6B"),
        Color.parseColor("#FFD93D"),
        Color.parseColor("#6BCB77"),
        Color.parseColor("#4D96FF")
    )

    private val TONE_MAP: Map<String, Int> = mapOf(
        "\u0101" to 1, "\u00E1" to 2, "\u01CE" to 3, "\u00E0" to 4,
        "\u0113" to 1, "\u00E9" to 2, "\u011B" to 3, "\u00E8" to 4,
        "\u012B" to 1, "\u00ED" to 2, "\u01D0" to 3, "\u00EC" to 4,
        "\u014D" to 1, "\u00F3" to 2, "\u01D2" to 3, "\u00F2" to 4,
        "\u016B" to 1, "\u00FA" to 2, "\u01D4" to 3, "\u00F9" to 4,
        "\u01D6" to 1, "\u01D8" to 2, "\u01DA" to 3, "\u01DC" to 4
    )

    fun dp(context: Context, value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), context.resources.displayMetrics
    ).toInt()

    fun sp(context: Context, value: Float): Float = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP, value, context.resources.displayMetrics
    )

    fun toneColored(text: String): SpannableString {
        val span = SpannableString(text)
        for (index in text.indices) {
            val tone = TONE_MAP[text[index].toString()] ?: continue
            span.setSpan(
                ForegroundColorSpan(TONE_COLORS[tone - 1]),
                index, index + 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        return span
    }

    fun formatInterval(days: Double): String {
        if (days <= 0.0) return "сегодня"
        val rounded = Math.round(days).toInt()
        return when {
            rounded <= 1 -> "1 день"
            rounded < 5 -> "$rounded дня"
            else -> "$rounded дней"
        }
    }

    fun formatPercent(percent: Int): String = "$percent%"

    fun primaryButton(context: Context, text: String): Button {
        return Button(context).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            isAllCaps = false
            stateListAnimator = null
            setTextColor(Color.WHITE)
            background = RippleDrawable(
                ColorStateList.valueOf(0x33FFFFFF),
                GradientDrawable().apply {
                    orientation = GradientDrawable.Orientation.TOP_BOTTOM
                    colors = intArrayOf(Ui.RED_TOP, Ui.RED_BOTTOM)
                    cornerRadius = dp(context, 14).toFloat()
                },
                null
            )
        }
    }

    fun outlineButton(context: Context, text: String): Button {
        return Button(context).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            isAllCaps = false
            stateListAnimator = null
            setTextColor(Ui.GOLD)
            background = RippleDrawable(
                ColorStateList.valueOf(0x22FFD9A0),
                GradientDrawable().apply {
                    colors = intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT)
                    cornerRadius = dp(context, 14).toFloat()
                    setStroke(dp(context, 1), Ui.CARD_STROKE)
                },
                null
            )
        }
    }

    fun surfaceCard(context: Context): GradientDrawable {
        return GradientDrawable().apply {
            colors = intArrayOf(Ui.CARD_SURFACE, Ui.CARD_SURFACE)
            cornerRadius = dp(context, 16).toFloat()
            setStroke(dp(context, 1), Ui.CARD_STROKE)
        }
    }

    fun progressBar(context: Context, percent: Int): android.view.View {
        val safePercent = percent.coerceIn(0, 100)
        val track = android.widget.LinearLayout(context)
        track.orientation = android.widget.LinearLayout.HORIZONTAL
        track.background = GradientDrawable().apply {
            colors = intArrayOf(Color.parseColor("#3A2A30"), Color.parseColor("#3A2A30"))
            cornerRadius = dp(context, 4).toFloat()
        }
        if (safePercent > 0) {
            val fill = android.view.View(context).apply {
                background = GradientDrawable().apply {
                    colors = intArrayOf(Ui.GOLD, Ui.AMBER)
                    cornerRadius = dp(context, 4).toFloat()
                }
            }
            track.addView(
                fill,
                android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.MATCH_PARENT, safePercent.toFloat())
            )
        }
        if (safePercent < 100) {
            val spacer = android.view.View(context)
            track.addView(
                spacer,
                android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.MATCH_PARENT, (100 - safePercent).toFloat())
            )
        }
        return track
    }
}