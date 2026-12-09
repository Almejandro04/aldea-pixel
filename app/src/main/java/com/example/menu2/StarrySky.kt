package com.example.menu2

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Original pixel-art interpretation of a painted night sky.
 * The expensive brushwork is baked once on the world's logical pixel grid.
 */
internal class StarrySky {
    private data class Star(val x: Int, val y: Int, val r: Int, val phase: Float)
    private val stars = arrayOf(
        Star(13, 29, 4, 0.5f), Star(30, 12, 6, 2.3f), Star(62, 15, 4, 1.2f),
        Star(92, 20, 5, 2.9f), Star(119, 10, 3, 1.7f), Star(115, 36, 6, 4.7f),
        Star(167, 44, 4, 0.3f), Star(19, 67, 5, 3.9f), Star(69, 74, 4, 8.1f),
        Star(143, 25, 10, 4.2f)
    )
    private class Flow(val x: FloatArray, val y: FloatArray) {
        val last = x.lastIndex

        val normalX = FloatArray(x.size)
        val normalY = FloatArray(y.size)
        val progress = FloatArray(x.size) { it.toFloat() / last }
        val envelope = FloatArray(x.size) { sin(progress[it] * PI.toFloat()).coerceAtLeast(0f) }

        init {
            for (i in x.indices) {
                val lo = (i - 1).coerceAtLeast(0)
                val hi = (i + 1).coerceAtMost(last)
                val dx = x[hi] - x[lo]
                val dy = y[hi] - y[lo]
                val length = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(.01f)
                normalX[i] = -dy / length
                normalY[i] = dx / length
            }
        }
    }

    private val paint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    private val hero = makeFlow(360, ::heroPoint)
    private val horizon = makeFlow(216) { u ->
        (-12f + 204f * u) to (96f - 11f * u + 5f * sin((u * 2.2f + .2f) * PI.toFloat()))
    }
    private val sky = makeSky()
    private val brushFrames = Array(12) { frame ->
        Bitmap.createBitmap(180, 112, Bitmap.Config.ARGB_8888).also {
            paintFlow(Canvas(it), hero, lower = false, phase = frame * 2f * PI.toFloat() / 12f)
        }
    }

    private fun makeFlow(steps: Int, point: (Float) -> Pair<Float, Float>): Flow {
        val xs = FloatArray(steps + 1)
        val ys = FloatArray(steps + 1)
        for (i in 0..steps) {
            val (x, y) = point(i.toFloat() / steps)
            xs[i] = x
            ys[i] = y
        }
        return Flow(xs, ys)
    }

    // One continuous ribbon: the approach joins the outer curl with the same tangent.
    private fun heroPoint(progress: Float): Pair<Float, Float> {
        val joint = .43f
        val start = -.95f
        val angleSpan = 8.45f
        val outer = 35f
        val shrink = 29f
        val endX = 55f + cos(start) * outer
        val endY = 44f + sin(start) * outer * .78f
        if (progress >= joint) {
            val u = (progress - joint) / (1f - joint)
            val angle = start - angleSpan * u
            val radius = outer - shrink * u
            return 55f + cos(angle) * radius to 44f + sin(angle) * radius * .78f
        }
        val u = progress / joint
        val v = 1f - u
        val tangentX = -shrink * cos(start) + outer * angleSpan * sin(start)
        val tangentY = (-shrink * sin(start) - outer * angleSpan * cos(start)) * .78f
        val handle = 1f / 9f
        val x = v * v * v * 191f + 3f * v * v * u * 143f +
            3f * v * u * u * (endX - tangentX * handle) + u * u * u * endX
        val y = v * v * v * 59f + 3f * v * v * u * 79f +
            3f * v * u * u * (endY - tangentY * handle) + u * u * u * endY
        return x to y
    }
    private fun makeSky(): Bitmap {
        val board = Bitmap.createBitmap(180, 112, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(board)
        val rng = Random(72)
        fun dot(x: Int, y: Int, width: Int, height: Int, rgb: Int, alpha: Int = 255) {
            paint.color = (alpha shl 24) or rgb
            canvas.drawRect(x.toFloat(), y.toFloat(), (x + width).toFloat(), (y + height).toFloat(), paint)
        }
        for (y in 0..111) {
            val f = y / 111f
            val r = (8 + 18 * f).roundToInt()
            val g = (18 + 38 * f).roundToInt()
            val b = (49 + 32 * f).roundToInt()
            dot(0, y, 180, 1, (r shl 16) or (g shl 8) or b)
        }
        // Small directional strokes bridge the negative space, but leave the gold stars distinct.
        val texture = intArrayOf(0x224175, 0x31568d, 0x173569, 0x183b70, 0x356899)
        repeat(620) {
            val x = rng.nextInt(180)
            val y = rng.nextInt(3, 112)
            dot(x, y, rng.nextInt(2, 9), 1, texture[rng.nextInt(texture.size)], rng.nextInt(36, 113))
        }
        paintFlow(canvas, horizon, lower = true, phase = 0f)
        // Warm halos are concentric stepped rings, not smooth vector gradients.
        for (star in stars) {
            val r = star.r
            val moon = r == 10
            for (dy in -r * 2..r * 2) for (dx in -r * 2..r * 2) {
                val q = dx * dx + dy * dy
                val broken = (dx * 13 + dy * 7 + r * 19).mod(11) == 0
                val ring = when {
                    q > 3 * r * r -> continue
                    q > 2 * r * r -> 0x58939d
                    q > r * r -> 0x648b9c
                    q > (r * r * .57f) -> 0x9a996e
                    else -> 0xe0b762
                }
                val alpha = when {
                    q > 2 * r * r -> if (broken) 17 else 47
                    q > r * r -> if (broken) 39 else 82
                    q > (r * r * .57f) -> if (broken) 63 else 122
                    else -> 124
                }
                dot(star.x + dx, star.y + dy, 1, 1, ring, alpha)
                if (moon) {
                    if (q <= 64 && (dx - 4) * (dx - 4) * 64 + (dy + 3) * (dy + 3) * 49 > 3136)
                        dot(star.x + dx, star.y + dy, 1, 1, if (dx < -4) 0xeab76a else 0xffdc8e)
                } else if (q <= max(1, r / 2) || (q < r * r && (dx == 0 || dy == 0))) {
                    dot(star.x + dx, star.y + dy, 1, 1, if (q <= 1) 0xffedbc else 0xe9bc6c, if (q <= 1) 255 else 191)
                }
            }
        }
        return board
    }

    private fun paintFlow(canvas: Canvas, flow: Flow, lower: Boolean, phase: Float) {
        val blue = intArrayOf(0x17376d, 0x23518a, 0x2c639c, 0x3a80b4, 0x5299c2,
            0x6aafce, 0x4890bc, 0x3476aa, 0x285790, 0x1d427b, 0x18376d)

            for (band in blue.indices) for (i in 0..flow.last) {
                val u = flow.progress[i]
                val taper = if (lower) .51f else (1f - .70f * u * u)
                val bend = if (lower) 0f else (sin(u * 7.8f - phase) * flow.envelope[i] * 2.5f)
                val off = (band - 5f) * 1.16f * taper + bend
                val wobble = .24f * sin(i * .15f + band * 1.72f)
                val x = (flow.x[i] + flow.normalX[i] * (off + wobble)).roundToInt()
                val y = (flow.y[i] + flow.normalY[i] * (off + wobble)).roundToInt()
                val streak = (i + band * 11) % 31
                val c = if (!lower && band in 4..6 && streak in 0..5) 0x8bc5d6 else blue[band]
                val a = if (lower) (40 + 80 * sin(u * PI).toFloat()).roundToInt() else if (streak < 25) 239 else 174
                paint.color = (a shl 24) or c
                val w = if (band in 3..7 && streak < 26) 2 else 1
                canvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + 1).toFloat(), paint)
            }
        }

    fun draw(canvas: Canvas, intensity: Float, time: Float) {
        val strength = intensity.coerceIn(0f, 1f)
        if (strength <= 0f) return
        paint.color = Color.WHITE
        paint.alpha = (255f * strength).roundToInt()
        canvas.drawBitmap(sky, 0f, 0f, paint)
        val cadence = time * .58f * brushFrames.size
        val current = cadence.toInt() % brushFrames.size
        val next = (current + 1) % brushFrames.size
        val blend = cadence - cadence.toInt()
        paint.alpha = (255f * strength * (1f - .48f * blend)).roundToInt()
        canvas.drawBitmap(brushFrames[current], 0f, 0f, paint)
        paint.alpha = (255f * strength * blend).roundToInt()
        if (paint.alpha > 0) canvas.drawBitmap(brushFrames[next], 0f, 0f, paint)
        shimmer(canvas, hero, strength, time, .22f, 4, cadence * 2f * PI.toFloat() / brushFrames.size, deform = true)
        shimmer(canvas, horizon, strength * .52f, time + 1.1f, .16f, 3)
        for (star in stars) {
            if (star.r == 10) continue
            val breath = .5f + .5f * sin(time * 2.25f + star.phase)
            val light = breath * breath
            val reach = 2 + star.r / 2
            val arms = ((.12f + .76f * light) * strength * 255f).roundToInt()
            val x = star.x
            val y = star.y
            paint.color = (arms shl 24) or 0xffdc8d
            canvas.drawRect((x - reach).toFloat(), y.toFloat(), (x + reach + 1).toFloat(), (y + 1).toFloat(), paint)
            canvas.drawRect(x.toFloat(), (y - reach).toFloat(), (x + 1).toFloat(), (y + reach + 1).toFloat(), paint)
            paint.color = (((.15f + .65f * light) * strength * 255f).roundToInt() shl 24) or 0xfff5cf
            canvas.drawRect((x - 1).toFloat(), y.toFloat(), (x + 2).toFloat(), (y + 1).toFloat(), paint)
            canvas.drawRect(x.toFloat(), (y - 1).toFloat(), (x + 1).toFloat(), (y + 2).toFloat(), paint)
        }
        paint.alpha = 255
    }

    // Highlights travel along the brush, not across the whole sky at once.
    private fun shimmer(canvas: Canvas, flow: Flow, strength: Float, time: Float, speed: Float, pulses: Int, phase: Float = 0f, deform: Boolean = false) {
        for (i in 0..flow.last step 2) {
            val u = flow.progress[i]
            val envelope = flow.envelope[i]
            val wave = (cos((u * pulses - time * speed) * 2f * PI.toFloat()) - .38f).coerceAtLeast(0f)
            val a = (wave * wave * envelope * strength * 223f).roundToInt()
            if (a <= 0) continue
            val bend = if (deform) sin(u * 7.8f - phase) * envelope * 2.5f else 0f
            val x = (flow.x[i] + flow.normalX[i] * bend).roundToInt().toFloat()
            val y = (flow.y[i] + flow.normalY[i] * bend).roundToInt().toFloat()
            paint.color = (a shl 24) or 0x9cdbec
            canvas.drawRect(x, y, x + 2f, y + 1f, paint)
            paint.color = ((a / 2) shl 24) or 0x67aecf
            canvas.drawRect(x - 1f, y + 1f, x + 2f, y + 2f, paint)
        }
    }
}
