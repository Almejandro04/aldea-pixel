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
    private val homes = listOf(House(40,143,0xb54766,0xff5bb0), House(138,141,0x438389,0x72ecff), House(90,110,0x8060ac,0xffbe79))
    private val paint = Paint().apply { isFilterBitmap = false }
    private val board = Bitmap.createBitmap(180,224,Bitmap.Config.ARGB_8888)
    private val world = Canvas(board)
    private val palettes = arrayOf(
        intArrayOf(0x649dc9,0xf5e4be,0x6b9c8a,0x4d7967,0xb7aa81),
        intArrayOf(0x503567,0xffad88,0x9a687e,0x62606a,0xb38576),
        intArrayOf(0x130d28,0x43274f,0x332246,0x25273e,0x44364e))
    private val rng = Random(27)
    private val stars = List(56) { Triple(rng.nextInt(180), rng.nextInt(83), rng.nextFloat()) }
    private val grass = List(310) { Triple(rng.nextInt(180), rng.nextInt(94)+130, rng.nextInt(3)) }
    private val trails = ArrayDeque<Spark>()
    private val trips = arrayOfNulls<Trip>(3)
    private val light = IntArray(3)
    private var from = palettes[0].copyOf()
    private var transition = 1f
    private var fromNight = 0f
    private var fromDusk = 0f
    private var now = 0f
    private var frame = 0L
    private var drag = 0f
    private var heldSky = false
    private var scale = 1f
    private var ox = 0f
    private var oy = 0f
    var period = Period.MORNING
        private set
    var paused = !android.animation.ValueAnimator.areAnimatorsEnabled()
        set(value) {
            field = value
            if (value) { transition = 1f; trails.clear() }
            frame = 0L
            invalidate()
        }
    var openHouse: (Int) -> Unit = {}
    var onPeriod: (Period) -> Unit = {}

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
        override fun onSingleTapUp(e: MotionEvent) = performClick()
    })

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val x = (e.x-ox)/scale
        val y = (e.y-oy)/scale
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> heldSky = x in 0f..179f && y in 0f..83f
            MotionEvent.ACTION_MOVE -> if (heldSky && y in 0f..84f && x in 0f..179f && !paused) {
                if (period != Period.NIGHT) drag = (x-90f)*.50f
                else {
                    val last = trails.lastOrNull()
                    if (last == null || hypot(x-last.x,y-last.y) >= 2f) trails.addLast(Spark(x.toInt(),y.toInt(),now))
                    if (trails.size > 60) trails.removeFirst()
                }
                invalidate()
            }
        }
        gestures.onTouchEvent(e)
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }

    fun setPeriod(value: Period) {
        if (period == value) return
        from = palette()
        fromNight = amount(Period.NIGHT, fromNight)
        fromDusk = amount(Period.AFTERNOON, fromDusk)
        period = value
        transition = if (paused) 1f else 0f
        light.fill(0)
        trips.fill(null)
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
    }
    fun restoreState(bundle: Bundle?) {
        if (bundle != null) {
            period=Period.entries[bundle.getInt("period").coerceIn(0,2)]
            bundle.getIntArray("lights")?.takeIf { it.size == 3 }?.copyInto(light)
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
    private fun palette() = IntArray(5) { mix(from[it],palettes[period.ordinal][it],ease(transition)) }
    private fun rect(x:Int,y:Int,w:Int,h:Int,rgb:Int,a:Int=255) {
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
    private fun diamond(x:Int,y:Int,rx:Int,ry:Int,c:Int,a:Int=255) {
        for(d in -ry..ry){val w=rx-rx*abs(d)/ry;rect(x-w,y+d,2*w+1,1,c,a)}
    }
    private fun orb(x:Int,y:Int,r:Int,c:Int,a:Int) {
        for(d in -r..r){val w=sqrt((r*r-d*d).toFloat()).toInt();rect(x-w,y+d,2*w+1,1,c,a)}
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
        for(y in 0..223) rect(0,y,180,1,mix(p[0],p[1],(y/117f).coerceAtMost(1f)))
        if(n>0f){
            for((x,y,k) in stars){
                val a=((.52f+.35f*sin(t*1.7f+k*21))*n*255).toInt()
                rect(x,y,1,1,0xffdcf6,a)
                if(k>.94f){rect(x-1,y,3,1,0xffdcf6,a/2);rect(x,y-1,1,3,0xffdcf6,a/2)}
            }
            glow(133,35,26,0xe890ff,(80*n).toInt())
            orb(133,35,10,0xffd9ed,(255*n).toInt())
            orb(137,31,9,mix(p[0],p[1],.27f),(255*n).toInt())
        }
        if(n<1){
            val sx=(45+91*d).toInt();val sy=(34+32*d).toInt()
            glow(sx,sy,29,0xffcc7d,((1-n)*116).toInt())
            orb(sx,sy,10,0xffe5b3,((1-n)*255).toInt())
        }
        for(i in 0..4){
            val x=((i*43+t*(1.1f+i*.2f)+drag+240)%240).toInt()-28
            val y=19+i*9; val cc=mix(0xffe9ca,0x9a7cae,n)
            rect(x,y+2,23,3,cc,(140-76*n).toInt())
            rect(x+5,y,12,2,cc,(125-68*n).toInt())
            rect(x+16,y+5,13,2,cc,(96-50*n).toInt())
        }
        for(x in 0..179){
            val back=(88-14*sin(x*.045)-9*cos(x*.094)).toInt()
            rect(x,back,1,224-back,p[2])
            val front=(106-10*sin(x*.082+1)-7*cos(x*.051)).toInt()
            rect(x,front,1,224-front,p[3])
        }
        for(x in 3..178 step 5){
            val y=(106-10*sin(x*.082+1)-7*cos(x*.051)).toInt()
            val k=4+(x*37)%10
            diamond(x,y+4-k/2,k/3,k,mix(p[3],0x162738,.31f))
        }
        for((x,y,k) in grass) rect(x,y,1+k%2,1,mix(p[3],if(k==0)p[2] else 0x181a30,.28f))
        diamond(90,167,82,42,mix(p[4],0x201628,.49f))
        diamond(90,164,77,37,p[4])
        diamond(90,164,64,29,mix(p[4],0xffbaaa,.08f))
        for(y in 134..197 step 4) for(x in (11+y%4)..170 step 7)
            if(abs(x-90)/76f+abs(y-164)/36f<.94f){
                rect(x,y,4,1,mix(p[4],0xf9c1aa,.16f))
                rect(x,y+2,5,1,mix(p[4],0x201a34,.24f))
            }
        for(i in homes.indices){
            val h=homes[i]
            val brightness=if(light[i]==0)n else if(isLit(i))1f else 0f
            if(brightness>0f) for(j in 6 downTo 1)
                diamond(h.x+(h.x-90)/7,h.y+13,6+j*3,2+j*2,h.neon,(brightness*(40-j*5)).toInt())
            if(d>.01f) diamond(h.x+19,h.y+5,24,4,0x251629,(105*d).toInt())
        }
        for(i in listOf(2,0,1)) drawHouse(i,n,d)
        for((x,y) in listOf(11 to 140,20 to 159,166 to 122,164 to 151,15 to 188,167 to 197,42 to 207,136 to 209)){
            rect(x-1,y,3,6,mix(0x744e42,0x2a223e,n))
            diamond(x,y-3,6,6,mix(0x366953,0x292549,n))
            diamond(x-1,y-7,5,5,mix(0x6a966b,0x42365f,n))
            rect(x-3,y-7,3,1,mix(0x9abc83,0x6f527c,n))
        }
        drawFountain(n,t)
        for((x,y,hue) in listOf(Triple(54,174,0xff82bb),Triple(126,179,0x85ecff))){
            glow(x,y,22,hue,(74*n).toInt())
            rect(x,y-12,1,13,mix(0x594451,0x302643,n))
            rect(x-2,y-13,5,3,mix(0xa48d76,hue,n))
            glow(x,y-11,13,hue,(90*n).toInt())
        }
        for(i in homes.indices) drawWalker(i,t)
        while(trails.firstOrNull()?.let { t-it.start>1.5f }==true) trails.removeFirst()
        for(s in trails){
            val a=((1f-(t-s.start)/1.5f)*210).toInt()
            rect(s.x-1,s.y,3,1,0xf8bfff,a)
            rect(s.x,s.y-1,1,3,0xffefff,a)
        }
        scale=min(width/180f,height/224f).coerceAtLeast(.01f)
        ox=(width-180*scale)/2f
        oy=(height-224*scale)/2f
        val frameEdge = 0x140f25
        canvas.drawColor(0xff140f25.toInt())
        if (oy > 0) {
            paint.color = Color.WHITE
            paint.shader = LinearGradient(0f, 0f, 0f, oy,
                intArrayOf(0xff000000.toInt() or frameEdge, 0xff000000.toInt() or p[0]), null, Shader.TileMode.CLAMP)
            canvas.drawRect(ox, 0f, ox+180*scale, oy, paint)
            val bottom = oy+224*scale
            if (height > bottom) {
                paint.shader = LinearGradient(0f, bottom, 0f, height.toFloat(),
                    intArrayOf(0xff000000.toInt() or p[3], 0xff000000.toInt() or frameEdge), null, Shader.TileMode.CLAMP)
                canvas.drawRect(ox, bottom, ox+180*scale, height.toFloat(), paint)
            }
            paint.shader = null
        }
        paint.color=Color.WHITE
        canvas.drawBitmap(board,null,RectF(ox,oy,ox+180*scale,oy+224*scale),paint)
        if(!paused&&isShown) postInvalidateDelayed(24L)
    }

    private fun drawHouse(i:Int,n:Float,d:Float) {
        val h=homes[i];val (x,y)=h
        val lit=if(light[i]==0)n else if(isLit(i))1f else 0f
        val wall=mix(mix(0xe6c097,0xc48a83,d),0x50415f,n)
        val roof=mix(h.roof,0x352448,n*.65f)
        diamond(x+3,y+2,22,6,0x19192c,128)
        rect(x-19,y-20,39,23,0x221b30)
        rect(x-17,y-19,31,20,wall)
        rect(x+14,y-19,4,20,mix(wall,0x241933,.45f))
        rect(x-17,y-7,31,1,mix(wall,0x2f2036,.30f))
        for(r in 0..13){
            val half=6+r
            rect(x-half,y-33+r,2*half+2,1,mix(roof,0x2a1735,r/30f))
            if(r%3==0)rect(x-half+2,y-33+r,2*half-3,1,mix(roof,0xffdae0,.19f))
        }
        rect(x-20,y-19,42,2,0x241b33)
        rect(x-3,y-11,7,12,0x2c2136)
        rect(x-1,y-9,4,9,mix(0x865445,0x45304a,n))
        rect(x+2,y-4,1,1,0xf4a86b)
        rect(x-5,y+1,11,2,mix(wall,0x333048,.5f))
        for(wx in listOf(x-13,x+7)){
            rect(wx-1,y-14,7,8,0x2b2137)
            rect(wx,y-13,5,6,mix(0x596778,0xffdfae,lit))
            rect(wx+2,y-13,1,6,mix(0x343545,0xaf674e,lit))
            rect(wx,y-11,5,1,mix(0x343545,0xaf674e,lit))
            glow(wx+2,y-10,9,0xffab73,(89*lit).toInt())
        }
        val a=(245*lit).toInt()
        rect(x-14,y-19,28,1,h.neon,a)
        rect(x-12,y-18,25,1,h.neon,a/3)
        glow(x,y-18,22,h.neon,(117*lit).toInt())
    }

    private fun drawFountain(n:Float,t:Float){
        glow(90,171,31,0x61e9ff,(75*n).toInt())
        diamond(90,174,27,10,0x211830,165)
        diamond(90,170,25,10,mix(0xc9afa6,0x71516f,n))
        diamond(90,169,22,8,mix(0x548e9d,0x283361,n))
        for(j in 0..10){
            val y=163+j
            val w=(9-abs(y-169)).coerceAtLeast(1)
            val shift=(sin(t*2.1f+j*.9f)*3).toInt()
            rect(90-w+shift,y,w*2,1,mix(0xb4e1dc,if(j%2==0)0xff74c7 else 0x72f1ff,n),(108+63*sin(t*2+j)).toInt())
        }
        rect(88,158,5,10,mix(0xc4b1b0,0x78648a,n))
        diamond(90,158,7,3,mix(0xd3c5c0,0x8194ab,n))
        for(j in 0..8){
            val f=(t*.84f+j/9f)%1f
            val x=(90+sin(j*12.4f)*f*11).toInt()
            val y=(158-36*f+47*f*f).toInt()
            rect(x,y,1,2,mix(0xf1f1d4,0xb5f8ff,n),195)
        }
    }

    private fun drawWalker(i:Int,t:Float){
        val h=homes[i];val dst=homes[(i+1)%3]
        val trip=trips[i]
        val f:Float;val x2:Int;val y2:Int
        var startX=h.x; var startY=h.y+3
        if(trip!=null){
            f=if(paused)1f else ((t-trip.start)/3.5f).coerceIn(0f,1f)
            if(trip.visit&&f>=1f)return
            x2=if(trip.visit)dst.x else h.x+12
            y2=if(trip.visit)dst.y+3 else h.y+15
        }else{
            val phase=(t+i*5f)%22
            val onset=if(period==Period.NIGHT)5f else 2f
            if(phase<onset||phase>=onset+9f)return
            f=(phase-onset)/9f
            if(period==Period.NIGHT) { startX=dst.x; startY=dst.y+3; x2=h.x; y2=h.y+3 }
            else { x2=dst.x; y2=dst.y+3 }
        }
        val k=ease(f)
        val x=(startX+(x2-startX)*k).roundToInt()
        val y=(startY+(y2-startY)*k+sin(k*PI).toFloat()*19).roundToInt()
        val b=if(!paused && f<1f && (t*7).toInt()%2==1)1 else 0
        val c=intArrayOf(0xf39361,0xf7dce8,0x9c9cd3)[i]
        val shadow=0x2d233b
        diamond(x,y+1,5,2,shadow,140)
        rect(x-4,y-7-b,8,7,shadow)
        rect(x-3,y-7-b,6,6,c)
        rect(x-3,y-9-b,2,if(i==1)5 else 3,c)
        rect(x+1,y-9-b,2,if(i==1)5 else 3,c)
        rect(x-2,y-5-b,1,1,shadow);rect(x+1,y-5-b,1,1,shadow)
        rect(x-1,y-3-b,2,1,0xffeddf)
        rect(x-3,y-1-b,2,1,c);rect(x+1,y-1+b,2,1,c)
        if(i!=1)rect(x-6,y-4-b,3,2,c)
        if(i==0)rect(x-6,y-4-b,1,1,0xffe4cb)
    }
}
