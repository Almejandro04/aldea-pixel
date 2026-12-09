package com.example.menu2

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Sky overlays at the same integer-pixel resolution as the village. */
internal class SolarSky {
    private val paint = Paint()
    private val matte = Paint()
    private val dawnHalo = RadialGradient(0f, 0f, 58f,
        intArrayOf(0x73ffe5a5, 0x39ffd38c, 0x00ffcf85), floatArrayOf(0f, .49f, 1f), Shader.TileMode.CLAMP)
    private val eclipseHalo = RadialGradient(0f, 0f, 37f,
        intArrayOf(0x00ffad68, 0x00ffad68, 0x96ffb071.toInt(), 0x53fa865e, 0x00f96b61),
        floatArrayOf(0f, .23f, .34f, .52f, 1f), Shader.TileMode.CLAMP)
    private val directionsX = FloatArray(24) { cos(it * PI / 12).toFloat() }
    private val directionsY = FloatArray(24) { sin(it * PI / 12).toFloat() }

    fun sunrise(canvas: Canvas, x: Int, y: Int, level: Float, seconds: Float) {
        // A warm bloom over the clouds, then distinct amber beams and cream highlights.
        halo(canvas, x, y, 58f, dawnHalo, level * .92f, .52f)
        for (i in directionsX.indices) {
            val breath = wave(seconds * 2f - i * .73f)
            val outer = (if (i % 3 == 0) 46f else 31f) + breath * 9f
            val tint = if (i % 3 == 0) 0xffedbe else 0xffce8b
            ray(canvas, x, y, i, 11f, 11f + (outer - 11f) * level, tint,
                (level * (162 + 78 * breath)).toInt(), if (i % 3 == 0) 2 else 1)
            val travel = ((seconds * .62f + i * .137f) % 1f)
            val start = 34f + travel * 25f
            if (i % 2 == 0) ray(canvas, x, y, i, start, start + 4f, 0xfff0bb,
                (level * sin(PI * travel).toFloat() * 230).toInt(), 1)
        }
        ring(canvas, x, y, 10, 2.1f, 0xffe5a8, (level * 173).toInt())
        ring(canvas, x, y, 10, 1f, 0xfff2ce, (level * 235).toInt())
    }

    fun eclipse(canvas: Canvas, x: Int, y: Int, level: Float, seconds: Float) {
        // The returning moon follows the same vertical path; cloud dimming never covers the village.
        val rise = ((level - .04f) / .96f).coerceIn(0f, 1f)
        val moonY = y + (34f * (1f - rise)).roundToInt()
        val corona = ((rise - .47f) / .53f).coerceIn(0f, 1f)
        for (row in 0..102) {
            val shade = 1f - row / 102f
            pixel(canvas, 0, row, 180, 1, 0x392541, (shade * level * 90).toInt())
        }
        if (corona > 0f) {
            halo(canvas, x, y, 37f, eclipseHalo, corona)
            ring(canvas, x, y, 12, 4.1f, 0xf89059, (corona * 136).toInt())
            ring(canvas, x, y, 11, 2.4f, 0xffb075, (corona * 226).toInt())
            for (i in directionsX.indices) {
                val pulse = wave(seconds * 2.25f + i * 1.19f)
                val end = 14f + pulse * (if (i % 4 == 0) 15f else 6f)
                ray(canvas, x, y, i, 11f, end, if (i % 4 == 0) 0xffd59a else 0xffa971, (corona * (97 + 151 * pulse)).toInt(), 1)
            }
        }
        val moonAlpha = (255 * (level * 2.6f).coerceAtMost(1f)).toInt()
        for (dy in -10..10) for (dx in -10..10) {
            if (dx * dx + dy * dy <= 101) {
                val tint = when {
                    dy < -4 -> 0x382842
                    dy > 5 -> 0x251b33
                    else -> 0x2c2239
                }
                pixel(canvas, x + dx, moonY + dy, 1, 1, tint, moonAlpha)
            }
        }
        if (corona > 0f) {
            ring(canvas, x, y, 11, 1f, 0xffeab5, (corona * 250).toInt())
            val jewel = wave(seconds * 1.7f)
            val jx = x + 8
            val jy = y - 8
            val sparkle = (corona * (150 + jewel * 105)).toInt()
            val arm = if (jewel > .65f) 4 else 3
            pixel(canvas, jx - arm, jy, 2 * arm + 1, 1, 0xffdc9f, sparkle)
            pixel(canvas, jx, jy - arm, 1, 2 * arm + 1, 0xffdc9f, sparkle)
            pixel(canvas, jx, jy, 1, 1, 0xfff2c6, (corona * 255).toInt())
        }
    }

    private fun halo(canvas: Canvas, x: Int, y: Int, radius: Float, shader: Shader, level: Float, verticalScale: Float = 1f) {
        if (level <= 0f) return
        val save = canvas.save()
        canvas.clipRect(0f, 0f, 180f, 103f)
        canvas.translate(x.toFloat(), y.toFloat())
        canvas.scale(1f, verticalScale)
        matte.color = Color.WHITE
        matte.shader = shader
        matte.alpha = (level.coerceIn(0f, 1f) * 255).toInt()
        canvas.drawCircle(0f, 0f, radius, matte)
        canvas.restoreToCount(save)
    }

    private fun wave(t: Float): Float = (.5 + .5 * sin(t.toDouble())).toFloat()

    private fun ray(canvas: Canvas, x: Int, y: Int, i: Int, from: Float, to: Float, color: Int, alpha: Int, width: Int) {
        if (alpha <= 0 || to <= from) return
        var r = from
        var lastX = Int.MIN_VALUE
        var lastY = Int.MIN_VALUE
        while (r <= to) {
            val px = (x + directionsX[i] * r).roundToInt()
            val py = (y + directionsY[i] * r).roundToInt()
            if (px != lastX || py != lastY) {
                val edge = minOf(py / 8f, (179 - px) / 7f, px / 7f, 1f).coerceAtLeast(0f)
                pixel(canvas, px, py, width, 1, color, (alpha * edge).toInt())
            }
            lastX = px
            lastY = py
            r += .92f
        }
    }

    private fun ring(canvas: Canvas, x: Int, y: Int, radius: Int, thickness: Float, color: Int, alpha: Int) {
        if (alpha <= 0) return
        val outer = (radius + thickness) * (radius + thickness)
        val inner = radius * radius
        val limit = radius + thickness.roundToInt()
        for (dy in -limit..limit) for (dx in -limit..limit) {
            val r = dx * dx + dy * dy
            if (r >= inner && r <= outer) pixel(canvas, x + dx, y + dy, 1, 1, color, alpha)
        }
    }

    private fun pixel(canvas: Canvas, x: Int, y: Int, w: Int, h: Int, rgb: Int, alpha: Int) {
        if (alpha <= 0) return
        paint.color = (alpha.coerceAtMost(255) shl 24) or rgb
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), paint)
    }
}
