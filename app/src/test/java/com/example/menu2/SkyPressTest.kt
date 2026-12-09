package com.example.menu2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyPressTest {
    @Test fun holdsAtFullStrengthAndEndsExactlyHalfASecondAfterRelease() {
        val sky = SkyPress()
        sky.begin(100L)
        assertEquals(0f, sky.strength(100L), 0f)
        assertEquals(.5f, sky.strength(200L), .001f)
        assertEquals(1f, sky.strength(6000L), 0f)
        sky.release(6000L)
        assertEquals(1f, sky.strength(6190L), 0f)
        assertEquals(.5f, sky.strength(6345L), .001f)
        assertTrue(sky.isActive(6499L))
        assertFalse(sky.isActive(6500L))
        assertEquals(0f, sky.strength(6500L), 0f)
    }

    @Test fun quickReleaseFinishesEntranceWithoutExtendingDeadline() {
        val sky = SkyPress()
        sky.begin(100L)
        sky.release(140L)
        assertEquals(1f, sky.strength(300L), 0f)
        assertEquals(1f, sky.strength(330L), 0f)
        assertTrue(sky.isActive(639L))
        assertFalse(sky.isActive(640L))
    }

    @Test fun rePressDuringFadeIsContinuousAndStartsANewReleaseWindow() {
        val sky = SkyPress()
        sky.begin(0L)
        sky.release(1000L)
        val duringFade = sky.strength(1345L)
        sky.begin(1345L)
        assertEquals(duringFade, sky.strength(1345L), 0f)
        assertEquals(1.345f, sky.ageSeconds(1345L), .001f)
        assertEquals(1f, sky.strength(1545L), 0f)
        sky.release(1600L)
        sky.release(2000L)
        assertTrue(sky.isActive(2099L))
        assertFalse(sky.isActive(2100L))
        sky.begin(2200L)
        assertEquals(0f, sky.ageSeconds(2200L), 0f)
        sky.cancel()
        assertFalse(sky.isActive(2201L))
        assertEquals(0f, sky.strength(2201L), 0f)
    }
}
