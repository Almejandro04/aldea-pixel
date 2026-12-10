package com.example.menu2

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Pixel-art ambient life: meadow details, animated fountain, day butterflies, lamp flicker. */
internal class VillageDetails {
    private val paint = Paint().apply { isAntiAlias = false }

    // Flat arrays (no per-frame allocations): x, y, w, h
    private val steppingStones = intArrayOf(
        52, 206, 5, 2,  61, 210, 6, 2,  70, 212, 5, 2,  82, 213, 6, 2,
        93, 214, 6, 2,  104, 212, 5, 2, 114, 210, 6, 2, 124, 206, 5, 2,
        87, 218, 6, 2,  92, 221, 5, 2,  40, 204, 4, 2,  136, 204, 4, 2
    )

    // x, y, colorKind (0..3)
    private val flowers = intArrayOf(
        10, 205, 0,  18, 213, 1,  27, 208, 2,  35, 219, 3,
        44, 215, 0,  55, 219, 1,  66, 218, 2,  76, 220, 0,
        101, 220, 3, 112, 218, 1, 123, 219, 0, 134, 215, 2,
        144, 219, 1, 153, 209, 3, 162, 214, 0, 170, 206, 2,
        62, 205, 3,  116, 205, 0, 74, 207, 1,  105, 207, 2
    )

    // x, y, phaseIndex
    private val grassTufts = intArrayOf(
        8, 216, 0,   15, 204, 1,  23, 220, 2,  31, 212, 3,
        39, 221, 4,  48, 211, 5,  58, 221, 6,  69, 209, 7,
        79, 222, 8,  98, 222, 9,  109, 209, 10, 120, 221, 11,
        130, 212, 12, 141, 221, 13, 150, 214, 14, 160, 205, 15,
        167, 220, 16, 174, 212, 17, 12, 192, 18, 166, 193, 19
    )

    // centerX, centerY, rx, ry, speed, color
    private val butterflySpec = intArrayOf(
        34, 204, 14, 6, 11, 0xFFE28A,
        88, 209, 18, 5, 9,  0xA8E4FF,
        144, 202, 14, 6, 13, 0xFFB0B8,
        118, 190, 12, 5, 10, 0xE0B8FF
    )

    private val flowerDay = intArrayOf(0xF6E28B, 0xF2A2B8, 0xA8D8EA, 0xF8F0DC)
    private val flowerDusk = intArrayOf(0xF8BE8A, 0xEC94A6, 0xB8B6D8, 0xF4CFAF)
    private val flowerNight = intArrayOf(0x9A9A84, 0x8F7996, 0x6E95A8, 0xA5B2C4)

    fun meadowStatic(c: Canvas, d: Float, n: Float) {
        val stoneBase = tone(0xB8A994, 0xA68996, 0x455360, d, n)
        val stoneLight = tone(0xE0D2B8, 0xD8B0AC, 0x667888, d, n)
        val stoneShade = tone(0x6D635B, 0x5E4A5C, 0x26313E, d, n)
        var i = 0
        while (i < steppingStones.size) {
            val x = steppingStones[i]
            val y = steppingStones[i + 1]
            val w = steppingStones[i + 2]
            val h = steppingStones[i + 3]
            px(c, x, y + h, w, 1, stoneShade, 150)
            px(c, x, y, w, h, stoneBase, 220)
            px(c, x + 1, y, (w - 2).coerceAtLeast(1), 1, stoneLight, 185)
            i += 4
        }

        val stem = tone(0x3E6D4E, 0x564A62, 0x1F3E48, d, n)
        val leaf = tone(0x6C9760, 0x866872, 0x355C60, d, n)
        i = 0
        while (i < flowers.size) {
            val x = flowers[i]
            val y = flowers[i + 1]
            val kind = flowers[i + 2]
            val petal = tone(flowerDay[kind], flowerDusk[kind], flowerNight[kind], d, n)
            px(c, x, y, 1, 3, stem, 235)
            px(c, x - 1, y + 1, 1, 1, leaf, 200)
            px(c, x + 1, y + 2, 1, 1, leaf, 180)
            px(c, x, y - 1, 1, 1, petal, 235)
            px(c, x - 1, y, 1, 1, petal, 215)
            px(c, x + 1, y, 1, 1, petal, 215)
            if (kind == 0 || kind == 3) px(c, x, y, 1, 1, tone(0xFFF6C2, 0xFFD99A, 0x9BB2C4, d, n), 240)
            i += 3
        }
    }

    fun meadowAnimated(c: Canvas, t: Float, d: Float, n: Float) {
        val dark = tone(0x3A664C, 0x52455D, 0x1D3B45, d, n)
        val mid = tone(0x628E5C, 0x826570, 0x31595D, d, n)
        val tip = tone(0x98B876, 0xBA8E84, 0x537E78, d, n)
        var i = 0
        while (i < grassTufts.size) {
            val x = grassTufts[i]
            val y = grassTufts[i + 1]
            val p = grassTufts[i + 2]
            val sway = sin(t * 2.1f + p * 0.85f)
            val dx = if (sway > 0.35f) 1 else if (sway < -0.35f) -1 else 0
            // Base blades
            px(c, x - 1, y, 1, 2, dark, 210)
            px(c, x, y - 1, 1, 3, mid, 230)
            px(c, x + 1, y, 1, 2, dark, 210)
            // Swaying tips
            px(c, x - 2 + dx, y - 1, 1, 1, mid, 200)
            px(c, x + dx, y - 2, 1, 1, tip, 225)
            px(c, x + 2 + dx, y - 1, 1, 1, tip, 190)
            i += 3
        }
    }

    fun fountainWater(c: Canvas, t: Float, d: Float, n: Float) {
        val water = tone(0x9CDCE2, 0xFFC599, 0x7EC8DC, d, n)
        val foam = tone(0xEEF9F6, 0xFFE8CC, 0xC8F0F8, d, n)
        // Pulsing central jet rising from the stone finial (90, 155)
        val jetH = 4 + (sin(t * 6.5f) * 1.4f).roundToInt()
        px(c, 89, 155 - jetH, 2, jetH, water, 215)
        px(c, 89, 155 - jetH, 2, 2, foam, 235)
        val crownSpread = if (sin(t * 9f) > 0f) 2 else 1
        px(c, 89 - crownSpread, 155 - jetH, 1, 1, foam, 185)
        px(c, 90 + crownSpread, 155 - jetH, 1, 1, foam, 185)

        // Two parabolic animated streams + falling droplets
        for (i in 0..9) {
            val u = (t * 1.15f + i * 0.10f) % 1f
            val dx = (1.5f + u * 9.5f).roundToInt()
            val arcY = (155f - jetH + 2f - sin(u * PI).toFloat() * 3f + u * u * (20f + jetH - 2f)).roundToInt()
            val alpha = (130 + 110 * sin(u * PI).toFloat()).roundToInt()
            val col = if (i % 3 == 0) foam else water
            px(c, 90 - dx, arcY, 1, if (u > 0.55f) 2 else 1, col, alpha)
            px(c, 90 + dx - 1, arcY + (i and 1), 1, if (u > 0.55f) 2 else 1, col, alpha - 15)
        }

        // Basin splashes where the jets hit the water (x=80 and x=100, y=174)
        for (side in -1..1 step 2) {
            val bx = 90 + side * 10
            for (k in 0..2) {
                val u = (t * 2.4f + k * 0.33f + (if (side < 0) 0f else 0.17f)) % 1f
                val sx = bx + side * (u * 3f).roundToInt() + (k - 1)
                val sy = 174 - (sin(u * PI).toFloat() * 3.2f).roundToInt()
                val a = ((1f - u) * 210f).roundToInt()
                px(c, sx, sy, 1, 1, foam, a)
            }
        }

        // Expanding pixel ripples on the basin surface
        for (r in 0..2) {
            val u = (t * 0.72f + r * 0.333f) % 1f
            val rx = (3f + u * 9f).roundToInt()
            val ry = (1f + u * 2.6f).roundToInt()
            val a = ((1f - u) * 155f).roundToInt()
            px(c, 90 - rx + 1, 175 - ry, (rx - 1) * 2, 1, foam, a)
            px(c, 90 - rx + 1, 175 + ry, (rx - 1) * 2, 1, water, a)
            px(c, 90 - rx, 175, 1, 1, foam, a)
            px(c, 90 + rx - 1, 175, 1, 1, foam, a)
        }
    }

    fun lampFlicker(c: Canvas, t: Float, d: Float, n: Float) {
        val level = (d * 0.68f + n).coerceIn(0f, 1f)
        if (level < 0.02f) return
        for (side in 0..1) {
            val x = if (side == 0) 66 else 114
            val flicker = (0.78f + 0.14f * sin(t * 6.8f + side * 2.3f) + 0.08f * sin(t * 15.7f + side * 4.1f))
                .coerceIn(0.6f, 1.05f)
            val k = (level * flicker).coerceIn(0f, 1f)
            // Pixel-stepped warm halo around lantern glass (x, 159)
            px(c, x - 7, 156, 14, 6, 0xFFAD5C, (26f * k).roundToInt())
            px(c, x - 5, 154, 10, 10, 0xFFB866, (34f * k).roundToInt())
            px(c, x - 4, 156, 8, 6, 0xFFC978, (64f * k).roundToInt())
            // Glowing lantern glass and flickering flame core
            px(c, x - 2, 157, 4, 4, 0xFFD98A, (175f * k).roundToInt())
            val flameShift = if (sin(t * 11.3f + side * 3.1f) > 0.25f) -1 else 0
            px(c, x - 1, 158 + flameShift, 2, 2, 0xFFF7D4, (235f * k).roundToInt())
            // Subtle warm sparkle on the stones below
            px(c, x - 3, 181, 6, 1, 0xFFCF86, (58f * k).roundToInt())
        }
    }

    fun butterflies(c: Canvas, t: Float, d: Float, n: Float) {
        val day = (1f - n - d * 0.55f).coerceIn(0f, 1f)
        if (day < 0.03f) return
        val alpha = (245f * day).roundToInt()
        val bodyAlpha = (220f * day).roundToInt()
        var i = 0
        while (i < butterflySpec.size) {
            val cx = butterflySpec[i]
            val cy = butterflySpec[i + 1]
            val rx = butterflySpec[i + 2]
            val ry = butterflySpec[i + 3]
            val speed = butterflySpec[i + 4] * 0.07f
            val color = butterflySpec[i + 5]
            val shade = mix(color, 0x3A2B3F, 0.32f)
            val phase = i * 0.9f
            val x = cx + (sin(t * speed + phase) * rx).roundToInt()
            val y = cy + (sin(t * speed * 1.9f + phase) * ry + cos(t * 3.2f + phase) * 1.3f).roundToInt()
            val flap = sin(t * 11f + phase)
            px(c, x, y - 1, 1, 3, 0x2E1E36, bodyAlpha)
            if (flap > 0.15f) {
                // Alas abiertas: 2x3 px cada ala con brillo superior
                px(c, x - 2, y - 2, 2, 2, color, alpha)
                px(c, x - 2, y, 2, 1, shade, alpha)
                px(c, x - 2, y - 2, 1, 1, 0xFFF9E8, alpha / 2)
                px(c, x + 1, y - 2, 2, 2, color, alpha)
                px(c, x + 1, y, 2, 1, shade, alpha)
                px(c, x + 2, y - 2, 1, 1, 0xFFF9E8, alpha / 2)
            } else if (flap > -0.35f) {
                // Transición de aleteo: alas alzadas 1x3 px a cada lado
                px(c, x - 1, y - 2, 1, 2, color, alpha)
                px(c, x - 1, y, 1, 1, shade, alpha)
                px(c, x + 1, y - 2, 1, 2, color, alpha)
                px(c, x + 1, y, 1, 1, shade, alpha)
            } else {
                // Alas plegadas hacia arriba: 2x3 px sobre el cuerpo
                px(c, x, y - 3, 2, 2, color, alpha)
                px(c, x + 1, y - 1, 1, 1, shade, alpha)
                px(c, x + 1, y - 3, 1, 1, 0xFFF9E8, alpha / 2)
            }
            i += 6
        }
    }

    private fun px(c: Canvas, x: Int, y: Int, w: Int, h: Int, rgb: Int, a: Int) {
        if (a <= 0 || w <= 0 || h <= 0) return
        paint.color = (a.coerceIn(0, 255) shl 24) or (rgb and 0xFFFFFF)
        c.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), paint)
    }

    private fun mix(a: Int, b: Int, f: Float): Int {
        val s = f.coerceIn(0f, 1f)
        val r = (((a shr 16) and 255) * (1f - s) + ((b shr 16) and 255) * s).roundToInt()
        val g = (((a shr 8) and 255) * (1f - s) + ((b shr 8) and 255) * s).roundToInt()
        val bl = ((a and 255) * (1f - s) + (b and 255) * s).roundToInt()
        return (r shl 16) or (g shl 8) or bl
    }

    private fun tone(day: Int, pm: Int, night: Int, d: Float, n: Float): Int {
        val daytime = (1f - n).coerceAtLeast(0.0001f)
        return mix(mix(day, pm, d / daytime), night, n)
    }
}
