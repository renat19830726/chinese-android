package com.renat.chinese

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View

class DrawingView(context: Context) : View(context) {

    private val paths = ArrayList<Path>()
    private var currentPath: Path? = null

    private val density = resources.displayMetrics.density

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 5f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x33FFFFFF
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
        pathEffect = DashPathEffect(floatArrayOf(8f * density, 6f * density), 0f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val side = (minOf(width, height) * 0.92f).toInt()
        if (side <= 0) return
        val left = (width - side) / 2f
        val top = (height - side) / 2f
        val right = left + side
        val bottom = top + side

        canvas.drawRect(left, top, right, bottom, guidePaint)
        canvas.drawLine(left, top, right, bottom, guidePaint)
        canvas.drawLine(right, top, left, bottom, guidePaint)
        canvas.drawLine((left + right) / 2f, top, (left + right) / 2f, bottom, guidePaint)
        canvas.drawLine(left, (top + bottom) / 2f, right, (top + bottom) / 2f, guidePaint)

        for (path in paths) {
            canvas.drawPath(path, strokePaint)
        }
        currentPath?.let { canvas.drawPath(it, strokePaint) }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                currentPath = Path().apply { moveTo(event.x, event.y) }
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                currentPath?.lineTo(event.x, event.y)
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                currentPath?.let { paths.add(it) }
                currentPath = null
            }
        }
        return true
    }

    fun clear() {
        paths.clear()
        currentPath = null
        invalidate()
    }
}