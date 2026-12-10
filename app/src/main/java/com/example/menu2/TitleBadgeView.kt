package com.example.menu2

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

/** Small pixel-art celestial emblem next to the app title; pauses with the scene. */
class TitleBadgeView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val paint = Paint().apply { isAntiAlias = false }
    private var step = 0
    private val tick = Runnable {
        if (!paused && isShown && hasWindowFocus()) {
            step = (step + 1) and 7
            invalidate()
        }
    }

    var period = Period.MORNING
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    var paused = false
        set(value) {
            if (field == value) return
            field = value
            removeCallbacks(tick)
            invalidate()
        }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        removeCallbacks(tick)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val unit = (minOf(width, height) / 10f).coerceAtLeast(1f)
        val ox = (width - unit * 10f) * 0.5f
        val oy = (height - unit * 10f) * 0.5f
        val glint = step == 1 || step == 2 || step == 5
        when (period) {
            Period.MORNING -> drawSun(canvas, ox, oy, unit, 0xFFFFE5A3.toInt(), 0xFFFFC978.toInt(), glint)
            Period.AFTERNOON -> drawSun(canvas, ox, oy, unit, 0xFFFFB891.toInt(), 0xFFFF7F8D.toInt(), glint)
            Period.NIGHT -> drawMoon(canvas, ox, oy, unit, glint)
        }
        removeCallbacks(tick)
        if (!paused && isShown && hasWindowFocus()) postDelayed(tick, 320L)
    }

    private fun drawSun(c: Canvas, ox: Float, oy: Float, u: Float, core: Int, ray: Int, glint: Boolean) {
        px(c, ox, oy, u, 3, 3, 4, 4, core)
        px(c, ox, oy, u, 4, 4, 2, 2, 0xFFFFF6D6.toInt())
        px(c, ox, oy, u, 4, 1, 2, 1, ray)
        px(c, ox, oy, u, 4, 8, 2, 1, ray)
        px(c, ox, oy, u, 1, 4, 1, 2, ray)
        px(c, ox, oy, u, 8, 4, 1, 2, ray)
        if (glint) {
            px(c, ox, oy, u, 2, 2, 1, 1, core)
            px(c, ox, oy, u, 7, 2, 1, 1, core)
            px(c, ox, oy, u, 2, 7, 1, 1, core)
            px(c, ox, oy, u, 7, 7, 1, 1, core)
        }
    }

    private fun drawMoon(c: Canvas, ox: Float, oy: Float, u: Float, glint: Boolean) {
        val moon = 0xFFFFF2CE.toInt()
        px(c, ox, oy, u, 4, 1, 2, 1, moon)
        px(c, ox, oy, u, 3, 2, 2, 1, moon)
        px(c, ox, oy, u, 2, 3, 2, 3, moon)
        px(c, ox, oy, u, 3, 6, 3, 1, moon)
        px(c, ox, oy, u, 4, 7, 4, 1, moon)
        px(c, ox, oy, u, 5, 8, 2, 1, moon)
        val star = if (glint) 0xFFFFFFFF.toInt() else 0xFF9FBCE8.toInt()
        px(c, ox, oy, u, 7, 2, 1, 1, star)
        if (glint) {
            px(c, ox, oy, u, 6, 2, 3, 1, 0x88C5D5ED.toInt())
            px(c, ox, oy, u, 7, 1, 1, 3, 0x88C5D5ED.toInt())
        }
    }

    private fun px(c: Canvas, ox: Float, oy: Float, u: Float, x: Int, y: Int, w: Int, h: Int, color: Int) {
        paint.color = color
        c.drawRect(ox + x * u, oy + y * u, ox + (x + w) * u, oy + (y + h) * u, paint)
    }
}
