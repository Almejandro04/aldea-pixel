package com.example.menu2

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Original pixel art in world coordinates. All scenery is behind the interactive village. */
internal class VillageAtmosphere {
    private val paint = Paint().apply { isAntiAlias = false }
    private val shape = Path()
    private val blit = Paint()
    private val skyBase = Bitmap.createBitmap(180,112,Bitmap.Config.ARGB_8888)
    private val farBase = Bitmap.createBitmap(180,126,Bitmap.Config.ARGB_8888)
    private val nearBase = Bitmap.createBitmap(180,126,Bitmap.Config.ARGB_8888)
    private val skyCanvas = Canvas(skyBase)
    private val farCanvas = Canvas(farBase)
    private val nearCanvas = Canvas(nearBase)
    private var skyDusk = -1f
    private var skyNight = -1f
    private var mountainDusk = -1f
    private var mountainNight = -1f
    private val auroraPaint = Paint()
    private val morningGlow = RadialGradient(142f,35f,74f,
        intArrayOf(0x4afad398,0x22f7dcb9,0x00f4dec3),
        floatArrayOf(0f,.42f,1f),Shader.TileMode.CLAMP)
    private val duskGlow = RadialGradient(45f,49f,80f,
        intArrayOf(0x72ffc780,0x39fbb089,0x00f5a598),
        floatArrayOf(0f,.40f,1f),Shader.TileMode.CLAMP)
    private val moonMist = RadialGradient(139f,25f,72f,
        intArrayOf(0x388f9dc6,0x206595c4,0x006595c4),
        floatArrayOf(0f,.43f,1f),Shader.TileMode.CLAMP)
    private data class Mark(val x: Int, val y: Int, val tone: Int, val size: Int)
    private val seed = Random(42031)
    private val meadow = List(190) {
        val x = seed.nextInt(180)
        val y = seed.nextInt(118, 224)
        Mark(x, y, seed.nextInt(5), if (y > 185) seed.nextInt(1, 4) else seed.nextInt(1, 3))
    }.filter { (x, y) -> y > 217 || x < 25 || x > 155 || (y < 151 && (x < 55 || x > 125)) }
    private val minuteStars = List(65) { Mark(seed.nextInt(180), seed.nextInt(4, 69), seed.nextInt(10), 1) }
    private val ridge = intArrayOf(
        0,91, 8,86, 14,87, 21,80, 25,81, 31,72, 35,70, 39,75, 46,79, 50,75,
        54,73, 62,64, 68,62, 73,54, 78,58, 81,63, 90,68, 94,73, 101,76,
        108,68, 114,66, 119,60, 122,62, 128,70, 134,73, 141,80, 146,82,
        150,76, 156,70, 161,72, 167,80, 173,81, 180,86, 180,125, 0,125
    )
    private val foothills = intArrayOf(
        0,99, 8,94, 17,92, 25,95, 35,88, 39,87, 44,90, 52,92, 63,95, 73,91,
        81,88, 90,93, 101,92, 111,86, 117,89, 127,93, 137,97, 144,93, 152,92,
        158,94, 168,88, 176,91, 180,91, 180,125, 0,125
    )
    private val worldHills = intArrayOf(
        0,107, 10,102, 22,98, 28,99, 42,105, 51,104, 62,106, 74,103, 81,105,
        93,104, 109,105, 121,99, 133,103, 145,99, 154,105, 164,101, 173,97, 180,98,
        180,125, 0,125
    )
    private data class Face(val tone: Int, val vertices: IntArray)
    private fun face(tone: Int, vararg points: Int) = Face(tone, points)
    private val alpine = arrayOf(
        face(1,0,92, 15,88, 22,81, 26,82, 32,73, 35,70, 34,76, 29,78, 26,86, 19,89, 11,96),
        face(2,35,70, 39,75, 46,79, 51,77, 48,83, 42,85, 36,94, 38,83),
        face(1,46,91, 54,76, 63,66, 68,63, 73,54, 72,63, 67,68, 64,77, 57,79, 54,88),
        face(2,73,54, 78,58, 81,63, 89,68, 94,73, 100,76, 95,82, 89,78, 86,83, 79,76, 81,72, 75,66),
        face(3,64,66, 69,62, 73,54, 77,58, 81,64, 78,64, 76,61, 75,63, 71,62, 71,65, 66,69),
        face(4,72,62, 74,63, 76,66, 77,67, 80,67, 83,71, 78,69, 77,71, 74,67, 71,68),
        face(1,101,86, 107,70, 114,66, 119,60, 117,67, 114,71, 118,73, 111,78, 108,85),
        face(2,119,60, 122,62, 128,70, 139,79, 134,85, 127,82, 124,78, 122,70, 118,69),
        face(3,112,67, 119,60, 122,62, 125,67, 121,66, 119,65, 116,69),
        face(1,145,88, 151,75, 156,70, 155,77, 160,81, 154,80, 152,84),
        face(2,156,70, 161,72, 167,80, 173,81, 180,86, 178,93, 172,88, 165,89, 162,83)
    )
    // A few intentional strata clusters, not noise sprayed over the entire surface.
    private val strata = arrayOf(
        face(1,8,97, 20,95, 24,91, 26,91, 24,97, 17,98),
        face(4,48,87, 53,84, 56,84, 52,87, 48,89),
        face(4,55,92, 61,89, 66,87, 68,88, 64,91, 60,92),
        face(4,75,86, 77,82, 79,82, 80,85, 86,89, 81,88, 77,85),
        face(1,85,83, 90,84, 94,89, 91,88, 87,86),
        face(4,112,83, 119,78, 121,79, 117,83, 115,83, 111,86),
        face(4,125,85, 130,86, 134,88, 129,88),
        face(4,143,89, 150,86, 154,85, 153,87, 148,88),
        face(2,159,83, 164,86, 169,89, 166,90, 163,87, 158,88),
        face(4,172,86, 179,88, 179,89, 174,88)
    )
    private val altRidge = intArrayOf(
        0,77, 7,74, 14,77, 24,70, 32,64, 39,64, 48,71, 55,73, 65,67, 76,72, 90,67,
        102,63, 110,57, 116,52, 123,56, 129,62, 140,63, 149,68, 158,65, 167,71, 180,74,
        180,125, 0,125
    )
    // Sample the same silhouettes that cover the sky, using pixel centers.
    private val skyline = FloatArray(180) { column ->
        val x=column+.5f
        minOf(edgeY(altRidge,x),edgeY(ridge,x),edgeY(foothills,x),edgeY(worldHills,x))
    }
    private val fog = arrayOf(
        intArrayOf(0,92,19,20), intArrayOf(12,91,15,17), intArrayOf(35,92,21,27),
        intArrayOf(47,91,11,16), intArrayOf(92,91,34,13), intArrayOf(104,90,16,25),
        intArrayOf(147,91,18,20), intArrayOf(155,90,13,17), intArrayOf(165,94,23,12)
    )
    private val rows = arrayOf(
        intArrayOf(0, 0x2c769f, 0x452c6a, 0x0c1639),
        intArrayOf(24,0x57a5c7, 0x8e4f87, 0x142755),
        intArrayOf(51,0x85c3d5, 0xda7287, 0x233e6b),
        intArrayOf(72,0xb6d9d8, 0xf39b8b, 0x345b80),
        intArrayOf(93,0xf5dbb4, 0xffc18a, 0x556d89),
        intArrayOf(112,0xf6e4c3,0xed9d89,0x536887)
    )
    private val skyRows = Array(3) { mode ->
        IntArray(112) { y ->
            val i = (0 until rows.lastIndex).last { rows[it][0] <= y }
            mix(rows[i][mode+1], rows[i+1][mode+1], (y-rows[i][0]).toFloat()/(rows[i+1][0]-rows[i][0]))
        }
    }
    private val flecks = List(13) { i -> Mark(seed.nextInt(8,172), seed.nextInt(113,218), i, 1) }
        .filter { it.y < 141 || it.x < 38 || it.x > 142 }
    private val blossoms = arrayOf(
        intArrayOf(4,163), intArrayOf(22,172), intArrayOf(25,194), intArrayOf(33,215),
        intArrayOf(12,209), intArrayOf(17,220), intArrayOf(7,198), intArrayOf(151,195),
        intArrayOf(159,213), intArrayOf(176,207), intArrayOf(166,173), intArrayOf(172,219)
    )
    private val mossBanks = arrayOf(
        face(1,0,170, 8,170, 11,173, 19,172, 24,176, 28,182, 18,186, 12,182, 4,184, 0,181),
        face(2,0,168, 7,169, 13,175, 21,173, 25,176, 19,178, 15,178, 12,176, 7,175, 4,177, 0,177),
        face(1,0,202, 8,199, 13,202, 20,201, 28,208, 35,211, 31,216, 24,218, 11,215, 0,221),
        face(2,0,202, 8,199, 13,202, 19,202, 25,207, 32,210, 23,209, 18,207, 12,206, 7,207, 0,209),
        face(1,180,177, 172,173, 157,175, 153,180, 147,183, 152,189, 159,186, 174,190, 180,185),
        face(2,180,176, 173,173, 159,174, 153,178, 150,183, 157,179, 163,181, 169,177, 176,180, 180,180),
        face(1,180,203, 174,201, 170,204, 163,203, 158,207, 149,206, 144,212, 154,214, 165,212, 173,218, 180,218),
        face(2,180,203, 175,201, 172,203, 167,204, 161,203, 157,207, 147,209, 152,210, 159,209, 165,206, 169,207, 175,206, 180,209)
    )
    private val ferns = arrayOf(
        intArrayOf(6,201,1),intArrayOf(33,217,-1),intArrayOf(13,222,-1),
        intArrayOf(171,221,1),intArrayOf(146,216,-1),intArrayOf(170,185,1),
        intArrayOf(16,155,1),intArrayOf(157,157,-1)
    )
    private val dapple = arrayOf(
        intArrayOf(6,170,9),intArrayOf(15,174,5),intArrayOf(13,188,8),
        intArrayOf(25,203,9),intArrayOf(8,212,11),intArrayOf(161,191,9),
        intArrayOf(172,196,6),intArrayOf(158,205,8),intArrayOf(167,213,11)
    )
    private val highClouds = arrayOf(
        intArrayOf(10,20,9,2), intArrayOf(13,19,12,1), intArrayOf(19,18,17,1), intArrayOf(24,17,11,1),
        intArrayOf(68,36,19,2), intArrayOf(75,34,18,2), intArrayOf(83,32,18,2), intArrayOf(89,31,24,1),
        intArrayOf(124,53,13,1), intArrayOf(132,51,18,2), intArrayOf(142,50,17,2), intArrayOf(149,49,20,1)
    )
    private val treeLine = List(108) { i -> Mark(i * 2 - 15, seed.nextInt(108,116), seed.nextInt(3), seed.nextInt(3,9)) }

    private fun edgeY(ridge: IntArray, x: Float): Float {
        for(i in 2 until ridge.size step 2) {
            val right=ridge[i]
            if(x<right) {
                val left=ridge[i-2]
                val y=ridge[i-1]
                return y+(ridge[i+1]-y)*(x-left)/(right-left)
            }
        }
        return 0f
    }

    fun isOpenSky(x: Float,y: Float): Boolean =
        x>=0f && x<180f && y>=0f && y<skyline[x.toInt()]

    private fun mix(a: Int, b: Int, f: Float): Int {
        val s = f.coerceIn(0f,1f)
        val r = (((a shr 16) and 255)*(1-s)+((b shr 16) and 255)*s).roundToInt()
        val g = (((a shr 8) and 255)*(1-s)+((b shr 8) and 255)*s).roundToInt()
        val v = ((a and 255)*(1-s)+(b and 255)*s).roundToInt()
        return (r shl 16) or (g shl 8) or v
    }
    private fun tone(day: Int, pm: Int, night: Int, d: Float, n: Float): Int {
        val daytime = (1f-n).coerceAtLeast(.0001f)
        return mix(mix(day,pm,d/daytime), night,n)
    }
    private fun box(c: Canvas,x: Int,y: Int,w: Int,h: Int,color: Int,a: Int=255) {
        if (a <= 0) return
        paint.color = (color and 0xffffff) or (a.coerceAtMost(255) shl 24)
        c.drawRect(x.toFloat(),y.toFloat(),(x+w).toFloat(),(y+h).toFloat(),paint)
    }
    private fun poly(c: Canvas, v: IntArray, rgb: Int) {
        shape.rewind()
        shape.moveTo(v[0].toFloat(),v[1].toFloat())
        for (i in 2 until v.size step 2) shape.lineTo(v[i].toFloat(),v[i+1].toFloat())
        shape.close()
        paint.color = rgb or 0xff000000.toInt()
        c.drawPath(shape,paint)
    }
    fun top(d: Float,n: Float) = tone(skyRows[0][0],skyRows[1][0],skyRows[2][0],d,n)
    private fun scatteredLight(c: Canvas, shader: Shader, weight: Float) {
        if(weight<=.001f)return
        auroraPaint.shader=shader
        auroraPaint.alpha=(weight*255).roundToInt().coerceIn(0,255)
        // Feather the top of the illumination into the surrounding frame.
        for(y in 1..15) {
            val ramp=y/16f
            auroraPaint.alpha=(weight*ramp*ramp*(3f-2f*ramp)*255).roundToInt().coerceIn(0,255)
            c.drawRect(0f,y.toFloat(),180f,y+1f,auroraPaint)
        }
        auroraPaint.alpha=(weight*255).roundToInt().coerceIn(0,255)
        c.drawRect(0f,16f,180f,112f,auroraPaint)
    }

    fun sky(c: Canvas,t: Float,d: Float,n: Float) {
        if (skyDusk != d || skyNight != n) {
            skyDusk=d
            skyNight=n
            for (y in 0..111) box(skyCanvas,0,y,180,1,tone(skyRows[0][y],skyRows[1][y],skyRows[2][y],d,n))
            scatteredLight(skyCanvas,morningGlow,(1f-d-n).coerceAtLeast(0f))
            scatteredLight(skyCanvas,duskGlow,d)
            scatteredLight(skyCanvas,moonMist,n)
        }
        c.drawBitmap(skyBase,0f,0f,blit)
        for ((x,y,k) in minuteStars) {
            val alpha = ((49+24*sin(t*.36f+k*2.4f))*n).toInt()
            box(c,x,y,1,1,if (k>5) 0x98ccec else 0xd9ceea,alpha)
        }
        val pastel = tone(0xe8edf2,0xfdb6b0,0x92b4d0,d,n)
        val shade = tone(0x8eb5c9,0xaa637c,0x243a67,d,n)
        for (i in highClouds.indices) {
            val (x,y,w,h) = highClouds[i]
            val dx = (sin(t*.075f+(i/4)*1.6f)*5f).roundToInt()
            box(c,x+dx-2,y+1,w+2,h,shade,100)
            box(c,x+dx,y,w,h,pastel,(89+44*d-36*n).toInt())
        }
    }

    fun birds(c: Canvas,t: Float,d: Float,n: Float) {
        val leftToRight = (t*.055f+.38f)%1f
        val envelope = (sin(leftToRight*3.141593f)*.80f+.2f)
        val origin = (-19f+220f*leftToRight).roundToInt()
        val silhouette=tone(0x315d75,0x664663,0x1d3350,d,n)
        for (i in 0..2) {
            val x=origin-i*7
            val y=(45+i*3+sin(t*.5f+i)*1.2f).roundToInt()
            val wing=if(sin(t*4.2f-i*.94f)>0f)-1 else 1
            val alpha=((144-i*13)*envelope*(1f-n)).toInt()
            box(c,x,y,2,1,silhouette,alpha)
            box(c,x-1,y+wing,1,1,silhouette,alpha)
            box(c,x+2,y+wing,1,1,silhouette,alpha)
        }
    }

    fun mountains(c: Canvas,t: Float,d: Float,n: Float) {
        if (mountainDusk != d || mountainNight != n) {
            mountainDusk=d
            mountainNight=n
            farBase.eraseColor(Color.TRANSPARENT)
            nearBase.eraseColor(Color.TRANSPARENT)
            paintFarMountains(farCanvas,d,n)
            paintNearMountains(nearCanvas,d,n)
        }
        c.drawBitmap(farBase,0f,0f,blit)
        val fogColor=tone(0xfae0cb,0xffb69d,0x9cabc9,d,n)
        for (i in fog.indices) {
            val (x,y,w,a)=fog[i]
            val dx=(sin(t*.115f+i*.19f)*6).roundToInt()
            box(c,x+dx,y,w,1,fogColor,a+18)
            box(c,x+dx+4,y+1,w+8,2,fogColor,a+8)
        }
        c.drawBitmap(nearBase,0f,0f,blit)
    }

    private fun paintFarMountains(c: Canvas,d: Float,n: Float) {
        val mountain = tone(0x637da1,0x966b8c,0x2c4665,d,n)
        val sunned = tone(0x90a4b9,0xc08998,0x476887,d,n)
        val shade = tone(0x4a6689,0x725475,0x20364f,d,n)
        val snow = tone(0xe1e8e4,0xf8c4ac,0x85a5bb,d,n)
        val moraine = tone(0xabbccc,0xca98a6,0x577794,d,n)
        poly(c,altRidge,tone(0x99b0c0,0xbd8d9e,0x3c5b7d,d,n))
        poly(c,ridge,mountain)
        for (f in alpine) poly(c,f.vertices,when(f.tone){1->sunned;2->shade;3->snow;else->moraine})
        for (f in strata) poly(c,f.vertices,when(f.tone){1->sunned;2->shade;else->moraine})
    }

    private fun paintNearMountains(c: Canvas,d: Float,n: Float) {
        poly(c,foothills,tone(0x597a82,0x795b75,0x203c52,d,n))
        poly(c,worldHills,tone(0x487169,0x634d66,0x203b48,d,n))
        val pine = tone(0x386453,0x513e59,0x192f40,d,n)
        val litPine = tone(0x547e67,0x76536b,0x2e5360,d,n)
        for ((x,y,k,h) in treeLine) {
            if (x !in -2..182) continue
            val color = if(k>0) pine else litPine
            box(c,x,y-h,1,h+2,color)
            box(c,x-1,y-h+2,3,h-1,color)
            if (h>5) box(c,x-2,y-3,5,3,color)
            if (k==0) box(c,x-1,y-2,1,2,litPine)
        }
    }

    fun ground(c: Canvas, d: Float, n: Float) {
        val light=tone(0x91aa75,0xb88783,0x4d746f,d,n)
        val shaded=tone(0x345d50,0x57455f,0x1e3b46,d,n)
        val cool=tone(0x3a6353,0x5b4c64,0x1b3844,d,n)
        val moss=tone(0x55785a,0x80636b,0x2a5056,d,n)
        for (bank in mossBanks) poly(c,bank.vertices,if(bank.tone==1)cool else moss)
        for ((x,y,k,w) in meadow) {
            box(c,x,y,w,1,if(k>2) light else shaded,if(k==4)140 else 73)
            if (k==4 && y>178) box(c,x+1,y-1,1,1,light,123)
        }
        val filtered=tone(0xdacc8c,0xdf9a79,0x426672,d,n)
        for ((x,y,w) in dapple) {
            val alpha=(45+15*d-31*n).roundToInt()
            box(c,x,y,w,1,filtered,alpha)
            box(c,x+2,y+1,w-2,1,filtered,alpha/2)
            box(c,x+3,y-1,w/2,1,filtered,alpha/2)
        }
        val fernLeaf=tone(0x668852,0x8c6870,0x38616a,d,n)
        for ((x,y,side) in ferns) {
            box(c,x,y-5,1,6,shaded)
            box(c,x+side,y-6,1,2,light,210)
            box(c,x+2*side,y-7,1,2,light,181)
            box(c,x-2,y-4,2,1,fernLeaf)
            box(c,x-3,y-5,2,1,light,171)
            box(c,x+1,y-3,3,1,fernLeaf)
            box(c,x+3,y-4,2,1,light,150)
            box(c,x-2,y-2,2,1,fernLeaf)
        }
        for (i in blossoms.indices) {
            val (x,y)=blossoms[i]
            val bloom=if (i%2==0) tone(0xebdb9f,0xf1b588,0xaa997b,d,n)
                else tone(0xd4afbc,0xe4a3a8,0x9d829e,d,n)
            box(c,x,y,1,3,shaded)
            box(c,x-1,y+1,1,1,light,158)
            box(c,x,y,2,1,bloom,190)
            box(c,x+2,y-1,1,1,bloom,131)
        }
    }

    fun motes(c: Canvas,t: Float,d: Float,n: Float) {
        val morning=(1f-d-n).coerceIn(0f,1f)
        for ((x,y,k) in flecks) {
            val life=(.5f+.5f*sin(t*(.60f+k*.033f)+k*2.4f))
            val dx=(sin(t*.27f+k*1.7f)*4).roundToInt()
            val dy=(sin(t*.43f+k*.52f)*3).roundToInt()
            val a=(life*(44*morning+75*d+151*n)).toInt()
            val col=tone(0xf6edc7,0xffd59b,0xdbf2a4,d,n)
            box(c,x+dx,y+dy,1,1,col,a)
            if(k%3==0 && a>62) box(c,x+dx-1,y+dy,3,1,col,a/5)
        }
    }
}

