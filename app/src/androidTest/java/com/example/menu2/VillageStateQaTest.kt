package com.example.menu2

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VillageStateQaTest {
    private val inst = InstrumentationRegistry.getInstrumentation()

    @Test fun manualLightsAndCommandedAnimalSurviveTimeChangesAndRecreation() {
        inst.runOnMainSync {
            val scene = village()
            scene.restoreState(initial(4f))
            scene.toggleLight(0)
            scene.sendAnimal(2, false)
            scene.setPeriod(Period.NIGHT)
            val saved = Bundle().also(scene::saveState)
            assertTrue(scene.isLit(0))
            scene.toggleLight(0)
            val completed = Bundle().also(scene::saveState)
            completed.putFloat("scene_now", 10f)
            val recreated = village()
            recreated.restoreState(completed)
            assertEquals(Period.NIGHT, recreated.period)
            assertFalse(recreated.isLit(0))
            assertTrue(recreated.isLit(1))
            val roundTrip = Bundle().also(recreated::saveState)
            assertEquals(4f, roundTrip.getFloatArray("scene_trip_starts")!![2], .001f)
            assertFalse(roundTrip.getBooleanArray("scene_trip_visits")!![2])
            val first = Bundle().also(scene::saveState)
            assertEquals(4f, first.getFloatArray("scene_trip_starts")!![2], .001f)
            assertTrue(saved.getIntArray("lights")!![0] == 1)
        }
    }

    @Test fun completedVisitWaitsForTheNextAutomaticRoute() {
        inst.runOnMainSync {
            val scene = village()
            fun visitAt(time: Float): Bundle = initial(time).apply {
                putFloatArray("scene_trip_starts", floatArrayOf(0f, Float.NaN, Float.NaN))
                putBooleanArray("scene_trip_visits", booleanArrayOf(true, false, false))
            }
            scene.restoreState(visitAt(8f))
            render(scene)
            assertEquals(0f, Bundle().also(scene::saveState).getFloatArray("scene_trip_starts")!![0], .001f)
            scene.restoreState(visitAt(24.1f))
            render(scene)
            assertTrue(Bundle().also(scene::saveState).getFloatArray("scene_trip_starts")!![0].isNaN())
        }
    }

    @Test fun landscapeMapsSkyAndDoesNotActivateOnMountainsOrEmptyMargins() {
        lateinit var scene: VillageView
        var baseline = 0
        inst.runOnMainSync {
            scene = village(500, 224)
            scene.restoreState(initial(0f))
            scene.paused = false
            baseline = sampleLeftRay(scene)
            tapDown(scene, 217f, 80f) // Logical x=57, y=80: underneath the ridge.
        }
        SystemClock.sleep(270)
        inst.runOnMainSync {
            assertEquals(baseline, sampleLeftRay(scene))
            cancel(scene)
            tapDown(scene, 30f, 30f) // Empty landscape margin, outside the board.
        }
        SystemClock.sleep(270)
        inst.runOnMainSync {
            assertEquals(baseline, sampleLeftRay(scene))
            cancel(scene)
            tapDown(scene, 217f, 45f)
        }
        SystemClock.sleep(270)
        inst.runOnMainSync {
            assertNotEquals(baseline, sampleLeftRay(scene))
            cancel(scene)
            assertEquals(baseline, sampleLeftRay(scene))
        }
    }

    private fun initial(now: Float) = Bundle().apply {
        putFloat("scene_now", now)
        putBoolean("paused", true)
        putFloatArray("scene_trip_starts", FloatArray(3) { Float.NaN })
        putBooleanArray("scene_trip_visits", BooleanArray(3))
    }

    private fun village(width: Int = 180, height: Int = 224) =
        VillageView(inst.targetContext, null).also { it.layout(0, 0, width, height) }

    private fun render(view: VillageView) = capture(view).recycle()

    private fun sampleLeftRay(view: VillageView): Int {
        val b = capture(view)
        try { return b.getPixel(266, 31) } finally { b.recycle() }
    }

    private fun capture(view: VillageView) = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        .also { view.draw(Canvas(it)) }

    private fun tapDown(view: VillageView, x: Float, y: Float) = send(view, MotionEvent.ACTION_DOWN, x, y)
    private fun cancel(view: VillageView) = send(view, MotionEvent.ACTION_CANCEL, 0f, 0f)
    private fun send(view: VillageView, action: Int, x: Float, y: Float) {
        val now = SystemClock.uptimeMillis()
        val e = MotionEvent.obtain(now, now, action, x, y, 0)
        try { view.dispatchTouchEvent(e) } finally { e.recycle() }
    }
}
