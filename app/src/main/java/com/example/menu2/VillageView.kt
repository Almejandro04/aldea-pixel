package com.example.menu2

import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import kotlin.math.*
import kotlin.random.Random

enum class Period(val label: Int, val menuId: Int) {
    MORNING(R.string.morning, R.id.morning),
    AFTERNOON(R.string.afternoon, R.id.afternoon),
    NIGHT(R.string.night, R.id.night)
}

class VillageView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private data class House(val x: Int, val y: Int, val roof: Int, val neon: Int)
    private data class Spark(val x: Int, val y: Int, val start: Float)
    private data class Trip(val start: Float, val visit: Boolean)
    private val homes = listOf(House(32,158,0xb54766,0xff8a70), House(148,158,0x438389,0x75bfff), House(90,126,0x8060ac,0xffc078))
    private val paint = Paint().apply { isFilterBitmap = false }
    private val skylineX = intArrayOf(0,20,36,57,77,99,119,145,164,180)
    private val skylineY = intArrayOf(99,80,97,74,94,79,102,82,100,88)
    private val board = Bitmap.createBitmap(180,224,Bitmap.Config.ARGB_8888)
    private val world = Canvas(board)
    private val atmosphere = VillageAtmosphere()
    private val lighting = VillageLighting()
    private val boardBounds = RectF()
    private var upperFrame: Shader? = null
    private var lowerFrame: Shader? = null
    private var upperFrameColor = -1
    private var lowerFrameColor = -1
    private val palettes = arrayOf(
        intArrayOf(0x73b7d7,0xe6e6d9,0x8197a8,0x536e7d,0x426b5f,0x73936c,0xcbb99a),
        intArrayOf(0x8b7098,0xf0a09b,0xa584a0,0x725f7c,0x655373,0x987989,0xb998a2),
        intArrayOf(0x0b1e2b,0x133142,0x25424b,0x1b343f,0x203b40,0x31564f,0x4c5c60))
    private val rng = Random(27)
    private val stars = List(56) { Triple(rng.nextInt(180), rng.nextInt(83), rng.nextFloat()) }
    private val trails = ArrayDeque<Spark>()
    private val trips = arrayOfNulls<Trip>(3)
    private val sprites = intArrayOf(R.drawable.animal_fox, R.drawable.animal_rabbit, R.drawable.animal_lion)
        .map(::loadAnimalSprite)
    private val light = IntArray(3)
    private var from = palettes[0].copyOf()
    private var transition = 1f
    private var fromNight = 0f
    private var fromDusk = 0f
    private var now = 0f
    private var frame = 0L
    private var drag = 0f
    private val skyPress = SkyPress()
    private val solarSky by lazy { SolarSky() }
    private val starrySky by lazy { StarrySky() }
    private var skyPointer = MotionEvent.INVALID_POINTER_ID
    private var scale = 1f
    private var ox = 0f
    private var oy = 0f
    var period = Period.MORNING
        private set
    var paused = !android.animation.ValueAnimator.areAnimatorsEnabled()
        set(value) {
            field = value
            if (value) { transition = 1f; trails.clear(); clearSkyPress() }
            frame = 0L
            invalidate()
        }
    var openHouse: (Int) -> Unit = {}
    var onPeriod: (Period) -> Unit = {}

    private var gestureTap = false
    private val gestures = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true
        override fun onLongPress(e: MotionEvent) {
            val x = (e.x-ox)/scale
            val y = (e.y-oy)/scale
            val i = homes.indexOfFirst { abs(x-it.x) < 24 && y >= it.y-34 && y <= it.y+3 }
            if (i >= 0) {
                performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                openHouse(i)
            }
        }
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            gestureTap = true
            return true
        }
    })

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val x = (e.x-ox)/scale
        val y = (e.y-oy)/scale
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                skyPointer = if (!paused && inSky(x, y)) e.getPointerId(0) else MotionEvent.INVALID_POINTER_ID
                if (skyPointer != MotionEvent.INVALID_POINTER_ID) {
                    skyPress.begin(e.eventTime)
                    invalidate()
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val i = e.findPointerIndex(skyPointer)
                if (i >= 0 && !paused) {
                    val px = (e.getX(i)-ox)/scale
                    val py = (e.getY(i)-oy)/scale
                    if (inSky(px, py)) {
                        if (period != Period.NIGHT) drag = (px-90f)*.50f
                        else {
                            val last = trails.lastOrNull()
                            if (last == null || hypot(px-last.x,py-last.y) >= 2f) trails.addLast(Spark(px.toInt(),py.toInt(),now))
                            if (trails.size > 60) trails.removeFirst()
                        }
                    }
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                if (e.getPointerId(e.actionIndex) == skyPointer) {
                    skyPress.release(e.eventTime)
                    skyPointer = MotionEvent.INVALID_POINTER_ID
                    invalidate()
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                clearSkyPress()
                invalidate()
            }
        }
        gestureTap = false
        gestures.onTouchEvent(e)
        if (gestureTap) performClick()
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }

    private fun inSky(x: Float, y: Float): Boolean {
        if (x < 0f || x >= 180f || y < 0f || y >= 83f) return false
        for (i in 1 until skylineX.size) if (x < skylineX[i]) {
            val u = (x-skylineX[i-1]) / (skylineX[i]-skylineX[i-1])
            return y < skylineY[i-1] + (skylineY[i]-skylineY[i-1])*u
        }
        return false
    }

    internal fun previewSky(): Boolean {
        if (paused || skyPointer != MotionEvent.INVALID_POINTER_ID) return false
        val eventTime = android.os.SystemClock.uptimeMillis()
        skyPress.begin(eventTime)
        skyPress.release(eventTime)
        invalidate()
        return true
    }

    private fun clearSkyPress() {
        skyPointer = MotionEvent.INVALID_POINTER_ID
        skyPress.cancel()
    }

    override fun onDetachedFromWindow() {
        clearSkyPress()
        super.onDetachedFromWindow()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) {
            clearSkyPress()
            invalidate()
        }
    }

    fun setPeriod(value: Period) {
        if (period == value) return
        clearSkyPress()
        from = palette()
        fromNight = amount(Period.NIGHT, fromNight)
        fromDusk = amount(Period.AFTERNOON, fromDusk)
        period = value
        transition = if (paused) 1f else 0f
        onPeriod(period)
        invalidate()
    }
    fun isLit(i: Int) = light[i] == 1 || (light[i] == 0 && period == Period.NIGHT)
    fun toggleLight(i: Int) { light[i] = if (isLit(i)) -1 else 1; invalidate() }
    fun sendAnimal(i: Int, visit: Boolean) { trips[i] = Trip(now,visit); invalidate() }
    fun saveState(bundle: Bundle) {
        bundle.putInt("period",period.ordinal)
        bundle.putIntArray("lights",light.copyOf())
        bundle.putBoolean("paused",paused)
        bundle.putFloat("scene_now",now)
        bundle.putFloatArray("scene_trip_starts",FloatArray(trips.size) { trips[it]?.start ?: Float.NaN })
        bundle.putBooleanArray("scene_trip_visits",BooleanArray(trips.size) { trips[it]?.visit ?: false })
    }
    fun restoreState(bundle: Bundle?) {
        if (bundle != null) {
            period=Period.entries[bundle.getInt("period").coerceIn(0,2)]
            bundle.getIntArray("lights")?.takeIf { it.size == 3 }?.copyInto(light)
            now=bundle.getFloat("scene_now",0f).takeIf { it.isFinite() && it >= 0f } ?: 0f
            val starts=bundle.getFloatArray("scene_trip_starts")
            val visits=bundle.getBooleanArray("scene_trip_visits")
            if (starts != null && visits != null && starts.size == trips.size && visits.size == trips.size) {
                for (i in trips.indices) {
                    val start=starts[i]
                    trips[i]=if (start.isFinite() && start >= 0f && start <= now) Trip(start,visits[i]) else null
                }
            }
            paused=bundle.getBoolean("paused")
            from=palettes[period.ordinal].copyOf()
            transition=1f
        }
        onPeriod(period)
        invalidate()
    }
    private fun ease(t: Float) = t.coerceIn(0f,1f).let { it*it*(3f-2f*it) }
    private fun amount(p: Period, initial: Float) = initial+((if(period==p) 1f else 0f)-initial)*ease(transition)
    private fun mix(a: Int,b: Int,f: Float): Int {
        fun channel(s: Int) = (((a shr s) and 255)*(1f-f)+((b shr s) and 255)*f).roundToInt()
        return (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }
    private fun palette() = IntArray(7) { mix(from[it],palettes[period.ordinal][it],ease(transition)) }
    private fun rect(x:Int,y:Int,w:Int,h:Int,rgb:Int,a:Int=255) {
        paint.shader=null
        paint.style=Paint.Style.FILL
        paint.color=(a.coerceIn(0,255) shl 24) or rgb
        world.drawRect(x.toFloat(),y.toFloat(),(x+w).toFloat(),(y+h).toFloat(),paint)
    }
    private fun glow(x:Int,y:Int,r:Int,rgb:Int,a:Int) {
        if(a<=0)return
        paint.color=Color.WHITE
        paint.shader=RadialGradient(x.toFloat(),y.toFloat(),r.toFloat(),
            intArrayOf((a.coerceIn(0,255) shl 24) or rgb,rgb),null,Shader.TileMode.CLAMP)
        world.drawCircle(x.toFloat(),y.toFloat(),r.toFloat(),paint)
        paint.shader=null
    }
    private fun ellipse(x:Int,y:Int,rx:Int,ry:Int,c:Int,a:Int=255) {
        paint.shader=null
        paint.style=Paint.Style.FILL
        paint.color=(a.coerceIn(0,255) shl 24) or c
        world.drawOval(RectF((x-rx).toFloat(),(y-ry).toFloat(),(x+rx+1).toFloat(),(y+ry+1).toFloat()),paint)
    }
    private fun polygon(c:Int,a:Int=255,vararg points:Pair<Int,Int>) {
        if(points.size<3)return
        val path=Path().apply {
            moveTo(points[0].first.toFloat(),points[0].second.toFloat())
            for(i in 1 until points.size) lineTo(points[i].first.toFloat(),points[i].second.toFloat())
            close()
        }
        paint.shader=null
        paint.style=Paint.Style.FILL
        paint.color=(a.coerceIn(0,255) shl 24) or c
        world.drawPath(path,paint)
    }
    private fun pathLine(points:List<Pair<Float,Float>>,c:Int,width:Float) {
        if(points.size<2)return
        val path=Path().apply {
            moveTo(points[0].first,points[0].second)
            for(i in 1 until points.size) lineTo(points[i].first,points[i].second)
        }
        paint.shader=null
        paint.style=Paint.Style.STROKE
        paint.strokeWidth=width
        paint.strokeCap=Paint.Cap.SQUARE
        paint.strokeJoin=Paint.Join.ROUND
        paint.color=c
        world.drawPath(path,paint)
        paint.style=Paint.Style.FILL
    }
    private fun cloud(x:Int,y:Int,s:Int,fill:Int,shade:Int,highlight:Int,alpha:Int) {
        rect(x+3*s,y+5*s,23*s,4*s,shade,alpha)
        rect(x+6*s,y+2*s,7*s,5*s,shade,alpha)
        rect(x+13*s,y,8*s,7*s,shade,alpha)
        rect(x+20*s,y+3*s,7*s,4*s,shade,alpha)
        rect(x+4*s,y+3*s,8*s,4*s,fill,alpha)
        rect(x+11*s,y+1*s,10*s,6*s,fill,alpha)
        rect(x+19*s,y+4*s,8*s,3*s,fill,alpha)
        rect(x+7*s,y+2*s,5*s,2*s,highlight,(alpha*.82f).toInt())
        rect(x+14*s,y+1*s,5*s,2*s,highlight,(alpha*.64f).toInt())
    }
    private fun loadAnimalSprite(id: Int): Bitmap {
        val source = requireNotNull(BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply {
            inScaled = false
        }))
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val cleanDiagonalMatte = id == R.drawable.animal_fox || id == R.drawable.animal_lion
        val matteFloor = if (cleanDiagonalMatte) 175 else 205
        val seen = BooleanArray(pixels.size)
        val queue = IntArray(pixels.size)
        var tail = 0
        fun visit(x: Int, y: Int) {
            if (x !in 0 until w || y !in 0 until h) return
            val i = y * w + x
            if (seen[i]) return
            seen[i] = true
            val c = pixels[i]
            // The source has a white matte plus neutral antialias pixels at its edge.
            // Only the rabbit needs four-way reachability to preserve its pale fur.
            val lo = minOf(Color.red(c), Color.green(c), Color.blue(c))
            val hi = maxOf(Color.red(c), Color.green(c), Color.blue(c))
            if (Color.alpha(c) == 0 || (lo >= matteFloor && hi - lo <= 32)) {
                pixels[i] = Color.TRANSPARENT
                queue[tail++] = i
            }
        }
        for (x in 0 until w) { visit(x, 0); visit(x, h - 1) }
        for (y in 0 until h) { visit(0, y); visit(w - 1, y) }
        var head = 0
        while (head < tail) {
            val i = queue[head++]
            val x = i % w
            val y = i / w
            visit(x - 1, y); visit(x + 1, y); visit(x, y - 1); visit(x, y + 1)
            if (cleanDiagonalMatte) {
                visit(x - 1, y - 1); visit(x + 1, y - 1)
                visit(x - 1, y + 1); visit(x + 1, y + 1)
            }
        }
        // Warm matte in the notch under the fox's hat survives neutral color keying.
        // These coordinates apply only to the supplied fox artwork at its original size.
        if (id == R.drawable.animal_fox && w == 108 && h == 157) {
            for (x in 62..66) pixels[62 * w + x] = Color.TRANSPARENT
        }
        var left = w
        var right = -1
        var top = h
        var bottom = -1
        for (y in 0 until h) for (x in 0 until w) if (Color.alpha(pixels[y * w + x]) != 0) {
            left = min(left, x); right = max(right, x)
            top = min(top, y); bottom = max(bottom, y)
        }
        if (right < left || bottom < top) return source
        return Bitmap.createBitmap(pixels, top * w + left, w, right - left + 1, bottom - top + 1, Bitmap.Config.ARGB_8888)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        scale = min(w / 180f, h / 224f).coerceAtLeast(.01f)
        ox = (w - 180 * scale) / 2f
        oy = (h - 224 * scale) / 2f
        boardBounds.set(ox,oy,ox+180*scale,oy+224*scale)
        upperFrame = null
        lowerFrame = null
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val tick=android.os.SystemClock.uptimeMillis()
        val dt=if(frame>0&&!paused) ((tick-frame)/1000f).coerceIn(0f,.06f) else 0f
        frame=tick
        now+=dt
        transition=(transition+dt/1.4f).coerceAtMost(1f)
        drag*=1f-dt*2f
        val p=palette()
        val n=amount(Period.NIGHT,fromNight)
        val d=amount(Period.AFTERNOON,fromDusk)
        val t=now
        atmosphere.sky(world,t,d,n)
        if(n>0.01f){
            for((x,y,k) in stars){
                val a=((.62f+.24f*sin(t*.55f+k*11))*n*210).toInt()
                rect(x,y,1,1,0xc5d5ed,a)
                if(k>.94f){rect(x-1,y,3,1,0xc5d5ed,a/2);rect(x,y-1,1,3,0xc5d5ed,a/2)}
            }
            glow(143,25,24,0xe6d7b4,(39*n).toInt())
            // Paint only the lit part of the moon; its shadow reveals the actual sky.
            for (my in 17..33) for (mx in 135..151) {
                val litDisk=(mx-143)*(mx-143)+(my-25)*(my-25)<=64
                val inShadow=(mx-147)*(mx-147)*64+(my-22)*(my-22)*49<=3136
                if(litDisk&&!inShadow) {
                    val tint=when {
                        (my==22 && mx in 136..137) || (my==28 && mx in 137..139) -> 0xd1b88e
                        my>=30 -> 0xffecc6
                        else -> 0xf1dfb8
                    }
                    rect(mx,my,1,1,tint,(255*n).toInt())
                }
            }
        }
        if(n<.99f){
            val sx=(137-92*d).toInt()
            val sy=(31+9*d).toInt()
            val sunColor=mix(0xffd49a,0xff927f,d)
            glow(sx,sy,28,sunColor,((1-n)*112).toInt())
            ellipse(sx,sy,9,9,mix(0xffe5b5,0xffb3a5,d),((1-n)*255).toInt())
        }
        drawCloudBank(t,d,n)
        val skyStrength = skyPress.strength(tick)
        if (skyStrength > 0f) {
            val time = skyPress.ageSeconds(tick)
            val sx = (137 - 92*d).toInt()
            val sy = (31 + 9*d).toInt()
            when (period) {
                Period.MORNING -> solarSky.sunrise(world, sx, sy, skyStrength * (1f - n), time)
                Period.AFTERNOON -> solarSky.eclipse(world, sx, sy, skyStrength * d, time)
                Period.NIGHT -> starrySky.draw(world, skyStrength * n, time)
            }
        }
        atmosphere.mountains(world,t,d,n)
        drawGround(p,n)
        atmosphere.ground(world,d,n)
        drawTerrace(p,n)
        drawForest(n,d,t)
        drawPlaza(p,n)
        drawRoads(p)
        drawStairTreads(p,n)
        drawPlazaReflections(n,t)
        lighting.ground(world,t,n,d)
        for(i in listOf(2,0,1)) drawHouse(i,n,d)
        drawLamp(66,177,n)
        drawLamp(114,177,n)
        drawFountain(n,d,t)
        for(i in homes.indices) drawWalker(i,t)
        atmosphere.motes(world,t,d,n)
        while(trails.firstOrNull()?.let { t-it.start>1.5f }==true) trails.removeFirst()
        for(s in trails){
            val a=((1f-(t-s.start)/1.5f)*210).toInt()
            rect(s.x-1,s.y,3,1,0xf2c8dc,a)
            rect(s.x,s.y-1,1,3,0xffe5d7,a)
        }
        val skyTop = atmosphere.top(d,n)
        val frameSky = when (period) {
            Period.NIGHT -> mix(skyTop, 0x081231, skyStrength * n)
            Period.AFTERNOON -> mix(skyTop, 0x392541, skyStrength * d * (90f / 255f))
            Period.MORNING -> skyTop
        }
        val frameEdge = 0x140f25
        canvas.drawColor(0xff140f25.toInt())
        if (oy > 0) {
            paint.color = Color.WHITE
            if (upperFrameColor != frameSky || upperFrame == null) updateUpperFrame(frameSky,frameEdge)
            paint.shader = upperFrame
            canvas.drawRect(ox, 0f, ox+180*scale, oy+1f, paint)
            val bottom = oy+224*scale
            if (height > bottom) {
                if (lowerFrameColor != p[3] || lowerFrame == null) updateLowerFrame(bottom,p[3],frameEdge)
                paint.shader = lowerFrame
                canvas.drawRect(ox, bottom-1f, ox+180*scale, height.toFloat(), paint)
            }
            paint.shader = null
        }
        paint.color=Color.WHITE
        canvas.drawBitmap(board,null,boardBounds,paint)
        if(!paused&&isShown) postInvalidateDelayed(24L)
    }

    private fun updateUpperFrame(color: Int, edge: Int) {
        upperFrameColor = color
        upperFrame = LinearGradient(0f,0f,0f,oy,
            0xff000000.toInt() or edge, 0xff000000.toInt() or color, Shader.TileMode.CLAMP)
    }

    private fun updateLowerFrame(bottom: Float, color: Int, edge: Int) {
        lowerFrameColor = color
        lowerFrame = LinearGradient(0f,bottom,0f,height.toFloat(),
            0xff000000.toInt() or color, 0xff000000.toInt() or edge, Shader.TileMode.CLAMP)
    }

    private fun drawCloudBank(t:Float,d:Float,n:Float) {
        val fill=mix(mix(0xe1e8e5,0xe6b6bf,d*.68f),0x294451,n*.78f)
        val shade=mix(mix(0x9bafbf,0xb2768b,d*.72f),0x172f3a,n*.72f)
        val highlight=mix(mix(0xf8f3e5,0xffd5c9,d*.48f),0x5d7882,n*.64f)
        val far=listOf(Triple(2,20,1),Triple(86,34,1),Triple(148,16,1))
        val near=listOf(Triple(32,52,2),Triple(112,60,1),Triple(169,43,2))
        for((i,c) in far.withIndex()) {
            val x=((c.first+t*(.42f+i*.06f)+220f+drag*.25f)%220f).toInt()-24
            cloud(x,c.second,c.third,fill,shade,highlight,(142-30*n).toInt())
        }
        for((i,c) in near.withIndex()) {
            val x=((c.first-t*(.28f+i*.05f)+220f+drag*.55f)%220f).toInt()-28
            cloud(x,c.second,c.third,fill,shade,highlight,(103-24*n).toInt())
        }
    }

    private fun drawGround(p:IntArray,n:Float) {
        val grass=mix(p[5],0x283850,n*.2f)
        polygon(p[4],255,0 to 111,14 to 114,28 to 110,47 to 116,68 to 112,88 to 117,110 to 111,133 to 116,154 to 111,180 to 115,180 to 224,0 to 224)
        polygon(grass,255,0 to 121,18 to 124,34 to 119,52 to 124,70 to 121,91 to 125,114 to 120,135 to 124,157 to 120,180 to 123,180 to 143,0 to 140)
        pathLine(listOf(0f to 111f,14f to 114f,28f to 110f,47f to 116f,68f to 112f,88f to 117f,110f to 111f,133f to 116f,154f to 111f,180f to 115f),mix(p[2],p[4],.5f),1f)
        val patches=listOf(Triple(8,132,22),Triple(169,128,26),Triple(20,193,17),Triple(159,205,19),Triple(74,137,12),Triple(124,133,14))
        for((x,y,w) in patches) rect(x,y,w,1,mix(grass,0xa0a16f,.16f),100)
    }

    private fun drawRoads(p:IntArray) {
        val edge=mix(p[4],p[6],.42f)
        val path=mix(p[4],p[6],.72f)
        val center=listOf(90f to 126f,90f to 142f,90f to 153f)
        val left=sideApproach(0)
        val right=sideApproach(1)
        val upperLeft=listOf(90f to 151f,76f to 152f,61f to 161f,49f to 176f)
        val upperRight=upperLeft.map { (x,y) -> (180f-x) to y }
        val lower=listOf(49f to 176f,46f to 197f,55f to 209f,72f to 215f,108f to 215f,125f to 209f,134f to 197f,131f to 176f)
        for(points in listOf(center,left,right,upperLeft,upperRight,lower)) {
            pathLine(points,edge,9f)
            pathLine(points,path,5f)
        }
        for(x in listOf(53,58,122,127)) rect(x,207,2,1,mix(path,0xf0c6a6,.18f))
    }

    private fun drawTerrace(p:IntArray,n:Float) {
        val stone=mix(p[6],0x413b59,n*.3f)
        polygon(mix(0x211c31,stone,.35f),255,61 to 117,119 to 117,130 to 134,124 to 147,56 to 147,50 to 134)
        polygon(stone,255,62 to 117,118 to 117,126 to 132,119 to 141,61 to 141,54 to 132)
        rect(56,142,68,2,mix(stone,0x33283f,.4f))
        for(y in 145..151 step 2) {
            val inset=(y-143)*2
            rect(84-inset,y,12+inset*2,1,mix(stone,0xe0c6a7,.12f))
        }
        rect(58,132,3,10,mix(stone,0xe2c9a7,.17f))
        rect(119,132,3,10,mix(stone,0x312c43,.25f))
    }

    private fun drawStairTreads(p:IntArray,n:Float) {
        val stone=mix(p[6],0x413b59,n*.3f)
        for(y in 145..151 step 2) {
            rect(78,y,5,1,mix(stone,0xe0c6a7,.2f))
            rect(97,y,5,1,mix(stone,0x312c43,.3f))
        }
    }

    private fun drawForest(n:Float,d:Float,t:Float) {
        val trunk=mix(0x624b49,0x293f47,n*.58f)
        val low=mix(mix(0x294e44,0x503b50,d),0x173a48,n)
        val mid=mix(mix(0x4c7655,0x805763,d),0x28545a,n)
        val high=mix(mix(0x82a066,0xba816d,d),0x47787a,n)
        val trees=listOf(
            Triple(7,145,1),Triple(19,125,0),Triple(13,177,0),Triple(24,202,0),
            Triple(174,142,1),Triple(161,123,0),Triple(168,181,0),Triple(156,204,0)
        )
        for((x,y,size) in trees) {
            val s=if(size==1)2 else 1
            val trunkY=y+3*s
            rect(x-2*s,trunkY,4*s,4*s,trunk)
            rect(x-1*s,trunkY+3*s,3*s,5*s,trunk)
            rect(x-2*s,trunkY+7*s,4*s,5*s,trunk)
            rect(x-3*s,trunkY+5*s,2*s,5*s,mix(trunk,0x8a6351,.22f))
            pathLine(listOf(x.toFloat() to (trunkY+4*s).toFloat(),(x-5*s).toFloat() to (y+1*s).toFloat()),trunk,2f)
            pathLine(listOf(x.toFloat() to (trunkY+4*s).toFloat(),(x+6*s).toFloat() to (y+2*s).toFloat()),trunk,2f)
            pathLine(listOf((x-1*s).toFloat() to (trunkY+12*s).toFloat(),(x-5*s).toFloat() to (trunkY+14*s).toFloat()),trunk,1.5f)
            pathLine(listOf((x+1*s).toFloat() to (trunkY+12*s).toFloat(),(x+5*s).toFloat() to (trunkY+14*s).toFloat()),trunk,1.5f)
            ellipse(x,y,8*s,5*s,low)
            ellipse(x-4*s,y-4*s,6*s,6*s,mid)
            ellipse(x+4*s,y-3*s,6*s,7*s,high)
            ellipse(x,y-8*s,6*s,6*s,mix(mid,high,.45f))
            ellipse(x-7*s,y-2*s,3*s,3*s,mix(mid,high,.35f))
            ellipse(x+7*s,y-3*s,3*s,3*s,mix(high,0xa3a779,.2f))
            rect(x-6*s,y-4*s,3*s,2*s,mix(high,0xa3a779,.22f),(95+35*n).toInt())
            rect(x+2*s,y-10*s,3*s,2*s,mix(high,0xb3a67a,.18f),(85+30*n).toInt())
            val leafGlow=mix(high,mix(0xcad087,0xffc495,d),(1f-n)*.64f)
            val deepLeaf=mix(low,mid,.58f)
            rect(x-9*s,y-5*s,4*s,2*s,mid)
            rect(x-7*s,y-8*s,4*s,2*s,high)
            rect(x-5*s,y-11*s,5*s,2*s,high)
            rect(x-4*s,y-12*s,3*s,s,leafGlow,146)
            rect(x,y-13*s,4*s,s,high)
            rect(x+4*s,y-8*s,5*s,2*s,high)
            rect(x+7*s,y-6*s,3*s,2*s,mix(high,mid,.38f))
            rect(x+4*s,y+1*s,4*s,2*s,deepLeaf)
            rect(x-7*s,y+2*s,5*s,2*s,deepLeaf)
            rect(x-2*s,y-4*s,3*s,s,leafGlow,130)
            rect(x+4*s,y-5*s,3*s,s,leafGlow,125)
            rect(x-7*s,y-7*s,2*s,s,leafGlow,177)
            rect(x-4*s,y-2*s,2*s,s,deepLeaf,181)
            rect(x+3*s,y-2*s,3*s,s,deepLeaf,161)
            val shimmer=((.5f+.5f*sin(t*.66f+x))*72*(1-n*.44f)).toInt()
            rect(x-3*s,y-11*s,2*s,s,leafGlow,shimmer)
            rect(x+4*s,y-7*s,s,s,leafGlow,shimmer/2)
            rect(x-2*s,y+8*s,s,5*s,mix(trunk,0xc98f66,.35f))
            rect(x+s,y+11*s,s,4*s,mix(trunk,0x283446,.35f))
            val leafShadow=mix(mid,0x153e46,.42f)
            for((dx,dy) in listOf(-7 to -6,-4 to -10,-1 to -12,2 to -10,5 to -7,7 to -5)) {
                rect(x+dx*s,y+dy*s,2*s,s,leafGlow,178)
                rect(x+(dx-1)*s,y+(dy+1)*s,s,s,leafGlow,123)
            }
            for((dx,dy) in listOf(-6 to 1,-2 to -2,1 to 2,4 to 0,7 to -2))
                rect(x+dx*s,y+dy*s,2*s,s,leafShadow,165)
            ellipse(x,y+5*s,8*s,2*s,0x47756d,(22*n).toInt())
        }
        for((x,y) in listOf(28 to 184,152 to 171,21 to 215,163 to 217)) {
            ellipse(x,y,7,3,mix(low,0x9a876e,.22f))
            ellipse(x-3,y-2,4,4,mid)
            ellipse(x+2,y-3,4,4,high)
        }
    }

    private fun drawPlaza(p:IntArray,n:Float) {
        val base=mix(p[6],0x393850,n*.35f)
        val rim=mix(base,0x5e5664,.45f)
        polygon(mix(0x242033,base,.4f),255,51 to 151,129 to 151,139 to 163,139 to 190,128 to 204,52 to 204,41 to 190,41 to 163)
        polygon(rim,255,51 to 151,129 to 151,137 to 164,137 to 189,127 to 201,53 to 201,43 to 189,43 to 164)
        polygon(base,255,53 to 154,127 to 154,134 to 165,134 to 188,125 to 197,55 to 197,46 to 188,46 to 165)
        val tileShade=mix(base,0x342f49,.27f)
        val tileLip=mix(base,0xfad8b1,.23f)
        for (row in 0..5) {
            val y=158+row*6
            val start=if(row==0||row==5) 54 else 48
            val end=180-start
            val shift=(row%2)*4
            for (x in start+shift until end-6 step 8) {
                rect(x,y,6,1,tileLip,96)
                rect(x+6,y+1,1,3,tileShade,112)
                if((x+row)%3==0) rect(x+2,y+3,2,1,tileLip,57)
            }
        }
        rect(55,154,70,1,mix(rim,0xf1d3ae,.24f))
        rect(54,198,72,1,mix(base,0x211f36,.28f))
        for((x,y,w) in listOf(Triple(63,163,16),Triple(101,163,16),Triple(56,185,20),Triple(104,185,20),Triple(70,192,14),Triple(96,192,14))) {
            rect(x,y,w,1,mix(base,0xf1d6b8,.12f))
            rect(x+2,y+2,w-4,1,mix(base,0x282538,.17f))
        }
        for((x,y) in listOf(69 to 159,111 to 159,51 to 184,129 to 184,76 to 195,104 to 195))
            rect(x,y,2,1,mix(base,0x332b40,.28f))
    }

    private fun drawPlazaReflections(n:Float,t:Float) {
        if (n <= .01f) return
        // Only reflect in the polished stones, underneath the objects that cast the light.
        for (lamp in 0..1) {
            val x=if (lamp==0) 66 else 114
            val thin=mix(0xb7896e,0xffcd95,.5f)
            val shimmer=.86f+.14f*sin(t*1.7f+lamp*1.3f)
            ellipse(x,184,12,8,0xb4735f,(28*n).toInt())
            ellipse(x,182,8,5,0xe6a56c,(28*n).toInt())
            for (row in 0..5) {
                val dx=if (row%2==0) -1 else 1
                val w=10-row
                val a=((71-8*row)*n*shimmer).toInt()
                rect(x-w/2+dx,182+row*2,w,1,thin,a)
            }
        }
        // The fountain has a cool spill distinct from the warmer lamps.
        ellipse(90,189,22,5,0x79b7ca,(29*n).toInt())
        rect(78,190,12,1,0x91b8c7,(39*n).toInt())
        rect(93,192,9,1,0x9acce0,(34*n).toInt())
    }

    private fun drawLamp(x:Int,y:Int,n:Float) {
        glow(x,y-11,13,0xffbd76,(76*n).toInt())
        ellipse(x,y+2,7,3,0x242238)
        rect(x-5,y,10,2,0x51485a)
        rect(x-3,y-2,6,2,0x8c7869)
        rect(x-1,y-15,2,14,0x44384a)
        rect(x-4,y-15,8,2,0x554657)
        rect(x-3,y-21,6,6,0x3e3548)
        rect(x-2,y-20,4,4,mix(0x667091,0xffcd8e,n),(80+145*n).toInt())
        rect(x-3,y-22,6,1,0x625060)
        rect(x-2,y-24,4,2,0x74605e)
        glow(x,y-18,8,0xffbd76,(110*n).toInt())
        rect(x-4,y+5,8,1,0xcba981,(54*n).toInt())
    }

    private fun drawHouse(i:Int,n:Float,d:Float) {
        val h=homes[i];val (x,y)=h
        val lit=if(light[i]==0)n else if(isLit(i))1f else 0f
        val wall=mix(mix(0xe5c5a0,0xc98e91,d),0x51475f,n)
        val roof=mix(h.roof,0x333252,n*.62f)
        val trim=mix(0x704b49,0x2b2c46,n*.5f)
        ellipse(x+2,y+2,23,5,0x222033,150)
        rect(x-19,y-23,38,23,trim)
        rect(x-17,y-22,34,20,wall)
        rect(x+12,y-21,5,19,mix(wall,0x312a43,.38f))
        rect(x-17,y-7,34,2,mix(wall,0xf1d3b0,.19f))
        rect(x-20,y-4,41,3,trim)
        rect(x-19,y-1,38,1,mix(trim,0xc9a37f,.35f))

        if(i==2) {
            for(r in 0..9) {
                val half=8+r*2
                rect(x-half,y-43+r,half*2,1,mix(roof,0x231f38,r/14f))
                if(r==2 || r==5 || r==8) {
                    rect(x-half+3,y-42+r,5,1,mix(h.roof,0xffc594,.38f))
                    rect(x+half-8,y-42+r,5,1,mix(h.roof,0xffc594,.38f))
                }
            }
            rect(x-24,y-34,48,2,trim)
            for(r in 0..6) {
                val half=6+r*2
                rect(x-half,y-49+r,half*2,1,mix(roof,0x28253f,r/10f))
            }
            rect(x-18,y-43,36,2,trim)
            rect(x-2,y-52,4,4,mix(h.roof,0xe0b28a,.35f))
        } else if(i==0) {
            for(r in 0..15) {
                val half=5+r
                rect(x-half,y-39+r,half*2,1,mix(roof,0x241f36,r/22f))
                if(r%4==1) {
                    rect(x-half+3,y-38+r,5,1,mix(h.roof,0xffc98d,.28f))
                    rect(x+half-8,y-38+r,5,1,mix(h.roof,0xffc98d,.28f))
                }
            }
            rect(x-22,y-24,44,2,trim)
            rect(x-2,y-40,4,2,mix(h.roof,0xf2c7a2,.32f))
        } else {
            val roofWidths=intArrayOf(7,10,14,18,21,22,22,21,20,19,19,20,21)
            for(r in 0..12) {
                val half=roofWidths[r]
                rect(x-half,y-37+r,half*2,1,mix(roof,0x27243d,r/18f))
                if(r%3==0) {
                    rect(x-half+4,y-36+r,6,1,mix(h.roof,0xe4c3a5,.24f))
                    rect(x+half-10,y-36+r,6,1,mix(h.roof,0xe4c3a5,.24f))
                }
            }
            rect(x-23,y-24,46,2,trim)
            rect(x-19,y-22,38,1,mix(h.roof,0xb4a1b7,.25f))
        }
        if(i==2) {
            rect(x-11,y-33,22,10,wall)
            rect(x-11,y-33,22,1,trim)
            rect(x-3,y-31,6,6,0x282537)
            rect(x-2,y-30,4,4,mix(0x68758b,0xffd49a,lit))
            glow(x,y-28,8,0xffbd76,(49*lit).toInt())
        }
        val facing=mix(wall,0xffd3a6,.29f+.16f*d)
        val weathered=mix(wall,trim,.38f)
        for (row in 0..3) {
            val yy=y-21+row*5
            rect(x-16,yy,31,1,weathered,113)
            rect(x-16+(row%2)*3,yy+1,10,1,facing,102)
            rect(x+6-(row%2)*3,yy+1,9,1,facing,82)
        }
        rect(x-17,y-20,1,14,facing)
        rect(x+11,y-20,1,14,weathered)
        rect(x-16,y-20,32,1,facing)
        for(wx in listOf(x-13,x+7)) {
            rect(wx-1,y-17,8,9,0x282537)
            rect(wx,y-16,6,7,mix(0x66758a,0xffd49a,lit))
            rect(wx+2,y-16,1,7,mix(0x393647,0x8a6054,lit))
            rect(wx,y-13,6,1,mix(0x393647,0x8a6054,lit))
            rect(wx-2,y-18,10,1,trim)
            rect(wx-2,y-8,10,1,facing)
            rect(wx+3,y-15,2,1,mix(0xabc5c8,0xffe6a8,lit),145)
            rect(wx+4,y-14,1,1,mix(0x97b4ca,0xffd279,lit),119)
            glow(wx+3,y-12,9,0xffbd76,(77*lit).toInt())
        }
        rect(x-4,y-13,9,14,0x30273a)
        rect(x-3,y-12,7,13,0x775044)
        rect(x-2,y-11,4,11,mix(0x95664e,0x473d56,n*.72f))
        rect(x-1,y-10,1,8,mix(0xc68a61,0x7d6471,n*.55f))
        rect(x+2,y-6,1,1,0xffd08a)
        rect(x-6,y+1,12,1,mix(wall,0x302d46,.42f))
        for(bx in listOf(x-19,x+14)) {
            rect(bx,y-2,5,2,0x514b55)
            rect(bx+1,y-4,3,2,mix(0x52785b,0x38445b,n*.45f))
            rect(bx,y-5,2,2,mix(0x789568,0x5a5878,n*.42f))
            rect(bx+3,y-6,2,2,mix(0x68855f,0x444767,n*.42f))
        }
        val a=(245*lit).toInt()
        rect(x-11,y-26,22,1,h.neon,a)
        rect(x-8,y-25,16,1,h.neon,a/3)
        glow(x,y-26,15,h.neon,(73*lit).toInt())
    }

    private fun drawFountain(n:Float,d:Float,t:Float){
        glow(90,177,25,0x77c9d1,(53*n).toInt())
        ellipse(90,184,19,6,0x393247)
        rect(76,181,28,4,0x776b70)
        rect(79,180,22,2,0xc0a991)
        ellipse(90,177,17,7,0x5a5362)
        ellipse(90,175,14,5,mix(0x8caaac,0x596a91,n*.55f))
        rect(83,174,14,1,mix(0xc8d7c5,0x92b7c8,n*.5f),(105+35*sin(t*.75f)).toInt())
        rect(86,176,8,1,mix(0xe1d6bd,0x9ac4d1,n*.65f),(100+38*sin(t*.75f+1)).toInt())
        // Perspective compresses the ripple bands; the stone rim stays outside the water.
        for (row in 0..4) {
            val y=173+row
            val wave=.5f+.5f*sin(t*1.55f-row*.9f)
            val x=79+row*3+(wave*3).toInt()
            val tint=mix(0xcfe3d9,0xa7d9e3,n*.8f)
            rect(x,y,3+(4*wave).toInt(),1,tint,(35+65*wave+26*n).toInt())
        }
        if(n>.01f) {
            rect(79,175,5,1,0xe5ac80,(68*n).toInt())
            rect(96,176,5,1,0xf1c495,(65*n).toInt())
            rect(85,178,8,1,0x9cd6e0,((58+36*sin(t*1.3f))*n).toInt())
        }
        val warmWater=mix(mix(0xaadbc8,0xffbc91,d),0x79bfd5,n)
        for (i in 0..4) {
            val step=(.5f+.5f*sin(t*1.3f-i*.46f))
            val dx=4+i+(step*2).toInt()
            val yy=171+i
            rect(90-dx,yy,2+i/2,1,warmWater,(38+85*step).toInt())
            rect(90+dx-2,yy+1,2+i/2,1,warmWater,(33+74*step).toInt())
        }
        rect(83,180,13,1,mix(0xcec0a3,0x71809a,n),166)
        rect(88,161,4,14,0x716a70)
        rect(86,160,8,2,0x9e8d83)
        rect(84,158,12,2,0x81787a)
        rect(87,156,6,2,0xaca092)
        for(j in 0..5) {
            val x=87+((j*5+t*.45f).toInt()%7)
            val y=166+(j%3)*3
            rect(x,y,2,1,mix(0xc1dbd0,0x8cc9d3,n*.45f),(90+j*8).coerceAtMost(145))
        }
        if(n>.2f) {
            rect(89,170,2,1,0x89d7dd,(n*175).toInt())
            rect(94,179,2,1,0x89d7dd,(n*135).toInt())
        }
    }

    private fun sideApproach(side:Int):List<Pair<Float,Float>> =
        if(side==0) listOf(32f to 159f,42f to 162f,49f to 176f)
        else listOf(148f to 159f,138f to 162f,131f to 176f)

    private fun routePoints(from:Int,to:Int):List<Pair<Float,Float>> {
        val start=homes[from].let { it.x.toFloat() to (it.y+1f) }
        val end=homes[to].let { it.x.toFloat() to (it.y+1f) }
        if(from==2 || to==2) {
            val side=if(from==2)to else from
            val via=if(side==0) listOf(90f to 151f,76f to 152f,61f to 161f,49f to 176f)
                else listOf(90f to 151f,104f to 152f,119f to 161f,131f to 176f)
            return if(from==2) listOf(start)+via.dropLast(1)+sideApproach(side).asReversed() else sideApproach(side)+via.asReversed().drop(1)+listOf(end)
        }
        val bypass=listOf(49f to 176f,46f to 197f,55f to 209f,72f to 215f,108f to 215f,125f to 209f,134f to 197f,131f to 176f)
        return sideApproach(from)+(if(from==0)bypass else bypass.asReversed()).drop(1).dropLast(1)+sideApproach(to).asReversed()
    }

    private fun samplePath(points:List<Pair<Float,Float>>,fraction:Float):Pair<Float,Float> {
        val lengths=FloatArray(points.size-1)
        var total=0f
        for(i in lengths.indices) {
            val dx=points[i+1].first-points[i].first
            val dy=points[i+1].second-points[i].second
            lengths[i]=sqrt(dx*dx+dy*dy)
            total+=lengths[i]
        }
        var remaining=total*fraction.coerceIn(0f,1f)
        for(i in lengths.indices) {
            if(remaining<=lengths[i] || i==lengths.lastIndex) {
                val f=if(lengths[i]==0f)0f else remaining/lengths[i]
                return (points[i].first+(points[i+1].first-points[i].first)*f) to
                    (points[i].second+(points[i+1].second-points[i].second)*f)
            }
            remaining-=lengths[i]
        }
        return points.last()
    }

    private fun pathFacesRight(points:List<Pair<Float,Float>>,fraction:Float):Boolean {
        val lengths=FloatArray(points.size-1)
        var total=0f
        for(i in lengths.indices) {
            val dx=points[i+1].first-points[i].first
            val dy=points[i+1].second-points[i].second
            lengths[i]=sqrt(dx*dx+dy*dy)
            total+=lengths[i]
        }
        var remaining=total*fraction.coerceIn(0f,1f)
        for(i in lengths.indices) {
            if(remaining<=lengths[i] || i==lengths.lastIndex)
                return points[i+1].first>=points[i].first
            remaining-=lengths[i]
        }
        return true
    }

    private fun drawWalker(i:Int,t:Float){
        val h=homes[i]
        var trip=trips[i]
        val onset=if(period==Period.NIGHT)5f else 2f
        if (trip != null && trip.visit && t >= trip.start + 3.5f) {
            // A completed visit stays indoors until the next complete routine can begin.
            val phaseOffset=i*5f
            val phaseAtEnd=trip.start+3.5f+phaseOffset-onset
            val nextStart=(floor(phaseAtEnd/22f)+1f)*22f+onset-phaseOffset
            if (t < nextStart) return
            trips[i]=null
            trip=null
        }
        val f:Float
        val path:List<Pair<Float,Float>>
        var moving=false
        if(trip!=null) {
            f=((t-trip.start)/3.5f).coerceIn(0f,1f)
            path=if(trip.visit) routePoints(i,(i+1)%3)
                else listOf(h.x.toFloat() to (h.y+1f),h.x.toFloat() to (h.y+7f),(h.x+12f) to (h.y+12f))
            moving=f<1f
        }else{
            val phase=(t+i*5f)%22
            if(phase<onset||phase>=onset+9f)return
            f=(phase-onset)/9f
            path=if(period==Period.NIGHT) routePoints((i+1)%3,i) else routePoints(i,(i+1)%3)
            moving=true
        }
        val (px,py)=samplePath(path,ease(f))
        val x=px.roundToInt()
        val y=py.roundToInt()
        val facingRight=pathFacesRight(path,ease(f))
        val pose=if(moving) ((t*7f).toInt() and 3) else 0
        ellipse(x,y+1,5,2,0x29263a,150)
        paint.color=Color.WHITE
        if(!facingRight) {
            world.save()
            world.scale(-1f,1f,x.toFloat(),0f)
        }
        val sprite = sprites[i]
        // One source pose: keep the feet on the path and add a small squash when moving.
        val baseHeight = 25
        val spriteWidth = (baseHeight * sprite.width.toFloat() / sprite.height).roundToInt()
        val spriteHeight = if (moving && (pose == 1 || pose == 3)) baseHeight - 1 else baseHeight
        val left = x - spriteWidth / 2
        world.drawBitmap(sprite, null, Rect(left, y - spriteHeight, left + spriteWidth, y), paint)
        if(!facingRight)world.restore()
    }
}
