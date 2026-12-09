package com.example.menu2

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class SkyEffectsRenderingTest {
    @Test fun touchChangesOnlyTheSkyAndReleaseRestoresEachPeriod() {
        val inst = InstrumentationRegistry.getInstrumentation()
        for (period in Period.entries) {
            lateinit var village: VillageView
            lateinit var baseline: IntArray
            lateinit var active: IntArray
            var down = 0L
            inst.runOnMainSync {
                village = VillageView(inst.targetContext, null)
                village.layout(0, 0, 180, 224)
                village.paused = true
                village.setPeriod(period)
                village.paused = false
                baseline = snapshot(village)
                down = SystemClock.uptimeMillis()
                send(village, down, MotionEvent.ACTION_DOWN, 90f, 24f)
            }
            SystemClock.sleep(700)
            inst.runOnMainSync {
                active = snapshot(village)
                send(village, down, MotionEvent.ACTION_UP, 90f, 24f)
            }
            val change = difference(baseline, active, 5, 72)
            assertTrue("$period should visibly change the sky (changed=$change)", change > 130)
            assertTrue("$period should keep the wood and ground unchanged", difference(baseline, active, 139, 152) < 24)
            SystemClock.sleep(180)
            inst.runOnMainSync {
                assertTrue("$period should still be visible after lifting the finger",
                    difference(baseline, snapshot(village), 5, 72) > 130)
            }
            SystemClock.sleep(420)
            inst.runOnMainSync {
                assertTrue("$period should settle back to its ordinary sky",
                    difference(baseline, snapshot(village), 5, 72) < 95)
                down = SystemClock.uptimeMillis()
                send(village, down, MotionEvent.ACTION_DOWN, 90f, 175f)
            }
            SystemClock.sleep(350)
            inst.runOnMainSync {
                assertTrue("$period should not activate on the plaza",
                    difference(baseline, snapshot(village), 5, 72) < 95)
                send(village, down, MotionEvent.ACTION_CANCEL, 90f, 175f)
            }
        }
    }

    @Test fun skyGestureFollowsTheNewMountainSilhouette() {
        val inst = InstrumentationRegistry.getInstrumentation()
        inst.runOnMainSync {
            val art = VillageAtmosphere()
            assertTrue("Open sky just above the central peak", art.isOpenSky(73f,50f))
            assertTrue("Snowy peak is not interactive sky", !art.isOpenSky(73f,59f))
            assertTrue("A different column still has sky at that height", art.isOpenSky(55f,59f))
            assertTrue("Painting margin is not interactive", !art.isOpenSky(180f,10f))
            val backdrop = Bitmap.createBitmap(180,224,Bitmap.Config.ARGB_8888)
            try {
                art.mountains(Canvas(backdrop),0f,0f,0f)
                assertTrue("Expected actual snow/rock at the blocked touch", backdrop.getPixel(73,59) ushr 24 == 255)
                assertTrue("Expected transparent sky above actual mountains", backdrop.getPixel(73,50) ushr 24 == 0)
            } finally { backdrop.recycle() }
        }
    }

    @Test fun visualPhasesAreDistinctAndPauseFreezesTheNewScenery() {
        val inst = InstrumentationRegistry.getInstrumentation()
        lateinit var village: VillageView
        lateinit var night: IntArray
        inst.runOnMainSync {
            village = VillageView(inst.targetContext,null)
            village.layout(0,0,180,224)
            village.paused = true
            val morning = snapshot(village)
            village.setPeriod(Period.AFTERNOON)
            val afternoon = snapshot(village)
            village.setPeriod(Period.NIGHT)
            night = snapshot(village)
            assertTrue("Dusk and morning need visibly different palettes", difference(morning,afternoon,5,115)>3000)
            assertTrue("Night and dusk need visibly different palettes", difference(afternoon,night,5,115)>3000)
        }
        SystemClock.sleep(600)
        inst.runOnMainSync { assertArrayEquals(night,snapshot(village)) }
    }

    private fun send(view: VillageView, down: Long, action: Int, x: Float, y: Float) {
        val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0)
        try { view.dispatchTouchEvent(event) } finally { event.recycle() }
    }

    private fun snapshot(view: VillageView): IntArray {
        val bitmap = Bitmap.createBitmap(180, 224, Bitmap.Config.ARGB_8888)
        try {
            view.draw(Canvas(bitmap))
            return IntArray(180*224).also { bitmap.getPixels(it, 0, 180, 0, 0, 180, 224) }
        } finally { bitmap.recycle() }
    }

    private fun difference(a: IntArray, b: IntArray, top: Int, bottom: Int): Int {
        fun delta(c: Int, d: Int, s: Int) = abs(((c shr s) and 255) - ((d shr s) and 255))
        return (180*top until 180*bottom).count { i -> maxOf(delta(a[i],b[i],16),delta(a[i],b[i],8),delta(a[i],b[i],0)) >= 40 }
    }
}
