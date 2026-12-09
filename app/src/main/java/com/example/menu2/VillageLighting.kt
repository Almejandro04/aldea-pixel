package com.example.menu2

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.sin

/** Compact pools of colored light on the plaza stones. */
internal class VillageLighting {
    private val goldPaint = Paint().apply { color = 0xffffc978.toInt(); isAntiAlias = false }
    private val rosePaint = Paint().apply { color = 0xffff91a6.toInt(); isAntiAlias = false }
    private val palePaint = Paint().apply { color = 0xffffe2a8.toInt(); isAntiAlias = false }

    fun ground(canvas: Canvas, t: Float, night: Float, dusk: Float) {
        val nightLevel = smooth01(night)
        val duskLevel = smooth01(dusk)
        val goldLevel = (duskLevel * .68f + nightLevel * .67f).coerceAtMost(1f)
        val roseLevel = (duskLevel * .64f + nightLevel * .28f).coerceAtMost(1f)
        if (goldLevel < .01f && roseLevel < .01f) return
        val pulse = .95f + .05f * sin(t * .53f)
        val flicker = .94f + .06f * sin(t * .62f + 1.7f)
        for (side in 0..1) {
            val x = if (side == 0) 66 else 114
            val level = if (side == 0) pulse else flicker
            for (row in 0..6) {
                val y = 178+row
                val half = 3+row/2
                goldPaint.alpha = ((77-row*8)*goldLevel*level).toInt()
                canvas.drawRect((x-half).toFloat(),y.toFloat(),(x+half).toFloat(),y+1f,goldPaint)
            }
            palePaint.alpha = (138f*goldLevel*level).toInt()
            canvas.drawRect(x-2f,179f,x+2f,180f,palePaint)
        }
        goldPaint.alpha = (75f*goldLevel*pulse).toInt()
        rosePaint.alpha = (85f*roseLevel*flicker).toInt()
        canvas.drawRect(56f,184f,61f,185f,goldPaint)
        canvas.drawRect(70f,188f,73f,189f,rosePaint)
        canvas.drawRect(107f,186f,111f,187f,goldPaint)
        canvas.drawRect(119f,183f,123f,184f,rosePaint)
    }

    private fun smooth01(value: Float): Float {
        val x = value.coerceIn(0f,1f)
        return x*x*(3f-2f*x)
    }
}
